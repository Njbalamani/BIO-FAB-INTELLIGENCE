"""Runtime configuration for the BioFab AI service.

All datasets are SYNTHETIC / SIMULATED and are generated deterministically from a
fixed seed. They are suitable for engineering validation and demos, NOT for
clinical, pharmaceutical, or regulatory decision-making.
"""
from __future__ import annotations

import os
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_DIR = Path(os.getenv("MODEL_DIR", BASE_DIR / "artifacts"))
MODEL_DIR.mkdir(parents=True, exist_ok=True)

RANDOM_SEED = int(os.getenv("RANDOM_SEED", "42"))

APP_VERSION = "1.0.0"
MODEL_VERSION = os.getenv("MODEL_VERSION", "v1.0.0")

# Operating envelope used by the anomaly detector and deviation checks.
# These ranges are illustrative process-control targets, not biological specs.
OPERATING_ENVELOPE = {
    "temperature": {"target": 37.0, "min": 34.0, "max": 40.0, "unit": "C"},
    "ph": {"target": 7.0, "min": 6.5, "max": 7.6, "unit": "pH"},
    "dissolved_oxygen": {"target": 40.0, "min": 20.0, "max": 60.0, "unit": "%"},
    "agitation_speed": {"target": 250.0, "min": 150.0, "max": 350.0, "unit": "rpm"},
    "pressure": {"target": 1.2, "min": 0.9, "max": 1.6, "unit": "bar"},
}

DISCLAIMER = (
    "Predictions are produced by machine-learning models trained on SYNTHETIC "
    "simulation data. They are NOT validated biological or pharmaceutical "
    "conclusions and must not be used for clinical or GMP release decisions."
)
