"""Model-level unit tests that do not require the HTTP layer."""
from __future__ import annotations

import numpy as np

from app import data_gen
from app.ml_core import ModelRegistry


def test_synthetic_datasets_shapes():
    X, y, feats = data_gen.generate_yield_dataset(n_samples=200)
    assert X.shape == (200, 7)
    assert len(feats) == 7
    assert y.min() >= 0 and y.max() <= 100

    Xe, ye, feats_e = data_gen.generate_equipment_dataset(n_samples=200)
    assert Xe.shape[0] == 200
    assert set(np.unique(ye)).issubset({0, 1})

    Xq, yq, feats_q = data_gen.generate_quality_dataset(n_samples=200)
    assert Xq.shape[1] == 5


def test_registry_trains_and_predicts():
    reg = ModelRegistry()
    reg.train_all()
    assert reg.loaded
    yield_res = reg.predict_yield({"ph": 9.5, "temperature": 45})
    assert 0 <= yield_res["predicted_yield_percent"] <= 100
    eq = reg.predict_equipment({"operating_hours": 19000, "health_score": 30})
    assert 0 <= eq["failure_probability"] <= 1
    q = reg.predict_quality({"purity": 60, "aggregation": 9, "endotoxin": 4})
    assert 0 <= q["risk_score"] <= 1
