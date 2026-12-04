"""Exercise the Anomalib train/predict API on disposable synthetic data.

This is an installation check, never a benchmark or a source of reportable metrics.
"""

from __future__ import annotations

import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

from run_experiment import _evaluate, _prediction_rows


def main() -> None:
    import torch
    from anomalib.data import MVTecAD
    from anomalib.data.utils import ValSplitMode
    from anomalib.engine import Engine
    from anomalib.models import Patchcore

    with tempfile.TemporaryDirectory(prefix="patchcore-api-smoke-") as temporary:
        root = Path(temporary)
        category = root / "synthetic"
        rng = np.random.default_rng(42)
        for index in range(12):
            pixels = np.full((64, 64, 3), 110, dtype=np.uint8)
            pixels += rng.integers(0, 16, size=pixels.shape, dtype=np.uint8)
            path = category / "train" / "good" / f"{index:03}.png"
            path.parent.mkdir(parents=True, exist_ok=True)
            Image.fromarray(pixels).save(path)
        for split, count in (("good", 2), ("scratch", 2)):
            for index in range(count):
                pixels = np.full((64, 64, 3), 110, dtype=np.uint8)
                if split == "scratch":
                    pixels[20:40, 20:40] = 240
                    mask = np.zeros((64, 64), dtype=np.uint8)
                    mask[20:40, 20:40] = 255
                    mask_path = category / "ground_truth" / split / f"{index:03}_mask.png"
                    mask_path.parent.mkdir(parents=True, exist_ok=True)
                    Image.fromarray(mask).save(mask_path)
                path = category / "test" / split / f"{index:03}.png"
                path.parent.mkdir(parents=True, exist_ok=True)
                Image.fromarray(pixels).save(path)

        data = MVTecAD(
            root=root,
            category="synthetic",
            train_batch_size=4,
            eval_batch_size=2,
            num_workers=0,
            val_split_mode=ValSplitMode.FROM_TRAIN,
            val_split_ratio=0.2,
            seed=42,
        )
        model = Patchcore(
            backbone="resnet18",
            layers=("layer2", "layer3"),
            pre_trained=False,
            coreset_sampling_ratio=0.1,
            num_neighbors=3,
            pre_processor=Patchcore.configure_pre_processor(image_size=(64, 64)),
            post_processor=False,
            evaluator=False,
            visualizer=False,
        )
        engine = Engine(
            accelerator="cpu",
            devices=1,
            default_root_dir=root / "run",
            max_epochs=1,
            logger=False,
            enable_progress_bar=False,
        )
        with torch.no_grad():
            engine.fit(model=model, datamodule=data)
            engine.trainer.save_checkpoint(str(root / "patchcore.ckpt"))
            validation = engine.predict(model=model, dataloaders=data.val_dataloader(), return_predictions=True)
            test = engine.predict(model=model, dataloaders=data.test_dataloader(), return_predictions=True)
        if not (root / "patchcore.ckpt").is_file():
            raise AssertionError("Checkpoint was not saved")
        restored = Patchcore.load_from_checkpoint(str(root / "patchcore.ckpt"), weights_only=False)
        if restored.model.memory_bank.numel() != model.model.memory_bank.numel():
            raise AssertionError("Reloaded checkpoint lost the memory bank")
        validation_rows = _prediction_rows(validation, category, with_maps=False)
        test_rows = _prediction_rows(test, category, with_maps=True)
        if not validation_rows:
            raise AssertionError("Validation predictions are missing")
        if any(row["path"].relative_to(category).parts[:2] != ("train", "good") for row in validation_rows):
            raise AssertionError("Validation contains a test image")
        if len(test_rows) != 4:
            raise AssertionError("Test predictions are missing")
        output = root / "outputs"
        (output / "maps").mkdir(parents=True)
        metrics = _evaluate(test_rows, float(np.quantile([row["score"] for row in validation_rows], 0.99)), category, output, 2)
        if metrics["test_images"] != 4 or len(list((output / "maps").glob("*.npy"))) != 4:
            raise AssertionError("Report artifacts are missing")
        print("PatchCore API smoke test passed; synthetic images are not benchmark data.")


if __name__ == "__main__":
    main()
