"""JUnit XML raporlarını okuyup GitHub Actions özet sayfasına yazar.

Kullanım: python3 test_ozeti.py "Unit Test" target/surefire-reports
Testlerin sonucunu değiştirmez; pipeline'ı durduran, Maven adımının kendisidir.
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def oku(klasor):
    toplam = atlanan = 0
    hatalar = []
    for dosya in sorted(Path(klasor).glob("TEST-*.xml")):
        for test in ET.parse(dosya).getroot().iter("testcase"):
            toplam += 1
            if test.find("skipped") is not None:
                atlanan += 1
            for tur in ("failure", "error"):
                hata = test.find(tur)
                if hata is not None:
                    mesaj = hata.get("message") or hata.text or "Mesaj yok"
                    hatalar.append((test.get("classname", ""), test.get("name", ""), mesaj.strip()))
    return toplam, atlanan, hatalar


def ozet(baslik, toplam, atlanan, hatalar):
    if toplam == 0:
        return f"## ⚠️ {baslik}\n\nTest raporu bulunamadı: testler başlamadan hata oluşmuş olabilir.\n"
    satirlar = [
        f"## {'❌' if hatalar else '✅'} {baslik}",
        "",
        "| Toplam | Başarılı | Başarısız | Atlanan |",
        "|---|---|---|---|",
        f"| {toplam} | {toplam - atlanan - len(hatalar)} | {len(hatalar)} | {atlanan} |",
        "",
    ]
    for sinif, ad, mesaj in hatalar:
        satirlar += [f"**{sinif.rsplit('.', 1)[-1]} · {ad}**", "", "```", mesaj[:1000].replace("```", "'''"), "```", ""]
    return "\n".join(satirlar) + "\n"


if __name__ == "__main__":
    metin = ozet(sys.argv[1], *oku(sys.argv[2]))
    hedef = os.environ.get("GITHUB_STEP_SUMMARY")
    if hedef:
        with open(hedef, "a", encoding="utf-8") as f:
            f.write(metin)
    else:
        sys.stdout.reconfigure(encoding="utf-8")
        print(metin)
