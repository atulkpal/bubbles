"""Hushpop 1.5.0 (code 8) to Google Play in ONE edit: upload the AAB, internal + production -> code 8 (full rollout),
release notes EN/HI, and the store text that 1.5 changes in all 11 listings (the rain line becomes the music line;
size 11 -> 19 MB, release APK 19.0 MB). Owner: version approved 11 Dec 2026, "before upload it should pass QA" (passed,
docs/qa-1.5/QA-NOTES.md). Run: python -I scripts/release_1_5.py [--dry-run]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import play_api as p  # noqa: E402
from googleapiclient.http import MediaFileUpload  # noqa: E402

AAB = os.path.join(p.ROOT, "releases", "hushpop-v1.5.0-code8.aab")
DRY = "--dry-run" in sys.argv
NOTES = [
    {"language": "en-US", "text": "Music you pick: lo-fi, house, calm and six more songs, and new bubbles arrive on the beat (Settings > Float music). Breathe plays calm music. The rain sound is gone."},
    {"language": "hi-IN", "text": "अपनी पसंद का संगीत: लो-फ़ाई, हाउस, शांत और छह और गाने, और नए बुलबुले बीट पर आते हैं (सेटिंग्स > फ़्लोट का संगीत)। ब्रीद में शांत संगीत। बारिश की आवाज़ हटा दी गई।"},
]
# language: (old sound line, new sound line)
SOUND = {
    "en-US": ("• Soft, satisfying sound. Wet pops pitched by bubble size that climb a little melody, over rain on the window.",
              "• Soft, satisfying sound. Wet pops pitched by bubble size, over music you pick (lo-fi, house, calm and more). New bubbles arrive on the beat."),
    "hi-IN": ("• मीठी आवाज़ें। बुलबुले के आकार के हिसाब से पॉप की धुन, साथ में खिड़की पर बारिश।",
              "• मीठी आवाज़ें। बुलबुले के आकार के हिसाब से पॉप की धुन, साथ में आपकी पसंद का संगीत (लो-फ़ाई, हाउस, शांत और भी)। नए बुलबुले बीट पर आते हैं।"),
    "es-419": ("• Sonido suave: cada pop suena según el tamaño y forma una pequeña melodía, con lluvia de fondo.",
               "• Sonido suave: cada pop suena según el tamaño, con la música que elijas (lo-fi, house, calma y más). Las burbujas llegan al ritmo."),
    "es-ES": ("• Sonido suave: cada pop suena según el tamaño y forma una pequeña melodía, con lluvia de fondo.",
              "• Sonido suave: cada pop suena según el tamaño, con la música que elijas (lo-fi, house, calma y más). Las burbujas llegan al ritmo."),
    "pt-BR": ("• Som suave: cada estouro soa conforme o tamanho e forma uma pequena melodia, com chuva ao fundo.",
              "• Som suave: cada estouro soa conforme o tamanho, com a música que você escolher (lo-fi, house, calma e mais). As bolhas chegam no ritmo."),
    "id": ("• Suara lembut: bunyi pecah sesuai ukuran membentuk melodi kecil, dengan suara hujan.",
           "• Suara lembut: bunyi pecah sesuai ukuran, dengan musik pilihanmu (lo-fi, house, tenang, dan lainnya). Gelembung datang mengikuti irama."),
    "de-DE": ("• Sanfter Klang: jedes Platzen klingt je nach Größe und ergibt eine kleine Melodie, dazu Regen.",
              "• Sanfter Klang: jedes Platzen klingt je nach Größe, dazu Musik nach Wahl (Lo-fi, House, ruhig und mehr). Neue Blasen kommen im Takt."),
    "fr-FR": ("• Son doux : chaque pop sonne selon la taille et forme une petite mélodie, avec la pluie en fond.",
              "• Son doux : chaque pop sonne selon la taille, sur la musique de votre choix (lo-fi, house, calme et plus). Les bulles arrivent en rythme."),
    "tr-TR": ("• Yumuşak ses: her patlama boyuta göre ses çıkarır ve küçük bir melodi oluşturur, arkada yağmur sesi.",
              "• Yumuşak ses: her patlama boyuta göre ses çıkarır; arkada seçtiğin müzik çalar (lo-fi, house, sakin ve dahası). Baloncuklar ritimle gelir."),
    "ja-JP": ("・やさしい音：大きさで音が変わり、続けて割ると小さなメロディに。雨音つき。",
              "・やさしい音：大きさで音が変わる。好きな音楽を選べます（ローファイ、ハウス、カームなど）。泡はビートに合わせて現れます。"),
    "ko-KR": ("• 부드러운 소리: 크기에 따라 소리가 달라지고 이어서 터뜨리면 작은 멜로디가 돼요. 빗소리 배경.",
              "• 부드러운 소리: 크기에 따라 소리가 달라져요. 음악은 직접 골라요(로파이, 하우스, 잔잔한 곡 등). 방울이 비트에 맞춰 나타나요."),
}
SIZE = [("11 MB", "19 MB"), ("11MB", "19MB"), ("11 Mo", "19 Mo")]


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    assert os.path.exists(AAB)
    s = p.service()
    edits = s.edits()
    eid = edits.insert(packageName=p.PKG, body={}).execute()["id"]
    try:
        for l in edits.listings().list(packageName=p.PKG, editId=eid).execute()["listings"]:
            lang, fd = l["language"], l["fullDescription"]
            old, new = SOUND[lang]
            assert fd.count(old) == 1, ("sound line not found", lang)
            fd = fd.replace(old, new)
            n = 0
            for a, b in SIZE:
                n += fd.count(a)
                fd = fd.replace(a, b)
            assert n == 1, ("size", lang, n)
            assert len(fd) <= 4000
            body = {k: l[k] for k in ("title", "shortDescription", "video") if k in l}
            body["fullDescription"] = fd
            edits.listings().update(packageName=p.PKG, editId=eid, language=lang, body=body).execute()
            print("listing", lang, "updated")
        b = edits.bundles().upload(packageName=p.PKG, editId=eid,
                                   media_body=MediaFileUpload(AAB, mimetype="application/octet-stream", resumable=True)).execute()
        code = b["versionCode"]
        assert code == 8, code
        print("uploaded bundle versionCode", code)
        release = {"name": "Hushpop 1.5.0", "versionCodes": [str(code)], "status": "completed", "releaseNotes": NOTES}
        for track in ("internal", "production"):
            edits.tracks().update(packageName=p.PKG, editId=eid, track=track,
                                  body={"track": track, "releases": [release]}).execute()
            print("track", track, "-> code", code)
        if DRY:
            edits.validate(packageName=p.PKG, editId=eid).execute()
            print("DRY RUN: validated, discarding edit")
            edits.delete(packageName=p.PKG, editId=eid).execute()
        else:
            r = edits.commit(packageName=p.PKG, editId=eid).execute()
            print("COMMITTED edit", r.get("id"))
    except Exception:
        try:
            edits.delete(packageName=p.PKG, editId=eid).execute()
        except Exception:
            pass
        raise


if __name__ == "__main__":
    main()
