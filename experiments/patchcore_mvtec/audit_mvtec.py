"""Check one MVTec AD category before starting an experiment.

This module deliberately uses only the Python standard library and Pillow, so a
missing or incomplete dataset is reported before importing PyTorch.
"""

from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path

from PIL import Image


IMAGE_SUFFIXES = {".png", ".jpg", ".jpeg"}
OFFICIAL_METAL_NUT_COUNTS = {"train_good": 220, "test_good": 22, "test_anomaly": 93}


def _images(directory: Path) -> list[Path]:
    if not directory.is_dir():
        raise FileNotFoundError(f"Missing directory: {directory}")
    return sorted(path for path in directory.iterdir() if path.is_file() and path.suffix.lower() in IMAGE_SUFFIXES)


def _readable_image(path: Path) -> None:
    with Image.open(path) as image:
        image.verify()


def audit_dataset(root: Path, category: str = "metal_nut", require_complete: bool = True) -> dict:
    """Return a manifest; raise on split mistakes, missing masks, or corrupt files."""
    root = root.expanduser().resolve()
    category_dir = root if root.name == category else root / category
    if not category_dir.is_dir():
        raise FileNotFoundError(
            f"MVTec AD category not found: {category_dir}. Download it from the official MVTec AD page first."
        )

    train_good = _images(category_dir / "train" / "good")
    test_good = _images(category_dir / "test" / "good")
    defect_dirs = sorted(path for path in (category_dir / "test").iterdir() if path.is_dir() and path.name != "good")
    if not train_good or not test_good or not defect_dirs:
        raise ValueError("Expected train/good, test/good, and at least one test/<defect> directory")

    test_anomaly: list[Path] = []
    masks: list[Path] = []
    by_defect: dict[str, int] = {}
    for defect_dir in defect_dirs:
        defect_images = _images(defect_dir)
        if not defect_images:
            raise ValueError(f"Empty defect directory: {defect_dir}")
        by_defect[defect_dir.name] = len(defect_images)
        test_anomaly.extend(defect_images)
        for image in defect_images:
            mask = category_dir / "ground_truth" / defect_dir.name / f"{image.stem}_mask.png"
            if not mask.is_file():
                raise FileNotFoundError(f"Missing ground-truth mask for {image}: {mask}")
            masks.append(mask)

    paths = train_good + test_good + test_anomaly + masks
    for path in paths:
        _readable_image(path)
    counts = {"train_good": len(train_good), "test_good": len(test_good), "test_anomaly": len(test_anomaly)}
    if require_complete and category == "metal_nut" and counts != OFFICIAL_METAL_NUT_COUNTS:
        raise ValueError(
            f"Incomplete or altered metal_nut split: {counts}; expected {OFFICIAL_METAL_NUT_COUNTS}. "
            "Use --allow-subset only for a smoke test, never for benchmark results."
        )

    signature = hashlib.sha256()
    for path in sorted(paths):
        relative = path.relative_to(category_dir).as_posix()
        signature.update(f"{relative}\t{path.stat().st_size}\n".encode("utf-8"))
    return {
        "dataset": "MVTec AD",
        "category": category,
        "category_dir": str(category_dir),
        "counts": counts,
        "defect_counts": by_defect,
        "files_and_sizes_sha256": signature.hexdigest(),
        "complete_official_metal_nut_split": category == "metal_nut" and counts == OFFICIAL_METAL_NUT_COUNTS,
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-root", type=Path, required=True, help="MVTec AD root or metal_nut category directory")
    parser.add_argument("--category", default="metal_nut")
    parser.add_argument("--allow-subset", action="store_true", help="For smoke tests only")
    args = parser.parse_args()
    print(json.dumps(audit_dataset(args.data_root, args.category, not args.allow_subset), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
