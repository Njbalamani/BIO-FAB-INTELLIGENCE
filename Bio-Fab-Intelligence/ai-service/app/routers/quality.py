"""Batch quality risk analysis."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION
from ..ml_core import registry
from ..schemas import QualityAnalyzeRequest, QualityAnalyzeResponse

router = APIRouter(tags=["quality"])


@router.post("/ai/v1/quality/analyze", response_model=QualityAnalyzeResponse)
def analyze(req: QualityAnalyzeRequest) -> QualityAnalyzeResponse:
    result = registry.predict_quality(req.model_dump())
    return QualityAnalyzeResponse(
        risk_score=result["risk_score"],
        risk_level=result["risk_level"],
        pass_probability=result["pass_probability"],
        contributing_factors=result["contributing_factors"],
        model_name="xgboost-quality",
        model_version=MODEL_VERSION,
        metrics=result["metrics"],
        disclaimer=DISCLAIMER,
    )
