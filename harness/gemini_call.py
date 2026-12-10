import json
import os
import sys
import urllib.request

prompt_file, out_file = sys.argv[1], sys.argv[2]
model = os.environ.get("GEMINI_MODEL", "gemini-pro-latest")
key = open(os.environ["GEMINI_KEY_FILE"]).read().strip()
body = json.dumps({"contents": [{"parts": [{"text": open(prompt_file).read()}]}], "generationConfig": {"temperature": 1.0}}).encode()
req = urllib.request.Request(
    f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
    data=body,
    headers={"content-type": "application/json", "x-goog-api-key": key},
)
with urllib.request.urlopen(req, timeout=600) as r:
    data = json.load(r)
text = "".join(p.get("text", "") for p in data["candidates"][0]["content"]["parts"])
open(out_file, "w").write(text)
open(out_file + ".model", "w").write(data.get("modelVersion", model))
