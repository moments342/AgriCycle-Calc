#!/usr/bin/env bash
set -euo pipefail
umask 077
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
backup_dir=/var/backups/agcalc
mkdir -p -- "$backup_dir"
chmod 700 -- "$backup_dir"
target="$backup_dir/agcalc-$(date -u +%Y%m%dT%H%M%SZ).dump"
trap 'rm -f -- "$target.partial"' EXIT
docker compose exec -T db pg_dump -U agcalc -d agcalc -Fc > "$target.partial"
test -s "$target.partial"
mv -- "$target.partial" "$target"
find "$backup_dir" -maxdepth 1 -type f -name 'agcalc-*.dump' -mtime +14 -delete
printf 'Backup concluído: %s\n' "$target"
