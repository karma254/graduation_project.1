"""Reproducible, single-category PatchCore baseline for MVTec AD.

Training and calibration use only normal train/good images. The official test
split is touched only after the memory bank and threshold have been fixed.
"""

from __future__ import annotations

import argparse
import csv
import json
import random
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
from PIL import Image

from audit_mvtec import audit_dataset


def _numpy(value) -> np.ndarray:
    if hasattr(value, "detach"):
        value = value.detach().cpu()
    return np.asarray(value)


def _prediction_rows(batches, category_dir: Path, with_maps: bool) -> list[dict]:
    rows: list[dict] = []
    for batch in batches or []:
        paths = [Path(path).resolve() for path in batch.image_path]
        scores = _numpy(batch.pred_score).reshape(-1)
        maps = _numpy(batch.anomaly_map) if with_maps else None
        labels = _numpy(batch.gt_label).reshape(-1) if batch.gt_label is not None else None
        if len(paths) != len(scores):
            raise RuntimeError("Anomalib returned a different number of paths and scores")
        for index, (path, score) in enumerate(zip(paths, scores, strict=True)):
            if not np.isfinite(score):
                raise RuntimeError(f"Non-finite anomaly score for {path}")
            if not path.is_relative_to(category_dir):
                raise RuntimeError(f"Prediction path lies outside the audited dataset: {path}")
            row = {
                "path": path,
                "relative_path": path.relative_to(category_dir).as_posix(),
                "score": float(score),
                "label": int(labels[index]) if labels is not None else None,
            }
            if with_maps:
                anomaly_map = np.squeeze(maps[index]).astype(np.float32)
                if anomaly_map.ndim != 2 or not np.isfinite(anomaly_map).all():
                    raise RuntimeError(f"Invalid anomaly map for {path}: {anomaly_map.shape}")
                row["map"] = anomaly_map
            rows.append(row)
    return rows


def _load_mask(category_dir: Path, row: dict, size: tuple[int, int]) -> np.ndarray:
    path = row["path"]
    relative = path.relative_to(category_dir)
    if relative.parts[0] != "test" or len(relative.parts) != 3:
        raise RuntimeError(f"Unexpected test path: {path}")
    defect_type = relative.parts[1]
    if defect_type == "good":
        return np.zeros((size[1], size[0]), dtype=np.uint8)
    mask_path = category_dir / "ground_truth" / defect_type / f"{path.stem}_mask.png"
    with Image.open(mask_path) as mask:
        mask = mask.convert("L").resize(size, Image.Resampling.NEAREST)
        return (np.asarray(mask) > 0).astype(np.uint8)


def _save_overlay(path: Path, anomaly_map: np.ndarray, destination: Path) -> None:
    height, width = anomaly_map.shape
    with Image.open(path) as source:
        base = source.convert("RGB").resize((width, height), Image.Resampling.BILINEAR)
    # Per-image color scaling is for display only; raw scores/maps drive metrics.
    low, high = np.percentile(anomaly_map, [1, 99])
    scaled = np.clip((anomaly_map - low) / max(float(high - low), 1e-12), 0, 1)
    alpha = Image.fromarray(np.uint8(scaled * 175), mode="L")
    red = Image.new("RGB", (width, height), (255, 35, 35))
    base.paste(red, mask=alpha)
    destination.parent.mkdir(parents=True, exist_ok=True)
    base.save(destination)


def _evaluate(rows: list[dict], threshold: float, category_dir: Path, run_dir: Path, overlays: int) -> dict:
    from sklearn.metrics import average_precision_score, confusion_matrix, precision_recall_fscore_support, roc_auc_score

    labels = np.asarray([int(row["path"].parent.name != "good") for row in rows], dtype=np.uint8)
    scores = np.asarray([row["score"] for row in rows], dtype=np.float64)
    if len(np.unique(labels)) != 2:
        raise RuntimeError("Image metrics require both normal and anomalous test images")
    pixel_labels: list[np.ndarray] = []
    pixel_scores: list[np.ndarray] = []
    output_rows: list[dict] = []
    normal_examples = [row["relative_path"] for row in rows if row["path"].parent.name == "good"]
    anomaly_examples = [row["relative_path"] for row in rows if row["path"].parent.name != "good"]
    selected_overlays = set(normal_examples[: overlays // 2] + anomaly_examples[: overlays - overlays // 2])
    for index, row in enumerate(rows):
        anomaly_map = row["map"]
        mask = _load_mask(category_dir, row, (anomaly_map.shape[1], anomaly_map.shape[0]))
        pixel_labels.append(mask.ravel())
        pixel_scores.append(anomaly_map.ravel())
        stem = row["relative_path"].replace("/", "__").rsplit(".", 1)[0]
        np.save(run_dir / "maps" / f"{stem}.npy", anomaly_map)
        if row["relative_path"] in selected_overlays:
            _save_overlay(row["path"], anomaly_map, run_dir / "overlays" / f"{stem}.png")
        output_rows.append({
            "image": row["relative_path"],
            "label": int(labels[index]),
            "anomaly_score": row["score"],
            "threshold": threshold,
            "prediction": int(scores[index] > threshold),
        })

    with (run_dir / "predictions.csv").open("w", newline="", encoding="utf-8") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(output_rows[0]))
        writer.writeheader()
        writer.writerows(output_rows)

    flattened_labels = np.concatenate(pixel_labels)
    flattened_scores = np.concatenate(pixel_scores)
    predictions = (scores > threshold).astype(np.uint8)
    precision, recall, f1, _ = precision_recall_fscore_support(labels, predictions, average="binary", zero_division=0)
    tn, fp, fn, tp = confusion_matrix(labels, predictions, labels=[0, 1]).ravel()
    return {
        "test_images": len(rows),
        "normal_test_images": int((labels == 0).sum()),
        "anomalous_test_images": int((labels == 1).sum()),
        "image_auroc": float(roc_auc_score(labels, scores)),
        "image_ap": float(average_precision_score(labels, scores)),
        "image_precision_at_threshold": float(precision),
        "image_recall_at_threshold": float(recall),
        "image_f1_at_threshold": float(f1),
        "image_confusion_matrix": {"tn": int(tn), "fp": int(fp), "fn": int(fn), "tp": int(tp)},
        "pixel_auroc_at_resized_resolution": float(roc_auc_score(flattened_labels, flattened_scores)),
        "pixel_ap_at_resized_resolution": float(average_precision_score(flattened_labels, flattened_scores)),
        "pixel_evaluation_resolution": list(rows[0]["map"].shape),
        "threshold": float(threshold),
        "threshold_rule": "99th percentile of held-out normal train images; strict greater-than decision",
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-root", required=True, type=Path)
    parser.add_argument("--category", default="metal_nut")
    parser.add_argument("--output-root", type=Path, default=Path(__file__).parent / "runs")
    parser.add_argument("--device", choices=["cpu", "gpu"], default="cpu")
    parser.add_argument("--backbone", default="resnet18")
    parser.add_argument("--image-size", type=int, default=256)
    parser.add_argument("--coreset-ratio", type=float, default=0.01)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--overlays", type=int, default=12)
    args = parser.parse_args()
    if not 0 < args.coreset_ratio <= 1:
        parser.error("--coreset-ratio must be in (0, 1]")
    if args.image_size < 64:
        parser.error("--image-size must be at least 64")

    manifest = audit_dataset(args.data_root, args.category)
    category_dir = Path(manifest["category_dir"])
    root = category_dir.parent
    import anomalib
    import torch
    from anomalib.data import MVTecAD
    from anomalib.data.utils import ValSplitMode
    from anomalib.engine import Engine
    from anomalib.models import Patchcore

    if args.device == "gpu" and not torch.cuda.is_available():
        parser.error("CUDA is not available in this Python environment; use --device cpu")
    random.seed(args.seed)
    np.random.seed(args.seed)
    torch.manual_seed(args.seed)
    if torch.cuda.is_available():
        torch.cuda.manual_seed_all(args.seed)

    run_id = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    run_dir = args.output_root.resolve() / f"{args.category}-{run_id}"
    run_dir.mkdir(parents=True, exist_ok=False)
    (run_dir / "maps").mkdir()
    (run_dir / "dataset_manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    config = {
        "dataset": "MVTec AD",
        "category": args.category,
        "backbone": args.backbone,
        "layers": ["layer2", "layer3"],
        "image_size": args.image_size,
        "coreset_ratio": args.coreset_ratio,
        "normal_validation_ratio": 0.2,
        "seed": args.seed,
        "device": args.device,
        "anomalib_version": getattr(anomalib, "__version__", "unknown"),
        "torch_version": torch.__version__,
        "run_utc": run_id,
    }
    (run_dir / "config.json").write_text(json.dumps(config, indent=2), encoding="utf-8")

    datamodule = MVTecAD(
        root=root,
        category=args.category,
        train_batch_size=8,
        eval_batch_size=4,
        num_workers=0,
        val_split_mode=ValSplitMode.FROM_TRAIN,
        val_split_ratio=0.2,
        seed=args.seed,
    )
    model = Patchcore(
        backbone=args.backbone,
        layers=("layer2", "layer3"),
        coreset_sampling_ratio=args.coreset_ratio,
        num_neighbors=9,
        pre_processor=Patchcore.configure_pre_processor(image_size=(args.image_size, args.image_size)),
        post_processor=False,
        evaluator=False,
        visualizer=False,
    )
    engine = Engine(
        accelerator=args.device,
        devices=1,
        default_root_dir=run_dir,
        max_epochs=1,
        logger=False,
        enable_progress_bar=False,
    )
    engine.fit(model=model, datamodule=datamodule)
    engine.trainer.save_checkpoint(str(run_dir / "patchcore.ckpt"))

    val_batches = engine.predict(model=model, dataloaders=datamodule.val_dataloader(), return_predictions=True)
    val_rows = _prediction_rows(val_batches, category_dir, with_maps=False)
    normal_scores = [row["score"] for row in val_rows if row["label"] == 0]
    if not normal_scores or len(normal_scores) != len(val_rows):
        raise RuntimeError("Validation must contain held-out normal training images only")
    threshold = float(np.quantile(normal_scores, 0.99))
    (run_dir / "calibration.json").write_text(
        json.dumps({"normal_images": len(normal_scores), "normal_score_quantile": 0.99, "threshold": threshold}, indent=2),
        encoding="utf-8",
    )

    test_batches = engine.predict(model=model, dataloaders=datamodule.test_dataloader(), return_predictions=True)
    test_rows = _prediction_rows(test_batches, category_dir, with_maps=True)
    if len(test_rows) != manifest["counts"]["test_good"] + manifest["counts"]["test_anomaly"]:
        raise RuntimeError("Number of test predictions does not match the audited test split")
    metrics = _evaluate(test_rows, threshold, category_dir, run_dir, args.overlays)
    (run_dir / "metrics.json").write_text(json.dumps(metrics, indent=2), encoding="utf-8")
    print(json.dumps({"run_dir": str(run_dir), "metrics": metrics}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
