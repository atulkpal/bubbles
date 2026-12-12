"""Set the 1.5 store promo (AshwathAI YouTube, unlisted) as the video on every store listing.
Owner yes in the bubbles chat, 12 Dec 2026. Usage: python -I scripts/listing_video_1_5.py"""
import sys
import time
sys.path.insert(0, "scripts")
from play_api import service, PKG

VIDEO = "https://www.youtube.com/watch?v=ovEsNtnxnzQ"
s = service()


def run(req):
    for i in range(5):
        try:
            return req.execute()
        except Exception as ex:  # noqa
            if "503" not in str(ex) or i == 4: raise
            time.sleep(3 * (i + 1))


e = s.edits().insert(packageName=PKG, body={}).execute()["id"]
n = 0
for l in s.edits().listings().list(packageName=PKG, editId=e).execute()["listings"]:
    body = {k: l[k] for k in ("title", "shortDescription", "fullDescription") if k in l}
    body["video"] = VIDEO
    run(s.edits().listings().update(packageName=PKG, editId=e, language=l["language"], body=body))
    n += 1
    print(l["language"], "video set")
run(s.edits().validate(packageName=PKG, editId=e))
print("committed edit", run(s.edits().commit(packageName=PKG, editId=e))["id"], f"({n} listings)")
