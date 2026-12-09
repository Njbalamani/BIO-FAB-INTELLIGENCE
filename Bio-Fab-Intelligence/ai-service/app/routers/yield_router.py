"""Production yield estimation."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION
from ..ml_core import registry
from ..schemas import YieldEstimateRequest, YieldEstimateResponse

router = APIRouter(tags=["yield"])


@router.post("/ai/v1/yield/estimate", response_model=YieldEstimateResponse)
def estimate(req: YieldEstimateRequest) -> YieldEstimateResponse:
    result = registry.predict_yield(req.model_dump())
    return YieldEstimateResponse(
        predicted_yield=result["predicted_yield"],
        predicted_yield_percent=result["predicted_yield_percent"],
        confidence_lower=result["confidence_lower"],
        confidence_upper=result["confidence_upper"],
        explanation=result["explanation"],
        model_name="xgboost-yield" if True else "gbm-yield",
        model_version=MODEL_VERSION,
        horizon_hours=float(req.horizon_hours or 24.0),
        metrics=result["metrics"],
        disclaimer=DISCLAIMER,
    )
