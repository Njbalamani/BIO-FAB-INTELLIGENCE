"""BioFab Intelligence - AI/ML microservice (FastAPI).

Runs a set of machine-learning models (trained at startup on synthetic, clearly
labelled data) that expose bioprocess analytics endpoints under /ai/v1.

WARNING: All models are trained on SIMULATED data and must not be used for
clinical, pharmaceutical, or GMP release decisions.
"""
from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .config import APP_VERSION, DISCLAIMER
from .ml_core import registry
from .routers import (
    bioprocess,
    deviations,
    equipment,
    fermentation,
    health,
    quality,
    yield_router,
)

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("biofab.ai")


@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("Training BioFab AI models on synthetic data...")
    registry.train_all()
    logger.info("Model registry ready.")
    yield
    logger.info("BioFab AI service shutting down.")


app = FastAPI(
    title="BioFab Intelligence AI Service",
    version=APP_VERSION,
    description=DISCLAIMER,
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(health.router)
app.include_router(bioprocess.router)
app.include_router(fermentation.router)
app.include_router(yield_router.router)
app.include_router(deviations.router)
app.include_router(equipment.router)
app.include_router(quality.router)


@app.get("/")
def root():
    return {
        "service": "biofab-ai-service",
        "version": APP_VERSION,
        "docs": "/docs",
        "health": "/ai/v1/health",
        "disclaimer": DISCLAIMER,
    }
