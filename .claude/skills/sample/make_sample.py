"""Copy the current state of the repository into the next ``sampleN`` folder.

A sample is a full snapshot of the project at the end of a stage (about one commit of work):
sample1 = stage 1, sample2 = stage 1 + stage 2, and so on. Files are taken from
``git ls-files --cached --others --exclude-standard``, so ignored files (datasets, weights,
.env, build output) are never copied. Each snapshot is recorded in ``INDEX.md`` next to
the sample folders.

Usage (from anywhere inside the repository)::

    python .claude/skills/sample/make_sample.py "short description of the stage"
    python .claude/skills/sample/make_sample.py --dry-run "..."
    python .claude/skills/sample/make_sample.py --samples-dir D:/other/place "..."
"""

from __future__ import annotations

import argparse
import datetime as dt
import re
import shutil
import subprocess
import sys
from pathlib import Path


def git(repo: Path, *args: str) -> str:
    """Run a git command in ``repo`` and return its stdout.

    Args:
        repo: Directory where git is run.
        *args: Git arguments, e.g. ``"status", "--short"``.

    Returns:
        Command output without the trailing newline.

    Raises:
        subprocess.CalledProcessError: If git exits with a non-zero code.
    """
    result = subprocess.run(
        ["git", *args], cwd=repo, check=True, capture_output=True, text=True, encoding="utf-8"
    )
    return result.stdout.rstrip("\n")


# Old working notes (moved to z/ on 2026-12-21); still excluded in case a copy appears in the repo again.
EXCLUDED = {"talk.md", "split.md", "results.md"}


def repo_files(repo: Path) -> list[str]:
    """List files that belong to the project snapshot.

    Tracked files plus untracked files that are not ignored by ``.gitignore``.
    Files deleted from the working tree and files in ``EXCLUDED`` are skipped.

    Args:
        repo: Repository root.

    Returns:
        Sorted relative paths with forward slashes.
    """
    out = git(repo, "ls-files", "--cached", "--others", "--exclude-standard", "-z")
    paths = {p for p in out.split("\0") if p}
    return sorted(p for p in paths if p not in EXCLUDED and (repo / p).is_file())


def next_sample_number(samples_dir: Path) -> int:
    """Find the number for the next ``sampleN`` folder.

    Args:
        samples_dir: Folder that holds the samples.

    Returns:
        One more than the largest existing N, or 1 if there are none.
    """
    numbers = [
        int(m.group(1))
        for d in samples_dir.glob("sample*")
        if d.is_dir() and (m := re.fullmatch(r"sample(\d+)", d.name))
    ]
    return max(numbers, default=0) + 1


def append_index(samples_dir: Path, name: str, commit: str, dirty: bool, count: int, note: str) -> None:
    """Add a row about a new snapshot to ``INDEX.md``, creating the file if needed.

    Args:
        samples_dir: Folder that holds the samples.
        name: Snapshot folder name, e.g. ``sample3``.
        commit: Short hash of HEAD in the working repository.
        dirty: Whether there were uncommitted changes at copy time.
        count: Number of copied files.
        note: Description of the stage.
    """
    index = samples_dir / "INDEX.md"
    if not index.exists():
        index.write_text(
            "# Samples\n\n"
            "Full project snapshots by stage: each sample contains all previous stages.\n\n"
            "| Sample | Date | Source commit | Files | Stage |\n|---|---|---|---|---|\n",
            encoding="utf-8",
        )
    source = commit + (" + uncommitted" if dirty else "")
    row = f"| {name} | {dt.date.today().isoformat()} | {source} | {count} | {note} |\n"
    with index.open("a", encoding="utf-8") as f:
        f.write(row)


def main() -> int:
    """Parse arguments, copy the snapshot and update the index.

    Returns:
        Process exit code: 0 on success, 1 on error.
    """
    parser = argparse.ArgumentParser(description="Copy the repository state into the next sampleN folder.")
    parser.add_argument("note", help="short description of the stage")
    parser.add_argument("--samples-dir", type=Path, help="default: <repo>/../samples")
    parser.add_argument("--dry-run", action="store_true", help="show what would be copied")
    args = parser.parse_args()

    repo = Path(git(Path.cwd(), "rev-parse", "--show-toplevel"))
    samples_dir = (args.samples_dir or repo.parent / "samples").resolve()
    if not samples_dir.is_dir():
        print(f"samples folder not found: {samples_dir}", file=sys.stderr)
        return 1

    files = repo_files(repo)
    commit = git(repo, "rev-parse", "--short", "HEAD")
    dirty = bool(git(repo, "status", "--porcelain"))
    name = f"sample{next_sample_number(samples_dir)}"
    target = samples_dir / name

    print(f"{name}: {len(files)} files from {repo.name}@{commit}{' (uncommitted changes included)' if dirty else ''}")
    if args.dry_run:
        for p in files:
            print("  " + p)
        return 0

    for rel in files:
        dest = target / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(repo / rel, dest)
    append_index(samples_dir, name, commit, dirty, len(files), args.note)
    print(f"copied to {target}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
