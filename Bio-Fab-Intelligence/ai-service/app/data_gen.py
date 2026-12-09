"""Synthetic dataset generation for BioFab AI models.

IMPORTANT: Every dataset here is SIMULATED. The relationships encode plausible
engineering assumptions (e.g. yield falls as pH drifts from target) purely so the
ML pipelines are demonstrable. Do not interpret outputs as real biology.
"""
from __future__ import annotations

import numpy as np

ORGANISMS = ["CHO-K1", "E. coli BL21", "S. cerevisiae", "P. pastoris"]


def generate_yield_dataset(n_samples: int = 2000, seed: int = 42):
    rng = np.random.default_rng(seed)
    organism_idx = rng.integers(0, len(ORGANISMS), n_samples)
    organism_bias = np.array([8.0, -6.0, 2.0, 0.0])[organism_idx]
    initial_volume = rng.uniform(200, 5000, n_samples)
    duration = rng.uniform(48, 240, n_samples)
    temperature = rng.normal(37.0, 0.8, n_samples)
    ph = rng.normal(7.0, 0.25, n_samples)
    dissolved_oxygen = rng.normal(40.0, 8.0, n_samples)
    agitation = rng.normal(250.0, 40.0, n_samples)

    # Base yield with plausible engineering relationships + noise.
    base = 78.0 + organism_bias
    duration_factor = -np.abs(duration - 144.0) * 0.06
    temp_penalty = -np.abs(temperature - 37.0) * 6.0
    ph_penalty = -np.abs(ph - 7.0) * 20.0
    do_penalty = -np.abs(dissolved_oxygen - 40.0) * 0.15
    agitation_penalty = -np.abs(agitation - 250.0) * 0.02
    volume_penalty = -np.abs(np.log(initial_volume) - np.log(1000.0)) * 2.0
    noise = rng.normal(0, 2.5, n_samples)

    yield_pct = base + duration_factor + temp_penalty + ph_penalty + do_penalty
    yield_pct += agitation_penalty + volume_penalty + noise
    yield_pct = np.clip(yield_pct, 30.0, 100.0)

    X = np.column_stack([
        organism_idx, initial_volume, duration, temperature, ph,
        dissolved_oxygen, agitation,
    ]).astype(float)
    feature_names = [
        "organism_idx", "initial_volume_liters", "planned_duration_hours",
        "temperature", "ph", "dissolved_oxygen", "agitation_speed",
    ]
    return X, yield_pct.astype(float), feature_names


def generate_equipment_dataset(n_samples: int = 2000, seed: int = 43):
    rng = np.random.default_rng(seed)
    operating_hours = rng.uniform(100, 20000, n_samples)
    age_days = rng.uniform(30, 3650, n_samples)
    health_score = rng.uniform(40, 100, n_samples)
    downtime = rng.uniform(0, 120, n_samples)
    maintenance_count = rng.integers(0, 25, n_samples)

    # Latent failure propensity -> Bernoulli label.
    logit = (
        (operating_hours / 20000.0) * 2.5
        + (age_days / 3650.0) * 2.0
        - (health_score / 100.0) * 3.0
        + (downtime / 120.0) * 1.5
        - (maintenance_count / 25.0) * 1.0
        - 1.0
    )
    prob = 1.0 / (1.0 + np.exp(-logit))
    y = (rng.uniform(0, 1, n_samples) < prob).astype(int)

    X = np.column_stack([operating_hours, age_days, health_score, downtime, maintenance_count]).astype(float)
    feature_names = [
        "operating_hours", "age_days", "health_score", "recent_downtime_hours",
        "maintenance_count",
    ]
    return X, y, feature_names


def generate_quality_dataset(n_samples: int = 2000, seed: int = 44):
    rng = np.random.default_rng(seed)
    purity = rng.uniform(80, 100, n_samples)
    titer = rng.uniform(50, 120, n_samples)
    aggregation = rng.uniform(0, 10, n_samples)
    endotoxin = rng.uniform(0, 5, n_samples)
    ph_deviation = np.abs(rng.normal(0, 0.3, n_samples))

    # Pass if purity high, aggregation/endotoxin low, ph deviation small.
    score = (
        0.04 * (purity - 80)
        - 0.15 * aggregation
        - 0.30 * endotoxin
        - 2.0 * ph_deviation
        + 0.02 * (titer - 50) / 70.0
        - 1.5
    )
    y = (score > 0).astype(int)  # 1 = pass

    X = np.column_stack([purity, titer, aggregation, endotoxin, ph_deviation]).astype(float)
    feature_names = ["purity", "titer", "aggregation", "endotoxin", "ph_deviation"]
    return X, y, feature_names


def generate_normal_operating_readings(n_samples: int = 3000, seed: int = 45) -> np.ndarray:
    """Normal operating window used to fit the anomaly detector."""
    rng = np.random.default_rng(seed)
    temperature = rng.normal(37.0, 0.5, n_samples)
    ph = rng.normal(7.0, 0.12, n_samples)
    do = rng.normal(40.0, 4.0, n_samples)
    agitation = rng.normal(250.0, 15.0, n_samples)
    pressure = rng.normal(1.2, 0.05, n_samples)
    return np.column_stack([temperature, ph, do, agitation, pressure]).astype(float)


ANOMALY_FEATURES = ["temperature", "ph", "dissolved_oxygen", "agitation_speed", "pressure"]
