<?php
return [
    'app_name' => 'EMChat Media', 'app_tagline' => 'A free social network', 'app_url' => 'http://localhost:8131', 'debug' => false,
    'storage_path' => __DIR__ . '/../storage', 'media_path' => __DIR__ . '/../media', 'media_url' => '/media',
    'db' => ['file' => __DIR__ . '/../test.db'], 'mail' => ['driver' => 'log', 'from_email' => 'test@example.test', 'from_name' => 'Test'],
    'login_rate' => ['max' => 50, 'per_seconds' => 60], 'login_ip_rate' => ['max' => 50, 'per_seconds' => 60], 'e2e_users' => 'all',
];