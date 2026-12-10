"""Hushpop 1.4.0 (code 7) to Google Play in ONE edit: upload the AAB, internal + production -> code 7
(full rollout), release notes EN/HI (owner-approved text, 10 Dec 2026). Listing and graphics unchanged.
Run: python -I scripts/release_1_4.py [--dry-run]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import play_api as p  # noqa: E402
from googleapiclient.http import MediaFileUpload  # noqa: E402

AAB = os.path.join(p.ROOT, "releases", "hushpop-v1.4.0-code7.aab")
DRY = "--dry-run" in sys.argv
NOTES = [
    {"language": "en-US", "text": "Choose whether ads can be personalised (Settings). Hushpop now speaks Hindi. Smoother timers and safer saving."},
    {"language": "hi-IN", "text": "अब आप चुन सकते हैं कि विज्ञापन आपकी पसंद के हिसाब से हों या नहीं (सेटिंग्स)। Hushpop अब हिंदी में भी। टाइमर और भी स्मूद, सेव और भी सुरक्षित।"},
]


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    assert os.path.exists(AAB)
    s = p.service()
    edits = s.edits()
    eid = edits.insert(packageName=p.PKG, body={}).execute()["id"]
    try:
        b = edits.bundles().upload(packageName=p.PKG, editId=eid,
                                   media_body=MediaFileUpload(AAB, mimetype="application/octet-stream", resumable=True)).execute()
        code = b["versionCode"]
        assert code == 7, code
        print("uploaded bundle versionCode", code)
        release = {"name": "Hushpop 1.4.0", "versionCodes": [str(code)], "status": "completed", "releaseNotes": NOTES}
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
