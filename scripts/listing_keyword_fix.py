"""Replace the keyword-list last line of each Play full description with a natural sentence
(Google's metadata policy discourages bare keyword lists). Owner approved 10 Dec 2026.

  python -I scripts/listing_keyword_fix.py          # dry run: show old -> new
  python -I scripts/listing_keyword_fix.py --commit # patch listings in one edit and commit
"""
import sys

from google.oauth2 import service_account
from googleapiclient.discovery import build

PKG = "com.ashwathai.bubbles"

NEW_LAST_LINE = {
    "en-US": "Pop bubbles for a calm break whenever stress builds up: a free, relaxing game with satisfying ASMR sounds and mindful breathing that works without wifi.",
    "es-419": "Explota burbujas para tomarte un respiro cuando aprieta el estrés: un juego relajante y gratis, con sonidos ASMR y respiración consciente, que funciona sin internet.",
    "es-ES": "Explota burbujas para tomarte un respiro cuando aprieta el estrés: un juego relajante y gratis, con sonidos ASMR y respiración consciente, que funciona sin internet.",
    "pt-BR": "Estoure bolhas para dar uma pausa quando o estresse apertar: um jogo relaxante e grátis, com sons ASMR e respiração consciente, que funciona sem internet.",
    "id": "Pecahkan gelembung untuk istirahat sejenak saat stres datang: game santai gratis dengan suara ASMR dan latihan pernapasan, bisa dimainkan tanpa internet.",
    "de-DE": "Lass Blasen platzen, wenn der Stress steigt: ein kostenloses, entspannendes Spiel mit ASMR-Sounds und achtsamem Atmen, das auch ohne Internet funktioniert.",
    "fr-FR": "Éclatez des bulles pour souffler quand le stress monte : un jeu relaxant et gratuit, avec des sons ASMR et une respiration guidée, qui marche sans internet.",
    "tr-TR": "Stres arttığında baloncuk patlatarak mola ver: ASMR sesleri ve nefes egzersiziyle, internetsiz de çalışan ücretsiz, rahatlatıcı bir oyun.",
    "ja-JP": "ストレスを感じたら、シャボン玉を割ってひと休み。ASMRの音と呼吸ガイドで癒やされる、オフラインでも遊べる無料のリラックスゲームです。",
    "ko-KR": "스트레스가 쌓일 때 비눗방울을 터뜨리며 잠깐 쉬어 가세요. ASMR 소리와 호흡 가이드가 있는 무료 힐링 게임으로, 인터넷 없이도 즐길 수 있어요.",
}


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    commit = "--commit" in sys.argv
    c = service_account.Credentials.from_service_account_file(
        "play-account.json", scopes=["https://www.googleapis.com/auth/androidpublisher"])
    s = build("androidpublisher", "v3", credentials=c, cache_discovery=False)
    ed = s.edits()
    eid = ed.insert(packageName=PKG, body={}).execute()["id"]
    try:
        for l in ed.listings().list(packageName=PKG, editId=eid).execute()["listings"]:
            lang = l["language"]
            if lang not in NEW_LAST_LINE:
                continue
            lines = l["fullDescription"].rstrip().split("\n")
            old = lines[-1]
            if old.startswith("•"):
                raise SystemExit(f"{lang}: last line is a bullet, not the keyword line; stopping")
            lines[-1] = NEW_LAST_LINE[lang]
            new_full = "\n".join(lines)
            assert len(new_full) <= 4000
            print(f"{lang}\n  - {old}\n  + {lines[-1]}")
            if commit:
                ed.listings().patch(packageName=PKG, editId=eid, language=lang,
                                    body={"fullDescription": new_full}).execute()
        if commit:
            print("committed:", ed.commit(packageName=PKG, editId=eid).execute().get("id"))
        else:
            ed.delete(packageName=PKG, editId=eid).execute()
    except BaseException:
        try:
            ed.delete(packageName=PKG, editId=eid).execute()
        except Exception:  # noqa
            pass
        raise


if __name__ == "__main__":
    main()
