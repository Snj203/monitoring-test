"""Train a YOLO detector on a local dataset and export it to ONNX.

Runs natively on the PC (CUDA). Datasets live in ``ml/datasets/`` and
weights go to ``ml/weights/``; both are ignored by git.

Example:
    .venv/Scripts/python.exe train.py --data datasets/hhw-head-helmet --time 10
"""

from __future__ import annotations

import argparse
import shutil
from pathlib import Path

import yaml
from ultralytics import YOLO

ML_DIR = Path(__file__).resolve().parent


def parse_args() -> argparse.Namespace:
    """Read command-line options.

    Returns:
        Parsed options: dataset folder, model, epochs, time budget, image size, batch, name.
    """
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--data", type=Path, required=True,
                   help="Dataset folder in YOLO format (data.yaml, train/, valid/, test/).")
    p.add_argument("--model", default="yolo11n.pt", help="Pretrained checkpoint to start from.")
    p.add_argument("--epochs", type=int, default=100)
    p.add_argument("--imgsz", type=int, default=640)
    p.add_argument("--batch", type=int, default=8,
                   help="8 for a nano model on a 4 GB GPU; 16 spills into shared memory and is ~5x slower.")
    p.add_argument("--time", type=float, default=None,
                   help="Training budget in hours; overrides --epochs and fits the LR schedule to it.")
    p.add_argument("--patience", type=int, default=20, help="Stop after N epochs without val gain.")
    p.add_argument("--workers", type=int, default=4)
    p.add_argument("--name", default=None, help="Run name; default is <dataset>-<model>.")
    return p.parse_args()


def resolve_data_yaml(dataset_dir: Path) -> Path:
    """Write a copy of the dataset's data.yaml with absolute split paths.

    Roboflow exports use paths like ``../train/images`` that Ultralytics
    resolves against the wrong folder, so the copy points to the real ones.

    Args:
        dataset_dir: Dataset folder that contains ``data.yaml``.

    Returns:
        Path to the fixed yaml file inside the dataset folder.

    Raises:
        FileNotFoundError: If ``data.yaml`` or a split folder is missing.
    """
    dataset_dir = dataset_dir.resolve()
    src = dataset_dir / "data.yaml"
    cfg = yaml.safe_load(src.read_text(encoding="utf-8"))
    cfg["path"] = str(dataset_dir)
    for split, folder in (("train", "train"), ("val", "valid"), ("test", "test")):
        images = dataset_dir / folder / "images"
        if images.is_dir():
            cfg[split] = f"{folder}/images"
        elif split != "test":
            raise FileNotFoundError(images)
        else:
            cfg.pop("test", None)
    out = dataset_dir / "data.local.yaml"
    out.write_text(yaml.safe_dump(cfg, sort_keys=False), encoding="utf-8")
    return out


def main() -> None:
    """Train, validate on the test split, export ONNX and copy weights to ml/weights/."""
    args = parse_args()
    data_yaml = resolve_data_yaml(ML_DIR / args.data if not args.data.is_absolute() else args.data)
    name = args.name or f"{args.data.name}-{Path(args.model).stem}"

    model = YOLO(args.model)
    model.train(
        data=str(data_yaml),
        epochs=args.epochs,
        imgsz=args.imgsz,
        batch=args.batch,
        patience=args.patience,
        time=args.time,
        cache="ram",
        workers=args.workers,
        device=0,
        project=str(ML_DIR / "runs"),
        name=name,
        exist_ok=True,
        seed=0,
    )

    best = Path(model.trainer.best)
    best_model = YOLO(str(best))
    if "test" in yaml.safe_load(data_yaml.read_text(encoding="utf-8")):
        best_model.val(data=str(data_yaml), split="test", imgsz=args.imgsz,
                       project=str(ML_DIR / "runs"), name=f"{name}-test", exist_ok=True)
    onnx_path = Path(best_model.export(format="onnx", imgsz=args.imgsz, opset=17, simplify=True))

    weights = ML_DIR / "weights"
    weights.mkdir(exist_ok=True)
    shutil.copy2(best, weights / f"{name}.pt")
    shutil.copy2(onnx_path, weights / f"{name}.onnx")
    print(f"Weights: {weights / name}.pt / .onnx")


if __name__ == "__main__":
    main()
