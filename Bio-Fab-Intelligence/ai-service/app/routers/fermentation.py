"""Fermentation trend analysis and performance forecasting."""
from __future__ import annotations

import numpy as np
from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION
from ..schemas import FermentationPredictRequest, FermentationPredictResponse

router = APIRouter(tags=["fermentation"])


def _r2(y_true: np.ndarray, y_pred: np.ndarray) -> float:
    ss_res = float(np.sum((y_true - y_pred) ** 2))
    ss_tot = float(np.sum((y_true - np.mean(y_true)) ** 2))
    return 1.0 - ss_res / ss_tot if ss_tot > 0 else 0.0


@router.post("/ai/v1/fermentation/predict", response_model=FermentationPredictResponse)
def predict(req: FermentationPredictRequest) -> FermentationPredictResponse:
    history = req.history
    if len(history) < 3:
        return FermentationPredictResponse(
            parameter=req.parameter,
            forecast=[],
            trend="insufficient_data",
            model_name="polynomial-trend",
            model_version=MODEL_VERSION,
            metrics={"points": float(len(history))},
            disclaimer=DISCLAIMER,
        )

    x = np.arange(len(history), dtype=float)
    y = np.array([p.value for p in history], dtype=float)

    degree = 2 if len(history) >= 8 else 1
    coeffs = np.polyfit(x, y, degree)
    fitted = np.polyval(coeffs, x)
    metrics = {
        "r2": round(_r2(y, fitted), 4),
        "points": float(len(history)),
        "degree": float(degree),
    }

    # Assume history is sampled at interval_minutes; forecast horizon_hours ahead.
    interval = max(req.interval_minutes, 1.0)
    future_steps = int(np.ceil(req.horizon_hours * 60.0 / interval))
    last_x = x[-1]
    forecast = []
    for step in range(1, future_steps + 1):
        fx = last_x + step
        value = float(np.polyval(coeffs, fx))
        forecast.append({
            "step": step,
            "hours_ahead": round(step * interval / 60.0, 2),
            "predicted_value": round(value, 4),
        })

    slope = float(np.polyval(np.polyder(coeffs), last_x))
    if abs(slope) < 1e-3 * max(abs(y.mean()), 1e-6):
        trend = "stable"
    elif slope > 0:
        trend = "increasing"
    else:
        trend = "decreasing"

    return FermentationPredictResponse(
        parameter=req.parameter,
        forecast=forecast,
        trend=trend,
        model_name="polynomial-trend",
        model_version=MODEL_VERSION,
        metrics=metrics,
        disclaimer=DISCLAIMER,
    )
