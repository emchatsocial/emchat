<?php
declare(strict_types=1);

namespace App;

use PDO;

/** TEST ONLY: same methods as the real class, on a throwaway SQLite file. Rewrites the few MySQL-only phrases the app uses. */
final class Database
{
    private PDO $pdo;

    public function __construct(array $cfg)
    {
        $this->pdo = new PDO('sqlite:' . $cfg['file'], null, null, [
            PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_TIMEOUT            => 10,
        ]);
        $this->pdo->sqliteCreateFunction('NOW', static fn () => gmdate('Y-m-d H:i:s'), 0);
        $this->pdo->sqliteCreateFunction('CURDATE', static fn () => gmdate('Y-m-d'), 0);
        $this->pdo->sqliteCreateFunction('GREATEST', static fn (...$a) => max(...$a), -1);
    }

    public static function translate(string $sql): string
    {
        $sql = preg_replace('/DATE_SUB\(NOW\(\),\s*INTERVAL (\d+) DAY\)/i', "datetime('now','-$1 day')", $sql);
        $sql = preg_replace('/NOW\(\)\s*-\s*INTERVAL (\d+) (DAY|HOUR|MINUTE)/i', "datetime('now','-$1 $2')", $sql);
        $sql = str_replace('<=>', 'IS', $sql);
        $sql = preg_replace('/\) ENGINE=\w+ [^)]*$/', ')', $sql);
        if (preg_match('/^\s*CREATE TABLE/i', $sql)) { // tables the website creates when it first needs them
            $sql = preg_replace(['/BIGINT UNSIGNED NOT NULL AUTO_INCREMENT/', '/^\s*PRIMARY KEY \(id\),\n/m', '/UNIQUE KEY \w+ /', '/,\s*KEY \w+ \(\w+\)/'], ['INTEGER PRIMARY KEY AUTOINCREMENT', '', 'UNIQUE ', ''], str_replace("\r", '', $sql));
        }
        $sql = preg_replace('/INSERT IGNORE/i', 'INSERT OR IGNORE', $sql);
        $sql = preg_replace('/^\s*DELETE (\w+) FROM (\w+) \1 (JOIN .*)$/is', 'DELETE FROM $2 WHERE rowid IN (SELECT $1.rowid FROM $2 $1 $3)', $sql);
        if (stripos($sql, 'ON DUPLICATE KEY UPDATE') !== false) {
            $sql = preg_replace('/ON DUPLICATE KEY UPDATE/i', 'ON CONFLICT DO UPDATE SET', $sql);
            $sql = preg_replace('/=\s*VALUES\((\w+)\)/i', '= excluded.$1', $sql);
        }
        return $sql;
    }

    public function pdo(): PDO { return $this->pdo; }

    public function run(string $sql, array $params = []): \PDOStatement
    {
        $stmt = $this->pdo->prepare(self::translate($sql));
        foreach ($params as $k => $v) {
            $key = is_int($k) ? $k + 1 : (str_starts_with($k, ':') ? $k : ':' . $k);
            $stmt->bindValue($key, is_bool($v) ? (int) $v : $v, is_int($v) || is_bool($v) ? PDO::PARAM_INT : ($v === null ? PDO::PARAM_NULL : PDO::PARAM_STR));
        }
        $stmt->execute();
        return $stmt;
    }

    public function first(string $sql, array $params = []): ?array
    {
        $row = $this->run($sql, $params)->fetch();
        return $row === false ? null : $row;
    }

    public function all(string $sql, array $params = []): array { return $this->run($sql, $params)->fetchAll(); }

    public function column(string $sql, array $params = [])
    {
        $value = $this->run($sql, $params)->fetchColumn();
        return $value === false ? null : $value;
    }

    public function insert(string $table, array $data): int
    {
        $cols = array_keys($data);
        $place = array_map(static fn ($c) => ':' . $c, $cols);
        $this->run(sprintf('INSERT INTO %s (%s) VALUES (%s)', $table, implode(', ', $cols), implode(', ', $place)), $data);
        return (int) $this->pdo->lastInsertId();
    }

    public function update(string $table, array $data, string $where, array $whereParams = []): int
    {
        $set = implode(', ', array_map(static fn ($c) => "$c = :set_$c", array_keys($data)));
        $params = $whereParams;
        foreach ($data as $k => $v) {
            $params['set_' . $k] = $v;
        }
        return $this->run("UPDATE $table SET $set WHERE $where", $params)->rowCount();
    }

    public function transaction(callable $fn)
    {
        $this->pdo->beginTransaction();
        try {
            $result = $fn($this);
            $this->pdo->commit();
            return $result;
        } catch (\Throwable $e) {
            $this->pdo->rollBack();
            throw $e;
        }
    }
}
