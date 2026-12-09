"""Core ML training, prediction and explainability for BioFab AI.

Design notes
------------
* Models are trained once at service startup on SYNTHETIC data (see data_gen).
* XGBoost is used when available, otherwise scikit-learn gradient boosting is
  used as a fallback. SHAP explanations are used when available, otherwise a
  feature-importance fallback is returned.
* Every response includes a model name/version and a scientific disclaimer.
"""
from __future__ import annotations

import logging
from typing import Any, Dict, List, Tuple

import joblib
import numpy as np
from sklearn.ensemble import (
    GradientBoostingClassifier,
    GradientBoostingRegressor,
    IsolationForest,
)
from sklearn.metrics import (
    accuracy_score,
    mean_absolute_error,
    r2_score,
    roc_auc_score,
)
from sklearn.model_selection import train_test_split

from . import config, data_gen

logger = logging.getLogger(__name__)

try:  # optional heavy dependency
    from xgboost import XGBClassifier, XGBRegressor

    HAS_XGB = True
except Exception:  # pragma: no cover
    HAS_XGB = False
    XGBClassifier = None  # type: ignore
    XGBRegressor = None  # type: ignore

try:
    import shap

    HAS_SHAP = True
except Exception:  # pragma: no cover
    HAS_SHAP = False
    shap = None  # type: ignore


def _make_regressor():
    if HAS_XGB:
        return XGBRegressor(
            n_estimators=200,
            max_depth=4,
            learning_rate=0.08,
            subsample=0.9,
            colsample_bytree=0.9,
            random_state=config.RANDOM_SEED,
            n_jobs=2,
        )
    return GradientBoostingRegressor(random_state=config.RANDOM_SEED)


def _make_classifier():
    if HAS_XGB:
        return XGBClassifier(
            n_estimators=200,
            max_depth=4,
            learning_rate=0.08,
            subsample=0.9,
            colsample_bytree=0.9,
            random_state=config.RANDOM_SEED,
            n_jobs=2,
            eval_metric="logloss",
        )
    return GradientBoostingClassifier(random_state=config.RANDOM_SEED)


class ModelRegistry:
    def __init__(self) -> None:
        self.yield_model = None
        self.yield_metrics: Dict[str, float] = {}
        self.yield_features: List[str] = []
        self.yield_residual_std = 5.0

        self.equipment_model = None
        self.equipment_metrics: Dict[str, float] = {}
        self.equipment_features: List[str] = []

        self.quality_model = None
        self.quality_metrics: Dict[str, float] = {}
        self.quality_features: List[str] = []

        self.anomaly_model = None

        self.version = config.MODEL_VERSION
        self.loaded = False

    # ------------------------------------------------------------------ train
    def train_all(self) -> None:
        self._train_yield()
        self._train_equipment()
        self._train_quality()
        self._train_anomaly()
        self.loaded = True
        logger.info("All BioFab AI models trained and loaded (version=%s)", self.version)

    def _train_yield(self) -> None:
        X, y, features = data_gen.generate_yield_dataset(seed=config.RANDOM_SEED)
        Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, random_state=config.RANDOM_SEED)
        model = _make_regressor()
        model.fit(Xtr, ytr)
        pred = model.predict(Xte)
        self.yield_metrics = {
            "r2": float(r2_score(yte, pred)),
            "mae": float(mean_absolute_error(yte, pred)),
            "rmse": float(np.sqrt(np.mean((yte - pred) ** 2))),
            "n_train": int(len(Xtr)),
            "n_test": int(len(Xte)),
        }
        self.yield_residual_std = float(np.std(yte - pred))
        self.yield_model = model
        self.yield_features = features
        self._persist("yield", model)

    def _train_equipment(self) -> None:
        X, y, features = data_gen.generate_equipment_dataset(seed=config.RANDOM_SEED + 1)
        Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, random_state=config.RANDOM_SEED)
        model = _make_classifier()
        model.fit(Xtr, ytr)
        proba = model.predict_proba(Xte)[:, 1]
        pred = (proba >= 0.5).astype(int)
        metrics = {
            "accuracy": float(accuracy_score(yte, pred)),
            "n_train": int(len(Xtr)),
            "n_test": int(len(Xte)),
        }
        try:
            metrics["roc_auc"] = float(roc_auc_score(yte, proba))
        except Exception:
            metrics["roc_auc"] = float("nan")
        self.equipment_metrics = metrics
        self.equipment_model = model
        self.equipment_features = features
        self._persist("equipment", model)

    def _train_quality(self) -> None:
        X, y, features = data_gen.generate_quality_dataset(seed=config.RANDOM_SEED + 2)
        Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, random_state=config.RANDOM_SEED)
        model = _make_classifier()
        model.fit(Xtr, ytr)
        proba = model.predict_proba(Xte)[:, 1]
        pred = (proba >= 0.5).astype(int)
        metrics = {
            "accuracy": float(accuracy_score(yte, pred)),
            "n_train": int(len(Xtr)),
            "n_test": int(len(Xte)),
        }
        try:
            metrics["roc_auc"] = float(roc_auc_score(yte, proba))
        except Exception:
            metrics["roc_auc"] = float("nan")
        self.quality_metrics = metrics
        self.quality_model = model
        self.quality_features = features
        self._persist("quality", model)

    def _train_anomaly(self) -> None:
        X = data_gen.generate_normal_operating_readings(seed=config.RANDOM_SEED + 3)
        model = IsolationForest(
            n_estimators=200, contamination=0.02, random_state=config.RANDOM_SEED
        )
        model.fit(X)
        self.anomaly_model = model

    # --------------------------------------------------------------- persist
    def _persist(self, name: str, model) -> None:
        try:
            path = config.MODEL_DIR / f"{name}_{self.version}.joblib"
            joblib.dump({"model": model, "version": self.version, "name": name}, path)
        except Exception as exc:  # pragma: no cover
            logger.warning("Could not persist %s model: %s", name, exc)

    # ----------------------------------------------------------- explanation
    def _explain(self, model, features: List[str], x: np.ndarray, top_k: int = 5) -> List[Dict[str, Any]]:
        x = x.reshape(1, -1)
        if HAS_SHAP:
            try:
                explainer = shap.TreeExplainer(model)
                values = explainer.shap_values(x)
                if isinstance(values, list):
                    values = values[-1]
                values = np.asarray(values).reshape(-1)
                pairs = list(zip(features, values.tolist()))
                pairs.sort(key=lambda p: abs(p[1]), reverse=True)
                return [{"feature": f, "contribution": round(float(v), 4)} for f, v in pairs[:top_k]]
            except Exception as exc:  # pragma: no cover
                logger.warning("SHAP failed, using feature importance fallback: %s", exc)
        # Fallback: global feature importances scaled by deviation of x from its
        # training-scale is not available here, so return raw importances.
        try:
            importances = np.asarray(model.feature_importances_).reshape(-1)
        except Exception:
            importances = np.zeros(len(features))
        pairs = list(zip(features, importances.tolist()))
        pairs.sort(key=lambda p: abs(p[1]), reverse=True)
        return [{"feature": f, "contribution": round(float(v), 4)} for f, v in pairs[:top_k]]

    # ------------------------------------------------------------- predictors
    def predict_yield(self, features: Dict[str, Any]) -> Dict[str, Any]:
        organism = str(features.get("organism") or "CHO-K1")
        organism_idx = data_gen.ORGANISMS.index(organism) if organism in data_gen.ORGANISMS else 0
        x = np.array([
            organism_idx,
            float(features.get("initial_volume_liters") or 1000.0),
            float(features.get("planned_duration_hours") or 120.0),
            float(features.get("temperature") or 37.0),
            float(features.get("ph") or 7.0),
            float(features.get("dissolved_oxygen") or 40.0),
            float(features.get("agitation_speed") or 250.0),
        ], dtype=float)
        pct = float(self.yield_model.predict(x.reshape(1, -1))[0])
        pct = float(np.clip(pct, 0.0, 100.0))
        margin = 1.96 * self.yield_residual_std
        lower = float(np.clip(pct - margin, 0.0, 100.0))
        upper = float(np.clip(pct + margin, 0.0, 100.0))
        planned_qty = float(features.get("planned_quantity") or 0.0)
        predicted_yield = planned_qty * pct / 100.0 if planned_qty else pct
        return {
            "predicted_yield": round(predicted_yield, 3),
            "predicted_yield_percent": round(pct, 3),
            "confidence_lower": round(lower, 3),
            "confidence_upper": round(upper, 3),
            "explanation": self._explain(self.yield_model, self.yield_features, x),
            "metrics": {k: round(v, 4) for k, v in self.yield_metrics.items()},
        }

    def predict_equipment(self, features: Dict[str, Any]) -> Dict[str, Any]:
        operating_hours = float(features.get("operating_hours") or 0.0)
        age_days = float(features.get("age_days") or 0.0)
        health = float(features.get("health_score") or 80.0)
        downtime = float(features.get("recent_downtime_hours") or 0.0)
        maint = float(features.get("maintenance_count") or 0.0)
        x = np.array([operating_hours, age_days, health, downtime, maint], dtype=float)
        proba = float(self.equipment_model.predict_proba(x.reshape(1, -1))[0, 1])
        if proba >= 0.66:
            risk = "HIGH"
        elif proba >= 0.33:
            risk = "MEDIUM"
        else:
            risk = "LOW"
        # Heuristic remaining-useful-life estimate (clearly simulated).
        rul = max(0.0, (health / 100.0) * 5000.0 - operating_hours * 0.2 - downtime * 5.0)
        if risk == "HIGH":
            rec = "Schedule corrective maintenance within 7 days; increase monitoring frequency."
        elif risk == "MEDIUM":
            rec = "Plan preventive maintenance within 30 days and review operating parameters."
        else:
            rec = "Equipment within expected operating envelope; continue routine schedule."
        return {
            "failure_probability": round(proba, 4),
            "risk_level": risk,
            "predicted_rul_hours": round(rul, 1),
            "recommendation": rec,
            "explanation": self._explain(self.equipment_model, self.equipment_features, x),
            "metrics": {k: (round(v, 4) if isinstance(v, float) and np.isfinite(v) else v)
                        for k, v in self.equipment_metrics.items()},
        }

    def predict_quality(self, features: Dict[str, Any]) -> Dict[str, Any]:
        purity = float(features.get("purity") or 95.0)
        titer = float(features.get("titer") or 85.0)
        aggregation = float(features.get("aggregation") or 2.0)
        endotoxin = float(features.get("endotoxin") or 0.5)
        ph_dev = float(features.get("ph_deviation") or 0.0)
        x = np.array([purity, titer, aggregation, endotoxin, ph_dev], dtype=float)
        pass_proba = float(self.quality_model.predict_proba(x.reshape(1, -1))[0, 1])
        risk_score = float(1.0 - pass_proba)
        if risk_score >= 0.66:
            level = "HIGH"
        elif risk_score >= 0.33:
            level = "MEDIUM"
        else:
            level = "LOW"
        return {
            "risk_score": round(risk_score, 4),
            "risk_level": level,
            "pass_probability": round(pass_proba, 4),
            "contributing_factors": self._explain(self.quality_model, self.quality_features, x),
            "metrics": {k: (round(v, 4) if isinstance(v, float) and np.isfinite(v) else v)
                        for k, v in self.quality_metrics.items()},
        }

    def analyze_points(self, points: List[Dict[str, Any]]) -> Tuple[List[Dict[str, Any]], int, str]:
        """Envelope + IsolationForest based anomaly analysis per parameter."""
        env = config.OPERATING_ENVELOPE
        provided = {p["parameter"]: float(p["value"]) for p in points}
        vector = []
        for key in data_gen.ANOMALY_FEATURES:
            if key in provided:
                vector.append(provided[key])
            else:
                vector.append(env.get(key, {}).get("target", 0.0))
        vector_arr = np.array(vector, dtype=float).reshape(1, -1)
        # IsolationForest: lower decision_function => more anomalous.
        decision = float(self.anomaly_model.decision_function(vector_arr)[0])
        iso_flag = self.anomaly_model.predict(vector_arr)[0] == -1

        results: List[Dict[str, Any]] = []
        anomaly_count = 0
        worst = "LOW"
        for p in points:
            name = p["parameter"]
            value = float(p["value"])
            spec = env.get(name)
            is_anom = False
            score = 0.0
            lower = upper = None
            if spec:
                lower, upper = spec["min"], spec["max"]
                target = spec["target"]
                span = max(upper - lower, 1e-6)
                if value < lower or value > upper:
                    is_anom = True
                    score = min(1.0, abs(value - target) / span)
                else:
                    score = min(0.49, abs(value - target) / span)
            else:
                score = 0.0
            # Blend in the multivariate IsolationForest flag.
            if iso_flag and score > 0.3:
                is_anom = True
                score = max(score, min(1.0, 0.5 + abs(decision)))
            if is_anom:
                anomaly_count += 1
                if score >= 0.75:
                    worst = "HIGH"
                elif score >= 0.5 and worst != "HIGH":
                    worst = "MEDIUM"
            results.append({
                "parameter": name,
                "value": value,
                "is_anomaly": is_anom,
                "anomaly_score": round(float(score), 4),
                "lower_bound": lower,
                "upper_bound": upper,
            })
        if anomaly_count == 0:
            worst = "LOW"
        return results, anomaly_count, worst

    def detect_deviations(self, points: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        env = config.OPERATING_ENVELOPE
        deviations: List[Dict[str, Any]] = []
        for p in points:
            name = p["parameter"]
            value = float(p["value"])
            spec = env.get(name)
            if not spec:
                continue
            lower, upper, target = spec["min"], spec["max"], spec["target"]
            if lower <= value <= upper:
                continue
            span = max(upper - lower, 1e-6)
            deviation_pct = abs(value - target) / span * 100.0
            if deviation_pct >= 50:
                severity = "CRITICAL"
            elif deviation_pct >= 25:
                severity = "HIGH"
            elif deviation_pct >= 10:
                severity = "MEDIUM"
            else:
                severity = "LOW"
            direction = "above" if value > upper else "below"
            deviations.append({
                "parameter": name,
                "value": value,
                "expected": target,
                "lower_bound": lower,
                "upper_bound": upper,
                "severity": severity,
                "deviation_pct": round(deviation_pct, 2),
                "message": f"{name} is {direction} operating envelope "
                           f"({lower}-{upper} {spec['unit']}); observed {value}.",
            })
        return deviations


registry = ModelRegistry()
