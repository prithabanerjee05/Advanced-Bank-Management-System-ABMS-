"""
=============================================================================
Bank Management System — FastAPI ML Microservice
=============================================================================
Exposes a REST endpoint that accepts transaction feature vectors and returns
anomaly scores from the pre-trained Isolation Forest model.

Endpoints:
    GET  /health   — Readiness probe
    POST /predict  — Anomaly detection inference

Usage:
    uvicorn main:app --host 0.0.0.0 --port 8000 --reload
=============================================================================
"""

import os
import numpy as np
try:
    import joblib
except ImportError:
    try:
        from sklearn.externals import joblib
    except ImportError:
        try:
            from sklearn.utils import joblib
        except ImportError:
            raise ImportError(
                "joblib is not installed. Please install it via 'pip install joblib'."
            )
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from typing import Optional

# =============================================================================
# APP INITIALIZATION
# =============================================================================

app = FastAPI(
    title="BMS Fraud Detection API",
    description="ML-powered anomaly detection for banking transactions",
    version="1.0.0"
)

# Enable CORS for local development (Java Swing HTTP client)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# =============================================================================
# MODEL LOADING
# =============================================================================

MODEL_PATH = os.path.join(os.path.dirname(__file__), "model", "isolation_forest.joblib")
SCALER_PATH = os.path.join(os.path.dirname(__file__), "model", "scaler.joblib")

model = None
scaler = None


@app.on_event("startup")
def load_model():
    """Load the pre-trained Isolation Forest model and scaler on startup."""
    global model, scaler

    if not os.path.exists(MODEL_PATH):
        print(f"[WARNING] Model not found at {MODEL_PATH}")
        print("[WARNING] Run 'python train_model.py' first to train the model.")
        return

    model = joblib.load(MODEL_PATH)
    scaler = joblib.load(SCALER_PATH)
    print(f"[INFO] Model loaded from {MODEL_PATH}")
    print(f"[INFO] Scaler loaded from {SCALER_PATH}")


# =============================================================================
# REQUEST / RESPONSE SCHEMAS
# =============================================================================

class PredictionRequest(BaseModel):
    """
    Feature vector for a single transaction to be scored.

    Fields:
        amount_zscore:       How many σ the transfer amount deviates from historical mean
        velocity_1h:         Number of transfers by this account in the last hour
        std_dev_transfers:   Historical σ of the sender's past transfer amounts
        ip_locality_score:   IP locality differential (0=same region, 1=very different)
    """
    amount_zscore: float = Field(..., description="Z-score of the transaction amount")
    velocity_1h: float = Field(..., ge=0, description="Transfer count in last hour")
    std_dev_transfers: float = Field(..., ge=0, description="Std dev of historical transfers")
    ip_locality_score: float = Field(..., ge=0, le=1, description="IP locality score [0,1]")


class PredictionResponse(BaseModel):
    """
    Anomaly detection result.

    Fields:
        anomaly_score:  Normalized score in [0, 1] where higher = more anomalous
        is_anomaly:     Boolean flag (True if score >= threshold)
        raw_score:      Raw decision function output from Isolation Forest
        threshold:      The threshold used for classification
    """
    anomaly_score: float
    is_anomaly: bool
    raw_score: float
    threshold: float


# =============================================================================
# ENDPOINTS
# =============================================================================

@app.get("/health")
def health_check():
    """Readiness probe — confirms the API and model are operational."""
    return {
        "status": "healthy",
        "model_loaded": model is not None,
        "scaler_loaded": scaler is not None
    }


@app.post("/predict", response_model=PredictionResponse)
def predict_anomaly(request: PredictionRequest):
    """
    Score a transaction for anomaly detection.

    The Isolation Forest's decision_function returns values where:
        - More negative values = more anomalous
        - More positive values = more normal

    We normalize this to a [0, 1] scale where:
        - 0.0 = completely normal
        - 1.0 = highly anomalous

    Threshold: 0.7 (configurable) — scores above this trigger quarantine.
    """
    if model is None or scaler is None:
        raise HTTPException(
            status_code=503,
            detail="Model not loaded. Run 'python train_model.py' first."
        )

    # Build feature vector in the same order as training
    features = np.array([[
        request.amount_zscore,
        request.velocity_1h,
        request.std_dev_transfers,
        request.ip_locality_score
    ]])

    # Scale features using the same scaler from training
    features_scaled = scaler.transform(features)

    # Get raw anomaly score from decision function
    # Negative = anomalous, Positive = normal
    raw_score = model.decision_function(features_scaled)[0]

    # Get prediction: 1 = normal, -1 = anomaly
    prediction = model.predict(features_scaled)[0]

    # Normalize raw_score to [0, 1] where higher = more anomalous
    # The decision function typically ranges from about -0.5 to 0.5
    # We use a sigmoid-like mapping: anomaly_score = 1 / (1 + exp(5 * raw_score))
    normalized_score = 1.0 / (1.0 + np.exp(5.0 * raw_score))
    normalized_score = float(np.clip(normalized_score, 0.0, 1.0))

    # Threshold for quarantine decision
    threshold = 0.7

    return PredictionResponse(
        anomaly_score=round(normalized_score, 4),
        is_anomaly=normalized_score >= threshold,
        raw_score=round(float(raw_score), 4),
        threshold=threshold
    )


# =============================================================================
# MAIN (for direct execution)
# =============================================================================

if __name__ == "__main__":
    import uvicorn
    print("[INFO] Starting BMS Fraud Detection API on http://localhost:8000")
    uvicorn.run(app, host="0.0.0.0", port=8000, reload=True)
