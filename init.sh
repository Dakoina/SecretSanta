#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
if [[ -e .env || -e data/trekking.json ]]; then
  echo 'Bestaande configuratie of trekking gevonden. Behoud .env en data/.' >&2
  exit 1
fi
key=$(openssl rand -hex 32)
mkdir -p data
chmod 700 data
set -C
sed -e "s/^SANTA_ADMIN_KEY=$/SANTA_ADMIN_KEY=$key/" \
    -e "s/^APP_UID=.*/APP_UID=$(id -u)/" \
    -e "s/^APP_GID=.*/APP_GID=$(id -g)/" .env.example > .env
echo 'De demo is geconfigureerd. Je beheersleutel staat in .env. Deel dit bestand niet.'
