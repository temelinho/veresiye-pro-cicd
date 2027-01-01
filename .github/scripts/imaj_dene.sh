#!/usr/bin/env bash
# Docker imajını yayımlamadan önce Render'ın ücretsiz sunucusundaki bellekle (512 MB) açıp dener.
# Kullanım: imaj_dene.sh <imaj> <beklenen sürüm>
set -euo pipefail

parola=$(openssl rand -hex 16)
kap=$(docker run -d -m 512m -p 8080:8080 -e VERESIYE_PASSWORD="$parola" -e VERESIYE_SEED_DEMO=true "$1")
trap 'docker logs "$kap" 2>&1 | tail -50; docker rm -f "$kap" > /dev/null' EXIT
adres=http://localhost:8080

for _ in $(seq 60); do
  curl -fs "$adres/health" > saglik.json && break
  sleep 1
done
echo "Sağlık: $(cat saglik.json)"
jq -e --arg surum "$2" '.status == "UP" and .version == $surum' saglik.json > /dev/null

# JSP derlenir ve oturum çerezi yalnızca HTTPS ile gönderilecek biçimde işaretlenir
curl -fsS -D basliklar.txt -o /dev/null "$adres/login"
grep -iE '^set-cookie: JSESSIONID=.*secure' basliklar.txt | sed -E 's/=[^;]+/=***/'

# Veritabanı ve örnek kayıtlar hazırdır
curl -fsS -u "esnaf:$parola" "$adres/api/summary" | jq -e '.customerCount > 0'
echo "Kullanıcı: $(docker exec "$kap" whoami)"
