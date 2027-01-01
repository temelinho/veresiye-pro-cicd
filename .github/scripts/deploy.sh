#!/usr/bin/env bash
# Test edilen WAR dosyasını Dockerfile ile Vercel'e gönderir ve canlı adreste yeni sürümü görene kadar bekler.
# Kullanım: VERCEL_TOKEN=... VERCEL_PROJECT=... CANLI_URL=... deploy.sh <sürüm>
set -euo pipefail
ozet=${GITHUB_STEP_SUMMARY:-/dev/stdout}

if [[ -z "${VERCEL_TOKEN:-}" ]]; then
  echo "::warning::VERCEL_TOKEN tanımlı değil; canlıya gönderilmedi"
  printf '## ⚠️ Deploy\n\n`VERCEL_TOKEN` tanımlı olmadığı için canlıya gönderilmedi.\n' >> "$ozet"
  exit 0
fi

# Yalnızca imaj için gerekenler gönderilir; projede başka dosya görünürse Vercel türünü yanlış anlayabilir
klasor=$(mktemp -d)
mkdir "$klasor/target"
cp Dockerfile "$klasor/"
cp target/veresiye-pro.war "$klasor/target/"
(cd "$klasor" && npx --yes "vercel@69.12.0" deploy --prod --yes --non-interactive \
  --project "$VERCEL_PROJECT" --env "APP_VERSION=$1")

for _ in $(seq 40); do
  saglik=$(curl -fsS -m 30 "$CANLI_URL/health" 2> /dev/null || true)
  if jq -e --arg surum "$1" '.status == "UP" and .version == $surum' <<< "$saglik" > /dev/null 2>&1; then
    echo "Canlı sürüm doğrulandı: $saglik"
    printf '## ✅ Deploy\n\nCanlı adres: %s\n\nSürüm: `%s`\n' "$CANLI_URL" "$1" >> "$ozet"
    exit 0
  fi
  sleep 8
done
echo "::error::Canlı adreste yeni sürüm görülmedi. Son yanıt: ${saglik:-yok}"
printf '## ❌ Deploy\n\nYeni sürüm canlı adreste doğrulanamadı.\n' >> "$ozet"
exit 1
