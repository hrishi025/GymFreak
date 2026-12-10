"""Downloads the ExerciseDB V1 free index (names + GIF URLs) into tools/.cache/exercisedb.json.

ExerciseDB V1 free tier by AscendAPI (https://oss.exercisedb.dev): non-commercial use, attribution required.
Only the index is cached here; GIFs are streamed by the app at runtime and cached on-device.
"""
import json
import pathlib
import time
import urllib.parse
import urllib.request

OUT = pathlib.Path(__file__).resolve().parent / ".cache" / "exercisedb.json"
API = "https://oss.exercisedb.dev/api/v1/exercises"


def main() -> None:
    items, cursor = [], None
    while True:
        query = {"limit": 100}
        if cursor:
            query["after"] = cursor
        url = f"{API}?{urllib.parse.urlencode(query)}"
        req = urllib.request.Request(url, headers={"User-Agent": "GymFreak-build/1.0"})
        for attempt in range(5):
            try:
                with urllib.request.urlopen(req, timeout=60) as r:
                    page = json.load(r)
                break
            except Exception as e:  # rate limited / transient
                print("retry", attempt, e)
                time.sleep(5 * (attempt + 1))
        else:
            raise SystemExit("failed")
        items += page["data"]
        print(len(items), "/", page["meta"]["total"])
        cursor = page["meta"].get("nextCursor")
        if not page["meta"].get("hasNextPage") or not cursor:
            break
        time.sleep(1.2)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(items, ensure_ascii=False), "utf-8")
    print("saved", len(items), "to", OUT)


if __name__ == "__main__":
    main()
