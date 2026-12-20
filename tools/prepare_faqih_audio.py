#!/usr/bin/env python3
"""Fetch the two MVP surahs and encode compact mono Opus assets.

Requires network access to cdn.mp3quran.net and ffmpeg with libopus. Audio URLs
and resulting files are deliberately configurable; this script never fabricates
word-level timing data (alignment must come from a verified timing source).
"""
from __future__ import annotations
import argparse
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE_URL = "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/{surah:03d}.mp3"


def fetch(url: str, destination: Path) -> None:
    request = urllib.request.Request(url, headers={"User-Agent": "TartilMVP/1.0"})
    try:
        with urllib.request.urlopen(request, timeout=60) as response, destination.open("wb") as out:
            shutil.copyfileobj(response, out)
    except (urllib.error.URLError, TimeoutError, OSError) as exc:
        destination.unlink(missing_ok=True)
        raise RuntimeError(f"Could not download {url}: {exc}") from exc
    if destination.stat().st_size < 1024:
        destination.unlink(missing_ok=True)
        raise RuntimeError(f"Download from {url} was unexpectedly small")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--surahs", nargs="+", type=int, default=[1, 2])
    parser.add_argument("--output", type=Path, default=Path("app/src/main/assets/audio"))
    parser.add_argument("--url-template", default=BASE_URL, help="Use {surah} placeholder (zero-padded integer)")
    parser.add_argument("--keep-mp3", action="store_true")
    args = parser.parse_args()
    if not shutil.which("ffmpeg"):
        print("ffmpeg not found. Install FFmpeg with libopus support.", file=sys.stderr)
        return 2
    args.output.mkdir(parents=True, exist_ok=True)
    for surah in args.surahs:
        if not 1 <= surah <= 114:
            parser.error(f"Invalid surah number: {surah}")
        stem = f"{surah:03d}"
        source = args.output / f"{stem}.source.mp3"
        target = args.output / f"{stem}.opus"
        url = args.url_template.format(surah=surah)
        print(f"Downloading surah {stem} …")
        try:
            fetch(url, source)
            subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", str(source), "-vn", "-ac", "1", "-c:a", "libopus", "-b:a", "24k", "-vbr", "on", "-application", "voip", "-ar", "48000", str(target)], check=True)
        except (RuntimeError, subprocess.CalledProcessError) as exc:
            target.unlink(missing_ok=True)
            print(exc, file=sys.stderr)
            return 1
        if not args.keep_mp3:
            source.unlink(missing_ok=True)
        print(f"Wrote {target} ({target.stat().st_size:,} bytes)")
    print("Audio prepared. Word timings are not inferred from audio; add verified faqih.json segments separately.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
