"""Equipment failure prediction and remaining-useful-life estimation."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION
from ..ml_core import registry
from ..schemas import EquipmentPredictRequest, EquipmentPredictResponse

router = APIRouter(tags=["equipment"])


@router.post("/ai/v1/equipment/predict", response_model=EquipmentPredictResponse)
def predict(req: EquipmentPredictRequest) -> EquipmentPredictResponse:
    result = registry.predict_equipment(req.model_dump())
    return EquipmentPredictResponse(
        failure_probability=result["failure_probability"],
        risk_level=result["risk_level"],
        predicted_rul_hours=result["predicted_rul_hours"],
        recommendation=result["recommendation"],
        explanation=result["explanation"],
        model_name="xgboost-equipment" ,
        model_version=MODEL_VERSION,
        metrics=result["metrics"],
        disclaimer=DISCLAIMER,
    )
