"""Measure CPU inference speed of ONNX detectors with ONNX Runtime.

Times ``session.run`` on one image tensor (batch 1, FP32) and appends a row per
model and thread setting to a CSV file. Pre- and post-processing are not
included: they are the same for every model and cost little next to the network.
The input is a fixed random tensor; a static convolutional graph takes the same
time whatever the pixels are.

Needs only ``onnxruntime`` and ``numpy``, so the same script runs on the PC
(``ml/.venv``) and on the laptop (``cv/.venv``).

Example:
    .venv/Scripts/python.exe bench.py weights/ppe.onnx weights/ppe-416.onnx --machine pc --threads 0 1
"""

from __future__ import annotations

import argparse
import csv
import os
import platform
import statistics
import time
from datetime import datetime
from pathlib import Path

import numpy as np
import onnxruntime as ort

ML_DIR = Path(__file__).resolve().parent
FIELDS = [
    "date", "machine", "cpu", "logical_cores", "onnxruntime", "model", "imgsz",
    "threads", "runs", "mean_ms", "median_ms", "p95_ms", "fps",
]


def parse_args() -> argparse.Namespace:
    """Read command-line options.

    Returns:
        Parsed options: model paths, machine label, thread settings, runs, warm-up runs, output CSV.
    """
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("models", type=Path, nargs="+", help="ONNX files with a fixed input shape.")
    p.add_argument("--machine", required=True, help="Label for the CSV, e.g. pc or laptop.")
    p.add_argument("--threads", type=int, nargs="+", default=[0],
                   help="intra-op thread counts to try; 0 = ONNX Runtime default (all cores, as the CV service uses).")
    p.add_argument("--runs", type=int, default=200, help="Timed runs per setting.")
    p.add_argument("--warmup", type=int, default=20, help="Untimed runs before timing.")
    p.add_argument("--out", type=Path, default=None,
                   help="CSV file to append to; default ml/results/bench_<machine>.csv.")
    return p.parse_args()


def cpu_name() -> str:
    """Return a readable CPU model name.

    Returns:
        The marketing name from the Windows registry when available, otherwise
        ``platform.processor()`` (which on Windows gives only the family code).
    """
    if os.name == "nt":
        try:
            import winreg

            key = winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"HARDWARE\DESCRIPTION\System\CentralProcessor\0")
            return str(winreg.QueryValueEx(key, "ProcessorNameString")[0]).strip()
        except OSError:
            pass
    return platform.processor() or platform.machine()


def make_session(model: Path, threads: int) -> ort.InferenceSession:
    """Open a CPU inference session.

    Args:
        model: Path to the ONNX file.
        threads: intra-op thread count; 0 keeps the ONNX Runtime default.

    Returns:
        A session on ``CPUExecutionProvider``.
    """
    opts = ort.SessionOptions()
    if threads > 0:
        opts.intra_op_num_threads = threads
    return ort.InferenceSession(str(model), sess_options=opts, providers=["CPUExecutionProvider"])


def time_model(session: ort.InferenceSession, runs: int, warmup: int) -> tuple[int, list[float]]:
    """Run the model repeatedly and record the time of each run.

    Args:
        session: Open inference session.
        runs: Number of timed runs.
        warmup: Number of untimed runs before timing.

    Returns:
        Input image size (height) and the list of run times in milliseconds.

    Raises:
        ValueError: If the model input shape is not fixed.
    """
    inp = session.get_inputs()[0]
    shape = inp.shape
    if not all(isinstance(d, int) for d in shape):
        raise ValueError(f"input shape must be fixed, got {shape}")
    x = np.random.default_rng(0).random(shape, dtype=np.float32)
    for _ in range(warmup):
        session.run(None, {inp.name: x})
    times = []
    for _ in range(runs):
        t0 = time.perf_counter()
        session.run(None, {inp.name: x})
        times.append((time.perf_counter() - t0) * 1000)
    return shape[2], times


def main() -> None:
    """Benchmark every model with every thread setting and append the results to the CSV."""
    args = parse_args()
    out = args.out or ML_DIR / "results" / f"bench_{args.machine}.csv"
    out.parent.mkdir(parents=True, exist_ok=True)
    new_file = not out.exists()
    cpu = cpu_name()
    date = datetime.now().strftime("%Y-%m-%d %H:%M")

    with out.open("a", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=FIELDS)
        if new_file:
            writer.writeheader()
        for model in args.models:
            for threads in args.threads:
                imgsz, times = time_model(make_session(model, threads), args.runs, args.warmup)
                mean = statistics.fmean(times)
                row = {
                    "date": date, "machine": args.machine, "cpu": cpu, "logical_cores": os.cpu_count(),
                    "onnxruntime": ort.__version__, "model": model.name, "imgsz": imgsz,
                    "threads": threads or "default", "runs": args.runs,
                    "mean_ms": round(mean, 2), "median_ms": round(statistics.median(times), 2),
                    "p95_ms": round(float(np.percentile(times, 95)), 2), "fps": round(1000 / mean, 1),
                }
                writer.writerow(row)
                f.flush()
                print(f"{model.name:16} {imgsz:4}px threads={row['threads']:>7}  "
                      f"mean {row['mean_ms']:7.2f} ms  p95 {row['p95_ms']:7.2f} ms  {row['fps']:6.1f} FPS")
    print(f"Saved to {out}")


if __name__ == "__main__":
    main()
