"""Make a copy of a YOLO-format dataset that keeps only some classes.

Images are hard-linked (no extra disk space when source and target are on
the same drive), label files are rewritten with the kept classes renumbered
from 0. Used to drop the sparse ``person`` class from Hard Hat Workers.

Example:
    .venv/Scripts/python.exe prepare_dataset.py datasets/hard-hat-workers \
        datasets/hhw-head-helmet --keep head helmet
"""

from __future__ import annotations

import argparse
import os
import shutil
from collections import Counter
from pathlib import Path

import yaml

SPLITS = ("train", "valid", "test")


def link_or_copy(src: Path, dst: Path) -> None:
    """Hard-link a file, or copy it if linking is not possible.

    Args:
        src: Existing file.
        dst: New path; skipped if it already exists.
    """
    if dst.exists():
        return
    try:
        os.link(src, dst)
    except OSError:
        shutil.copy2(src, dst)


def filter_split(src: Path, dst: Path, remap: dict[int, int]) -> Counter:
    """Copy one split with labels reduced to the kept classes.

    Args:
        src: Source split folder with ``images/`` and ``labels/``.
        dst: Target split folder, created if missing.
        remap: Old class id -> new class id; other ids are dropped.

    Returns:
        Number of boxes per new class id in this split.
    """
    counts: Counter = Counter()
    (dst / "images").mkdir(parents=True, exist_ok=True)
    (dst / "labels").mkdir(parents=True, exist_ok=True)
    for img in (src / "images").iterdir():
        link_or_copy(img, dst / "images" / img.name)
        label = src / "labels" / f"{img.stem}.txt"
        lines = []
        if label.exists():
            for line in label.read_text(encoding="utf-8").splitlines():
                parts = line.split()
                if parts and int(parts[0]) in remap:
                    new_id = remap[int(parts[0])]
                    counts[new_id] += 1
                    lines.append(" ".join([str(new_id), *parts[1:]]))
        (dst / "labels" / f"{img.stem}.txt").write_text(
            "\n".join(lines) + ("\n" if lines else ""), encoding="utf-8")
    return counts


def main() -> None:
    """Parse arguments, filter every split and write the new data.yaml.

    Raises:
        ValueError: If a class in ``--keep`` is not in the source data.yaml.
    """
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("src", type=Path)
    p.add_argument("dst", type=Path)
    p.add_argument("--keep", nargs="+", required=True, help="Class names to keep, in new order.")
    args = p.parse_args()

    cfg = yaml.safe_load((args.src / "data.yaml").read_text(encoding="utf-8"))
    names = list(cfg["names"])
    missing = [n for n in args.keep if n not in names]
    if missing:
        raise ValueError(f"Unknown classes {missing}; source has {names}")
    remap = {names.index(n): i for i, n in enumerate(args.keep)}

    for split in SPLITS:
        if (args.src / split / "images").is_dir():
            counts = filter_split(args.src / split, args.dst / split, remap)
            print(split, {args.keep[k]: v for k, v in sorted(counts.items())})

    out = {"train": "../train/images", "val": "../valid/images", "test": "../test/images",
           "nc": len(args.keep), "names": list(args.keep),
           "source": {"dataset": str(args.src), "roboflow": cfg.get("roboflow"),
                      "kept_classes": list(args.keep)}}
    (args.dst / "data.yaml").write_text(yaml.safe_dump(out, sort_keys=False), encoding="utf-8")


if __name__ == "__main__":
    main()
