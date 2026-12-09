"""Health and metadata endpoints for the BioFab AI service."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import APP_VERSION, DISCLAIMER, MODEL_VERSION
from ..ml_core import registry
from ..schemas import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/ai/v1/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(
        status="ok" if registry.loaded else "starting",
        service="biofab-ai-service",
        version=APP_VERSION,
        models_loaded={
            "yield": registry.yield_model is not None,
            "equipment": registry.equipment_model is not None,
            "quality": registry.quality_model is not None,
            "anomaly": registry.anomaly_model is not None,
        },
        disclaimer=DISCLAIMER,
    )


@router.get("/ai/v1/models")
def models_info():
    return {
        "model_version": MODEL_VERSION,
        "yield": {**registry.yield_metrics, "features": registry.yield_features},
        "equipment": {**registry.equipment_metrics, "features": registry.equipment_features},
        "quality": {**registry.quality_metrics, "features": registry.quality_features},
        "anomaly": {"type": "IsolationForest", "contamination": 0.02},
        "disclaimer": DISCLAIMER,
    }
