"""Process deviation detection."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION
from ..ml_core import registry
from ..schemas import DeviationDetectRequest, DeviationDetectResponse

router = APIRouter(tags=["deviations"])


@router.post("/ai/v1/deviations/detect", response_model=DeviationDetectResponse)
def detect(req: DeviationDetectRequest) -> DeviationDetectResponse:
    points = [p.model_dump() for p in req.points]
    deviations = registry.detect_deviations(points)
    order = {"LOW": 0, "MEDIUM": 1, "HIGH": 2, "CRITICAL": 3}
    max_sev = "LOW"
    for d in deviations:
        if order[d["severity"]] > order[max_sev]:
            max_sev = d["severity"]
    return DeviationDetectResponse(
        deviations=deviations,
        count=len(deviations),
        max_severity=max_sev,
        model_name="envelope-deviation-detector",
        model_version=MODEL_VERSION,
        disclaimer=DISCLAIMER,
    )
