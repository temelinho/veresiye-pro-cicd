#!/usr/bin/env bash
# Yayımlanan imajı Render'a gönderir ve canlı adreste yeni sürümü görene kadar bekler.
# Kullanım: RENDER_DEPLOY_HOOK=... RENDER_URL=... deploy.sh <imaj> <beklenen sürüm>
set -euo pipefail
ozet=${GITHUB_STEP_SUMMARY:-/dev/stdout}

if [[ -z "${RENDER_DEPLOY_HOOK:-}" || -z "${RENDER_URL:-}" ]]; then
  echo "::warning::RENDER_DEPLOY_HOOK veya RENDER_URL tanımlı değil; imaj yayımlandı ama canlıya gönderilmedi"
  printf '## ⚠️ Deploy\n\nİmaj yayımlandı (`%s`) ama Render ayarları olmadığı için canlıya gönderilmedi.\n' "$1" >> "$ozet"
  exit 0
fi

# Adres gizli anahtarı içerir, loga yazılmaz
kod=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$RENDER_DEPLOY_HOOK&imgURL=$(jq -rn --arg i "$1" '$i|@uri')")
echo "Render yanıtı: $kod"
[[ "$kod" == 200 || "$kod" == 202 ]]

for _ in $(seq 80); do
  saglik=$(curl -fsS -m 20 "${RENDER_URL%/}/health" 2> /dev/null || true)
  if jq -e --arg surum "$2" '.status == "UP" and .version == $surum' <<< "$saglik" > /dev/null 2>&1; then
    echo "Canlı sürüm doğrulandı: $saglik"
    printf '## ✅ Deploy\n\nCanlı adres: %s\n\nSürüm: `%s`\n' "$RENDER_URL" "$2" >> "$ozet"
    exit 0
  fi
  sleep 8
done
echo "::error::Canlı adreste yeni sürüm görülmedi. Son yanıt: ${saglik:-yok}"
printf '## ❌ Deploy\n\nYeni sürüm canlı adreste doğrulanamadı.\n' >> "$ozet"
exit 1
