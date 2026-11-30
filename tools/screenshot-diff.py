#!/usr/bin/env python3
"""Re-runnable screenshot diff gate for HiOre.

Compares a baseline directory with a candidate directory inside the Showcase panel, ignoring
animated regions, and exits non-zero on any real pixel difference.

Run the positive+negative self-test first:
  python tools/screenshot-diff.py --self-test

Real gate:
  python tools/screenshot-diff.py \
      --baseline hiore-official-example/run/screenshots/baseline-p27 \
      --candidate hiore-official-example/run/screenshots \
      --pattern "hiore-p27-*"

Baseline provenance:
  - The baseline directory must come from an independent, committed build (for example the last
    green commit). Never copy the candidate into the baseline immediately before the gate; that
    makes the comparison self-fulfilling and hides regressions.

Noise judgement (reviewable constants):
  - PANEL_REGION excludes the outermost 8 px. Those pixels are the window/screenshot border and
    differ across runs even for identical UI (verified: first pass differed only in the frame band;
    the panel interior was 0 px different).
  - IGNORE_LIQUID excludes the OreFluidSlot liquid area on Showcase page 6. Its sprite is animated;
    a same-code rerun differs by exactly 430 px in bbox (29,310)-(133,357). This rect is the only
    accepted non-zero region; any other animated area must be added explicitly.
"""

import argparse
import sys
import tempfile
from pathlib import Path

try:
    from PIL import Image, ImageChops
except ImportError:  # pragma: no cover - environment guard
    print("screenshot-diff: Pillow is required (pip install pillow)", file=sys.stderr)
    sys.exit(2)

PANEL_REGION = (8, 8, 840, 464)
IGNORE_LIQUID = [(29, 310, 105, 48)]


def resolve(path: Path) -> Path:
    if path.is_file():
        return path
    for ext in (".png", ".webp", ".jpg", ".jpeg"):
        candidate = path.with_name(path.name + ext)
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"missing screenshot: {path}")


def parse_rects(values):
    rects = []
    for value in values:
        parts = [int(part) for part in value.split(",")]
        if len(parts) != 4:
            raise ValueError(f"rect must be x,y,w,h: {value}")
        rects.append(tuple(parts))
    return rects


def ignored(x, y, rects):
    for rx, ry, rw, rh in rects:
        if rx <= x < rx + rw and ry <= y < ry + rh:
            return True
    return False


def diff_pair(baseline: Path, candidate: Path, rects, region):
    left = Image.open(resolve(baseline)).convert("RGB")
    right = Image.open(resolve(candidate)).convert("RGB")
    if left.size != right.size:
        return None, (0, 0, 0, 0), (left.size, right.size)
    delta = ImageChops.difference(left, right)
    pixels = delta.load()
    width, height = delta.size
    rx, ry, rw, rh = region
    count = 0
    min_x, min_y, max_x, max_y = width, height, -1, -1
    for y in range(max(0, ry), min(height, ry + rh)):
        for x in range(max(0, rx), min(width, rx + rw)):
            if ignored(x, y, rects):
                continue
            if pixels[x, y] != (0, 0, 0):
                count += 1
                if x < min_x:
                    min_x = x
                if y < min_y:
                    min_y = y
                if x > max_x:
                    max_x = x
                if y > max_y:
                    max_y = y
    return count, (min_x, min_y, max_x, max_y), None


def compare(baseline_dir: Path, candidate_dir: Path, pattern: str, rects, region, threshold,
            verbose=True) -> int:
    pairs = sorted(baseline_dir.glob(pattern))
    if not pairs:
        print(f"no baseline images matched {pattern} in {baseline_dir}", file=sys.stderr)
        return 2
    failures = 0
    for baseline in pairs:
        candidate = candidate_dir / baseline.name
        try:
            count, bbox, size_mismatch = diff_pair(baseline, candidate, rects, region)
        except FileNotFoundError:
            print(f"FAIL {baseline.name}: missing candidate")
            failures += 1
            continue
        if size_mismatch is not None:
            print(f"FAIL {baseline.name}: size {size_mismatch[0]} != {size_mismatch[1]}")
            failures += 1
            continue
        if count > threshold:
            print(f"FAIL {baseline.name}: {count} px differ (bbox {bbox})")
            failures += 1
        elif verbose:
            print(f"PASS {baseline.name}: {count} px differ (region {region}, ignored {rects})")
    if verbose:
        print(f"summary: {len(pairs) - failures}/{len(pairs)} pairs pass")
    return failures


def self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        base = Path(tmp) / "base"
        cand = Path(tmp) / "cand"
        base.mkdir()
        cand.mkdir()
        image = Image.new("RGB", (32, 32), (10, 10, 10))
        image.save(base / "sample.png")
        image.save(cand / "sample.png")
        pass_rc = compare(base, cand, "sample*", [], (0, 0, 32, 32), 0, verbose=False)

        changed = image.copy()
        changed.putpixel((5, 5), (255, 0, 0))
        changed.save(cand / "sample.png")
        fail_rc = compare(base, cand, "sample*", [], (0, 0, 32, 32), 0, verbose=False)

        ok = pass_rc == 0 and fail_rc != 0
        print(f"self-test identical images: {'PASS' if pass_rc == 0 else 'FAIL'}")
        print(f"self-test injected pixel:  {'FAIL (expected)' if fail_rc != 0 else 'PASS (unexpected)'}")
        print(f"self-test verdict: {'PASS' if ok else 'FAIL'}")
        return 0 if ok else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="HiOre screenshot diff gate")
    parser.add_argument("--baseline", type=Path)
    parser.add_argument("--candidate", type=Path)
    parser.add_argument("--pattern", default="*.png")
    parser.add_argument("--ignore", action="append", default=[],
                        help="x,y,w,h region to ignore (repeatable)")
    parser.add_argument("--threshold", type=int, default=0,
                        help="allowed differing pixels per pair (default 0)")
    parser.add_argument("--region", default="8,8,840,464",
                        help="only compare inside x,y,w,h (default: showcase panel)")
    parser.add_argument("--self-test", action="store_true",
                        help="verify PASS on identical images and FAIL on an injected pixel")
    args = parser.parse_args()

    if args.self_test:
        return self_test()
    if args.baseline is None or args.candidate is None:
        parser.error("--baseline and --candidate are required unless --self-test is used")
    if not args.baseline.is_dir() or not args.candidate.is_dir():
        print(f"missing directory: {args.baseline} or {args.candidate}", file=sys.stderr)
        return 2

    rects = IGNORE_LIQUID + parse_rects(args.ignore)
    region = parse_rects([args.region])[0]
    failures = compare(args.baseline, args.candidate, args.pattern, rects, region, args.threshold)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())