"""Bioprocess anomaly analysis and optimization recommendations."""
from __future__ import annotations

from fastapi import APIRouter

from ..config import DISCLAIMER, MODEL_VERSION, OPERATING_ENVELOPE
from ..ml_core import registry
from ..schemas import AnalyzeRequest, AnalyzeResponse

router = APIRouter(tags=["bioprocess"])


@router.post("/ai/v1/bioprocess/analyze", response_model=AnalyzeResponse)
def analyze(req: AnalyzeRequest) -> AnalyzeResponse:
    points = [p.model_dump() for p in req.points]
    results, anomaly_count, worst = registry.analyze_points(points)

    recommendations = []
    for r in results:
        if r["is_anomaly"]:
            spec = OPERATING_ENVELOPE.get(r["parameter"])
            if spec:
                recommendations.append(
                    f"Adjust {r['parameter']} toward target {spec['target']} {spec['unit']}"
                )
    if not recommendations:
        recommendations.append("All parameters within operating envelope; continue normal operation.")

    return AnalyzeResponse(
        overall_risk=worst,
        anomaly_count=anomaly_count,
        results=results,
        recommendations=recommendations,
        model_name="isolation-forest+envelope",
        model_version=MODEL_VERSION,
        disclaimer=DISCLAIMER,
    )


@router.post("/ai/v1/bioprocess/optimize")
def optimize(req: AnalyzeRequest):
    """Recommend setpoints that move out-of-band parameters toward targets and
    estimate yield impact using the yield model."""
    points = [p.model_dump() for p in req.points]
    provided = {p["parameter"]: float(p["value"]) for p in points}

    recommended = dict(provided)
    changes = []
    for name, value in provided.items():
        spec = OPERATING_ENVELOPE.get(name)
        if not spec:
            continue
        if value < spec["min"] or value > spec["max"]:
            recommended[name] = spec["target"]
            changes.append({
                "parameter": name,
                "current": value,
                "recommended": spec["target"],
                "unit": spec["unit"],
                "reason": "outside operating envelope",
            })

    # Estimate yield impact via the yield model (relative comparison).
    base_features = {
        "temperature": provided.get("temperature", 37.0),
        "ph": provided.get("ph", 7.0),
        "dissolved_oxygen": provided.get("dissolved_oxygen", 40.0),
        "agitation_speed": provided.get("agitation_speed", 250.0),
    }
    optimized_features = dict(base_features)
    optimized_features.update({
        "temperature": recommended.get("temperature", base_features["temperature"]),
        "ph": recommended.get("ph", base_features["ph"]),
        "dissolved_oxygen": recommended.get("dissolved_oxygen", base_features["dissolved_oxygen"]),
        "agitation_speed": recommended.get("agitation_speed", base_features["agitation_speed"]),
    })
    base_yield = registry.predict_yield(base_features)["predicted_yield_percent"]
    opt_yield = registry.predict_yield(optimized_features)["predicted_yield_percent"]

    return {
        "status": "ok",
        "changes": changes,
        "current_yield_percent": base_yield,
        "optimized_yield_percent": opt_yield,
        "expected_improvement_percent": round(opt_yield - base_yield, 3),
        "model_name": "yield-regressor",
        "model_version": MODEL_VERSION,
        "disclaimer": DISCLAIMER,
    }
