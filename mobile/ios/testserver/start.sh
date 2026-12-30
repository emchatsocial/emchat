#!/bin/bash
# Runs the website from this project on this computer, with sample people and chats, so the app has something to talk to.
# For tests only: everything lives in the folder given here and can be thrown away.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
root="$(cd "$here/../../.." && pwd)"
site="${1:?Give a new folder}"
php="${PHP:-php}"
port="${PORT:-8131}"
[ ! -e "$site" ] || { echo "$site exists already"; exit 1; }
mkdir -p "$site/config" "$site/media/messages" "$site/storage/mail" "$site/storage/cache" "$site/storage/logs" "$site/storage/tmp" "$site/storage/sessions"
cp -R "$root/app" "$site/app"
cp -R "$root/public/assets" "$site/assets"
cp "$root/public/index.php" "$here/router.php" "$site/"
cp "$here/Database.php" "$site/app/src/Database.php"
cp "$here/test-config.php" "$site/config/config.php"
cp -R "$here/messages/." "$site/media/messages/"
# Every picture is the moon
while read -r name; do cp "$root/mobile/shared/assets/moon.webp" "$site/media/$name"; done < "$here/pictures.txt"
cd "$site"
cp "$here/sample.sql" sample.sql
$php -r '$db = new PDO("sqlite:test.db"); $db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION); $db->exec(file_get_contents("sample.sql"));'
rm sample.sql
nohup $php -d upload_max_filesize=20M -d post_max_size=40M -S "127.0.0.1:$port" router.php > server.log 2>&1 &
echo $! > server.pid
for _ in $(seq 40); do
  if curl -fs "http://127.0.0.1:$port/api/auth/username?u=somebody"; then echo; echo "The test server is ready."; exit 0; fi
  sleep 0.3
done
cat server.log
exit 1
