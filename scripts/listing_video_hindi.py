"""Add the unlisted promo video to every store listing and a "speaks Hindi" line (en-US, hi-IN).
Owner yes 11 Dec 2026. Usage: python -I scripts/listing_video_hindi.py [--dry-run]"""
import sys
sys.path.insert(0, "scripts")
from play_api import service, PKG

VIDEO = "https://www.youtube.com/watch?v=wnfy8OJKZZo"
LINES = {
    "en-US": ("• Offline, no account", "• Speaks Hindi. The whole app is in Hindi when your phone is set to Hindi.\n"),
    "hi-IN": ("• ऑफलाइन, बिना अकाउंट", "• अब हिंदी में: फ़ोन की भाषा हिंदी हो तो पूरा ऐप हिंदी में।\n"),
}

sys.stdout.reconfigure(encoding="utf-8")
dry = "--dry-run" in sys.argv
s = service()


def run(req):
    import time
    for i in range(5):
        try:
            return req.execute()
        except Exception as ex:  # noqa
            if "503" not in str(ex) or i == 4: raise
            time.sleep(3 * (i + 1))


e = s.edits().insert(packageName=PKG, body={}).execute()["id"]
for l in s.edits().listings().list(packageName=PKG, editId=e).execute()["listings"]:
    lang = l["language"]
    body = {k: l[k] for k in ("title", "shortDescription", "fullDescription") if k in l}
    body["video"] = VIDEO
    if lang in LINES:
        anchor, line = LINES[lang]
        if line.strip() not in body["fullDescription"]:
            assert body["fullDescription"].count(anchor) == 1, lang
            body["fullDescription"] = body["fullDescription"].replace(anchor, line + anchor)
        assert len(body["fullDescription"]) <= 4000
    run(s.edits().listings().update(packageName=PKG, editId=e, language=lang, body=body))
    print(lang, "video set", "+ Hindi line" if lang in LINES else "")
s.edits().validate(packageName=PKG, editId=e).execute()
if dry:
    s.edits().delete(packageName=PKG, editId=e).execute(); print("dry run: valid, discarded")
else:
    print("committed", s.edits().commit(packageName=PKG, editId=e).execute()["id"])
