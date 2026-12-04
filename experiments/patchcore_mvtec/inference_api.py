"""Local PatchCore inference service for the MVTec AD metal_nut demo.

Run only with a completed, audited experiment. Bind to loopback so that the
Spring Boot application can proxy requests without exposing the model service.
"""

from __future__ import annotations

import argparse
import base64
import io
import json
import threading
from pathlib import Path

import numpy as np
import torch
from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, UnidentifiedImageError
from torchvision.transforms.v2.functional import to_dtype, to_image

from anomalib.models import Patchcore


MAX_UPLOAD_BYTES = 10 * 1024 * 1024


def _overlay_png(image: Image.Image, anomaly_map: np.ndarray) -> str:
    height, width = anomaly_map.shape
    base = image.convert("RGB").resize((width, height), Image.Resampling.BILINEAR)
    low, high = np.percentile(anomaly_map, [1, 99])
    scaled = np.clip((anomaly_map - low) / max(float(high - low), 1e-12), 0, 1)
    alpha = Image.fromarray(np.uint8(scaled * 175), mode="L")
    base.paste(Image.new("RGB", (width, height), (255, 35, 35)), mask=alpha)
    buffer = io.BytesIO()
    base.save(buffer, format="PNG")
    return base64.b64encode(buffer.getvalue()).decode("ascii")


class LoadedExperiment:
    def __init__(self, run_dir: Path):
        run_dir = run_dir.expanduser().resolve()
        required = ("config.json", "calibration.json", "dataset_manifest.json", "metrics.json", "patchcore.ckpt")
        missing = [name for name in required if not (run_dir / name).is_file()]
        if missing:
            raise FileNotFoundError(f"Incomplete experiment in {run_dir}: {', '.join(missing)}")
        config = json.loads((run_dir / "config.json").read_text(encoding="utf-8"))
        calibration = json.loads((run_dir / "calibration.json").read_text(encoding="utf-8"))
        manifest = json.loads((run_dir / "dataset_manifest.json").read_text(encoding="utf-8"))
        if config.get("category") != "metal_nut" or manifest.get("complete_official_metal_nut_split") is not True:
            raise ValueError("This service accepts only a complete MVTec AD metal_nut experiment")
        self.threshold = float(calibration["threshold"])
        if not np.isfinite(self.threshold):
            raise ValueError("Non-finite threshold")
        self.run_id = run_dir.name
        # The checkpoint contains backbone weights; avoid a download at service startup.
        self.model = Patchcore.load_from_checkpoint(
            str(run_dir / "patchcore.ckpt"), weights_only=False, map_location="cpu", pre_trained=False
        )
        self.model.eval()
        self.model.model.eval()
        if self.model.model.memory_bank.numel() == 0:
            raise ValueError("Checkpoint has an empty PatchCore memory bank")
        self.lock = threading.Lock()

    def predict(self, image: Image.Image) -> dict:
        rgb = image.convert("RGB")
        tensor = to_dtype(to_image(rgb), torch.float32, scale=True).unsqueeze(0)
        with self.lock, torch.inference_mode():
            processed = self.model.pre_processor.transform(tensor)
            inference = self.model.model(processed)
        score = float(inference.pred_score.squeeze().cpu())
        anomaly_map = inference.anomaly_map.squeeze().cpu().numpy().astype(np.float32)
        if not np.isfinite(score) or anomaly_map.ndim != 2 or not np.isfinite(anomaly_map).all():
            raise RuntimeError("Model returned an invalid score or anomaly map")
        return {
            "category": "metal_nut",
            "model": "PatchCore-resnet18",
            "runId": self.run_id,
            "anomalyScore": score,
            "threshold": self.threshold,
            "isAnomaly": score > self.threshold,
            "overlayPngBase64": _overlay_png(rgb, anomaly_map),
            "mapHeight": int(anomaly_map.shape[0]),
            "mapWidth": int(anomaly_map.shape[1]),
            "overlayNote": "Heatmap colors are normalized per image for display; compare raw anomaly scores across images.",
            "scope": "MVTec AD metal_nut surface inspection only",
        }


def create_app(run_dir: Path) -> FastAPI:
    experiment = LoadedExperiment(run_dir)
    app = FastAPI(title="PatchCore metal_nut local inference", docs_url=None, redoc_url=None)

    @app.get("/health")
    def health() -> dict:
        return {"status": "ready", "category": "metal_nut", "runId": experiment.run_id}

    @app.post("/predict")
    def predict(file: UploadFile = File(...)) -> dict:
        if file.content_type not in {"image/png", "image/jpeg"}:
            raise HTTPException(status_code=415, detail="Only PNG and JPEG images are supported")
        contents = file.file.read(MAX_UPLOAD_BYTES + 1)
        if len(contents) > MAX_UPLOAD_BYTES:
            raise HTTPException(status_code=413, detail="Image exceeds 10 MB")
        try:
            with Image.open(io.BytesIO(contents)) as uploaded:
                uploaded.load()
                image = uploaded.convert("RGB")
        except (UnidentifiedImageError, OSError, ValueError) as exc:
            raise HTTPException(status_code=400, detail="Invalid image") from exc
        return experiment.predict(image)

    return app


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", type=Path, required=True)
    parser.add_argument("--port", type=int, default=8010)
    args = parser.parse_args()
    import uvicorn

    uvicorn.run(create_app(args.run_dir), host="127.0.0.1", port=args.port, workers=1)


if __name__ == "__main__":
    main()
