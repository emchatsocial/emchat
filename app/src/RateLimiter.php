<?php
declare(strict_types=1);

namespace App;

final class RateLimiter
{
    public function __construct(private Database $db) {}

    /**
     * Returns true if the action is allowed (and records it). Something big can count for more than one ($cost).
     * Checking and counting is a single step in the database, so many requests sent at the same moment
     * can't all slip through before the first one is counted.
     */
    public function attempt(string $bucket, int $max, int $perSeconds, int $cost = 1): bool
    {
        if ($cost > $max) {
            return false;
        }
        $bucket = substr($bucket, 0, 120);
        $time = time();
        $this->sweep($time);
        $now = date('Y-m-d H:i:s', $time);
        $end = date('Y-m-d H:i:s', $time + $perSeconds);
        $this->db->run('INSERT IGNORE INTO rate_limits (bucket, hits, window_end) VALUES (?, 0, ?)', [$bucket, $end]);
        // $cost and $max are whole numbers (int), written into the query as such.
        return $this->db->run(
            "UPDATE rate_limits
             SET hits = CASE WHEN window_end < ? THEN {$cost} ELSE hits + {$cost} END,
                 window_end = CASE WHEN window_end < ? THEN ? ELSE window_end END
             WHERE bucket = ? AND (window_end < ? OR hits + {$cost} <= {$max})",
            [$now, $now, $end, $bucket, $now]
        )->rowCount() > 0;
    }

    /** Delete every expired entry. No cron on shared hosting, so this runs with each limited action. */
    private function sweep(int $now): void
    {
        $cut = date('Y-m-d H:i:s', $now);
        try {
            // Look first, so the delete (and its locks) only happens when there is something to remove.
            if ($this->db->first('SELECT 1 AS found FROM rate_limits WHERE window_end < ? LIMIT 1', [$cut])) {
                $this->db->run('DELETE FROM rate_limits WHERE window_end < ?', [$cut]);
            }
        } catch (\PDOException $e) {
            error_log('[EMChat] Rate limit clean-up skipped: ' . $e->getMessage());
        }
    }

    public function retryAfter(string $bucket): int
    {
        $end = $this->db->column('SELECT window_end FROM rate_limits WHERE bucket = ?', [substr($bucket, 0, 120)]);
        return $end ? max(0, strtotime($end) - time()) : 0;
    }

    public function clear(string $bucket): void
    {
        $this->db->run('DELETE FROM rate_limits WHERE bucket = ?', [substr($bucket, 0, 120)]);
    }
}
