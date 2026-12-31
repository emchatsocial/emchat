<?php
declare(strict_types=1);

// Tests can't open emails, so this hands them the code from the last one. This file is not part of the website.
if (($_SERVER['REQUEST_URI'] ?? '') === '/_code') {
    $mails = glob(__DIR__ . '/storage/mail/*') ?: [];
    usort($mails, static fn ($a, $b) => filemtime($b) <=> filemtime($a) ?: strcmp($b, $a));
    echo $mails && preg_match('/\b\d{6}\b/', (string) file_get_contents($mails[0]), $m) ? $m[0] : '';
    return true;
}

// Signs every phone out, as if their owner had done it in a browser after losing them.
if (($_SERVER['REQUEST_URI'] ?? '') === '/_lost') {
    (new PDO('sqlite:' . __DIR__ . '/test.db', null, null, [PDO::ATTR_TIMEOUT => 10]))->exec('DELETE FROM app_tokens');
    echo 'signed out';
    return true;
}

return require __DIR__ . '/index.php';
