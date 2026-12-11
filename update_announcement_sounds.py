"""Run from the project root using Python 3; preserves non-announcement sound definitions."""
import json
from pathlib import Path
base = Path(__file__).resolve().parent / "src/main/resources/assets/create_tsa"
file = base / "sounds.json"
if not file.is_file():
    raise SystemExit("Existing sounds.json not found. Copy this script into your existing project root.")
old = json.loads(file.read_text(encoding="utf-8"))
for clip in sorted((base / "sounds/announcements").rglob("*.ogg")):
    key = clip.relative_to(base / "sounds").with_suffix("").as_posix()
    if not all(c in "abcdefghijklmnopqrstuvwxyz0123456789_/" for c in key):
        raise SystemExit(f"Invalid file name: {clip}")
    old.setdefault(key, {"sounds": [{"name": "create_tsa:" + key, "stream": False}]})
file.write_text(json.dumps(old, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print("sounds.json updated; existing definitions preserved.")
