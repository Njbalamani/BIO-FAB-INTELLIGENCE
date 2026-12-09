"""API-level tests for the BioFab AI service.

The TestClient context manager triggers the FastAPI lifespan, which trains the
models on synthetic data once.
"""
from __future__ import annotations

from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def setup_module(module):
    # Enter the lifespan context so models are trained before tests run.
    client.__enter__()


def teardown_module(module):
    client.__exit__(None, None, None)


def test_health():
    r = client.get("/ai/v1/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert body["models_loaded"]["yield"] is True
    assert "disclaimer" in body


def test_yield_estimate():
    r = client.post("/ai/v1/yield/estimate", json={
        "organism": "CHO-K1",
        "initial_volume_liters": 1000,
        "planned_duration_hours": 144,
        "temperature": 37.0,
        "ph": 7.0,
        "dissolved_oxygen": 40.0,
        "agitation_speed": 250,
        "planned_quantity": 50,
    })
    assert r.status_code == 200
    body = r.json()
    assert 0.0 <= body["predicted_yield_percent"] <= 100.0
    assert body["confidence_lower"] <= body["predicted_yield_percent"] <= body["confidence_upper"]
    assert isinstance(body["explanation"], list)
    assert body["disclaimer"]


def test_bioprocess_analyze_flags_anomaly():
    r = client.post("/ai/v1/bioprocess/analyze", json={
        "points": [
            {"parameter": "temperature", "value": 45.0},
            {"parameter": "ph", "value": 7.0},
            {"parameter": "dissolved_oxygen", "value": 40.0},
            {"parameter": "agitation_speed", "value": 250.0},
            {"parameter": "pressure", "value": 1.2},
        ]
    })
    assert r.status_code == 200
    body = r.json()
    assert body["anomaly_count"] >= 1
    assert body["overall_risk"] in {"LOW", "MEDIUM", "HIGH"}
    assert body["recommendations"]


def test_deviations_detect():
    r = client.post("/ai/v1/deviations/detect", json={
        "points": [
            {"parameter": "ph", "value": 9.5},
            {"parameter": "temperature", "value": 37.0},
        ]
    })
    assert r.status_code == 200
    body = r.json()
    assert body["count"] >= 1
    assert body["max_severity"] in {"LOW", "MEDIUM", "HIGH", "CRITICAL"}


def test_equipment_predict():
    r = client.post("/ai/v1/equipment/predict", json={
        "operating_hours": 18000,
        "age_days": 3400,
        "health_score": 45,
        "recent_downtime_hours": 100,
        "maintenance_count": 3,
    })
    assert r.status_code == 200
    body = r.json()
    assert 0.0 <= body["failure_probability"] <= 1.0
    assert body["risk_level"] in {"LOW", "MEDIUM", "HIGH"}
    assert body["predicted_rul_hours"] >= 0


def test_quality_analyze():
    r = client.post("/ai/v1/quality/analyze", json={
        "purity": 99.0, "titer": 95.0, "aggregation": 1.0, "endotoxin": 0.1, "ph_deviation": 0.0,
    })
    assert r.status_code == 200
    body = r.json()
    assert 0.0 <= body["risk_score"] <= 1.0
    assert body["risk_level"] in {"LOW", "MEDIUM", "HIGH"}
    assert isinstance(body["contributing_factors"], list)


def test_fermentation_predict():
    history = [{"timestamp": f"2026-01-01T{h:02d}:00:00", "value": 10 + h * 0.5} for h in range(12)]
    r = client.post("/ai/v1/fermentation/predict", json={
        "parameter": "titer",
        "history": history,
        "horizon_hours": 6,
        "interval_minutes": 60,
    })
    assert r.status_code == 200
    body = r.json()
    assert body["trend"] == "increasing"
    assert len(body["forecast"]) > 0
    assert body["forecast"][0]["hours_ahead"] > 0


def test_optimize_endpoint():
    r = client.post("/ai/v1/bioprocess/optimize", json={
        "points": [
            {"parameter": "temperature", "value": 41.0},
            {"parameter": "ph", "value": 7.0},
        ]
    })
    assert r.status_code == 200
    body = r.json()
    assert "expected_improvement_percent" in body
