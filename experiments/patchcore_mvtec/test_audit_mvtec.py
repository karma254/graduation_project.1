"""Checks that dataset validation rejects missing masks and incomplete benchmarks."""

import tempfile
import unittest
from pathlib import Path

from PIL import Image

from audit_mvtec import audit_dataset


class AuditMVTecTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.category = self.root / "metal_nut"
        for relative in (
            "train/good/001.png",
            "test/good/002.png",
            "test/bent/003.png",
            "ground_truth/bent/003_mask.png",
        ):
            path = self.category / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            Image.new("L", (8, 8), 255).save(path)

    def test_subset_is_valid_only_when_explicitly_allowed(self):
        result = audit_dataset(self.root, require_complete=False)
        self.assertEqual(result["counts"], {"train_good": 1, "test_good": 1, "test_anomaly": 1})
        self.assertFalse(result["complete_official_metal_nut_split"])
        with self.assertRaisesRegex(ValueError, "Incomplete or altered"):
            audit_dataset(self.root)

    def test_missing_mask_is_rejected(self):
        (self.category / "ground_truth/bent/003_mask.png").unlink()
        with self.assertRaisesRegex(FileNotFoundError, "Missing ground-truth mask"):
            audit_dataset(self.root, require_complete=False)


if __name__ == "__main__":
    unittest.main()
