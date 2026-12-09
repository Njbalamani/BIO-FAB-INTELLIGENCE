"""Pydantic request/response schemas for the BioFab AI service."""
from __future__ import annotations

from typing import Any, Dict, List, Optional

from pydantic import BaseModel, Field


class ParameterPoint(BaseModel):
    parameter: str = Field(..., description="e.g. temperature, ph, dissolved_oxygen")
    value: float
    unit: Optional[str] = None
    timestamp: Optional[str] = None


class AnalyzeRequest(BaseModel):
    bioreactor_id: Optional[str] = None
    fermentation_run_id: Optional[str] = None
    points: List[ParameterPoint] = Field(default_factory=list)


class AnomalyResult(BaseModel):
    parameter: str
    value: float
    is_anomaly: bool
    anomaly_score: float
    lower_bound: Optional[float] = None
    upper_bound: Optional[float] = None


class AnalyzeResponse(BaseModel):
    status: str = "ok"
    overall_risk: str
    anomaly_count: int
    results: List[AnomalyResult]
    recommendations: List[str]
    model_name: str
    model_version: str
    disclaimer: str


class FermentationSeriesPoint(BaseModel):
    timestamp: str
    value: float


class FermentationPredictRequest(BaseModel):
    fermentation_run_id: Optional[str] = None
    parameter: str = "titer"
    history: List[FermentationSeriesPoint] = Field(default_factory=list)
    horizon_hours: float = 24.0
    interval_minutes: float = 60.0


class FermentationPredictResponse(BaseModel):
    status: str = "ok"
    parameter: str
    forecast: List[Dict[str, Any]]
    trend: str
    model_name: str
    model_version: str
    metrics: Dict[str, float]
    disclaimer: str


class YieldEstimateRequest(BaseModel):
    batch_id: Optional[int] = None
    fermentation_run_id: Optional[int] = None
    organism: Optional[str] = "CHO-K1"
    initial_volume_liters: Optional[float] = 1000.0
    planned_duration_hours: Optional[float] = 120.0
    planned_quantity: Optional[float] = 50.0
    temperature: Optional[float] = 37.0
    ph: Optional[float] = 7.0
    dissolved_oxygen: Optional[float] = 40.0
    agitation_speed: Optional[float] = 250.0
    horizon_hours: Optional[float] = 24.0


class YieldEstimateResponse(BaseModel):
    status: str = "ok"
    predicted_yield: float
    predicted_yield_percent: float
    confidence_lower: float
    confidence_upper: float
    explanation: List[Dict[str, Any]]
    model_name: str
    model_version: str
    horizon_hours: float
    metrics: Dict[str, float]
    disclaimer: str


class DeviationDetectRequest(BaseModel):
    fermentation_run_id: Optional[str] = None
    points: List[ParameterPoint] = Field(default_factory=list)


class DeviationItem(BaseModel):
    parameter: str
    value: float
    expected: Optional[float]
    lower_bound: Optional[float]
    upper_bound: Optional[float]
    severity: str
    deviation_pct: float
    message: str


class DeviationDetectResponse(BaseModel):
    status: str = "ok"
    deviations: List[DeviationItem]
    count: int
    max_severity: str
    model_name: str
    model_version: str
    disclaimer: str


class EquipmentPredictRequest(BaseModel):
    equipment_id: Optional[int] = None
    operating_hours: float = 5000.0
    age_days: float = 900.0
    health_score: float = 80.0
    recent_downtime_hours: float = 5.0
    maintenance_count: int = 4


class EquipmentPredictResponse(BaseModel):
    status: str = "ok"
    failure_probability: float
    risk_level: str
    predicted_rul_hours: float
    recommendation: str
    explanation: List[Dict[str, Any]]
    model_name: str
    model_version: str
    metrics: Dict[str, float]
    disclaimer: str


class QualityAnalyzeRequest(BaseModel):
    batch_id: Optional[int] = None
    purity: float = 95.0
    titer: float = 85.0
    aggregation: float = 2.0
    endotoxin: float = 0.5
    ph_deviation: float = 0.0


class QualityAnalyzeResponse(BaseModel):
    status: str = "ok"
    risk_score: float
    risk_level: str
    pass_probability: float
    contributing_factors: List[Dict[str, Any]]
    model_name: str
    model_version: str
    metrics: Dict[str, float]
    disclaimer: str


class HealthResponse(BaseModel):
    status: str
    service: str
    version: str
    models_loaded: Dict[str, bool]
    disclaimer: str
