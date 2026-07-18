"""
=============================================================================
Bank Management System — Synthetic Data Generator & Model Trainer
=============================================================================
Generates ~10,000 synthetic banking transactions with realistic distributions,
engineers fraud-detection features, and trains an Isolation Forest model.

Usage:
    python train_model.py

Output:
    model/isolation_forest.joblib   — Persisted trained model
    model/scaler.joblib             — Persisted feature scaler
=============================================================================
"""

import os
import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest
from sklearn.preprocessing import StandardScaler
import joblib

# Seed for reproducibility
np.random.seed(42)

# =============================================================================
# 1. SYNTHETIC DATA GENERATION
# =============================================================================

def generate_synthetic_data(n_normal: int = 9500, n_anomalous: int = 500) -> pd.DataFrame:
    """
    Generate synthetic transaction data with labeled normal and anomalous records.
    
    Normal transactions:
        - Amounts: log-normal distribution centered around $200, range $10–$5,000
        - Velocity: 1–5 transfers per hour (Poisson λ=2)
        - Std deviation of transfers: moderate (10–80)
        - IP locality score: tight cluster around 0.1–0.3
    
    Anomalous transactions (~5%):
        - Amounts: extreme values ($8,000–$50,000)
        - Velocity: burst patterns (8–25 per hour)
        - Std deviation: either very high or very low (pattern break)
        - IP locality score: high divergence (0.7–1.0)
    """
    print(f"[INFO] Generating {n_normal} normal + {n_anomalous} anomalous transactions...")

    # --- Normal transactions ---
    normal_data = pd.DataFrame({
        'amount': np.random.lognormal(mean=5.3, sigma=0.8, size=n_normal).clip(10, 5000),
        'velocity_1h': np.random.poisson(lam=2, size=n_normal).clip(0, 8),
        'std_dev_transfers': np.random.uniform(10, 80, size=n_normal),
        'ip_locality_score': np.random.beta(2, 8, size=n_normal),  # Skewed toward low values
        'label': 0  # Normal
    })

    # --- Anomalous transactions ---
    anomalous_data = pd.DataFrame({
        'amount': np.random.uniform(8000, 50000, size=n_anomalous),
        'velocity_1h': np.random.randint(8, 26, size=n_anomalous),
        'std_dev_transfers': np.concatenate([
            np.random.uniform(0, 5, size=n_anomalous // 2),       # Suspiciously low variance
            np.random.uniform(150, 300, size=n_anomalous - n_anomalous // 2)  # Suspiciously high
        ]),
        'ip_locality_score': np.random.uniform(0.7, 1.0, size=n_anomalous),
        'label': 1  # Anomalous
    })

    # Combine and shuffle
    df = pd.concat([normal_data, anomalous_data], ignore_index=True)
    df = df.sample(frac=1, random_state=42).reset_index(drop=True)

    # Compute the amount z-score relative to the full dataset
    df['amount_zscore'] = (df['amount'] - df['amount'].mean()) / df['amount'].std()

    print(f"[INFO] Dataset shape: {df.shape}")
    print(f"[INFO] Normal: {len(normal_data)}, Anomalous: {len(anomalous_data)}")
    print(f"[INFO] Feature stats:\n{df.describe().round(2)}")

    return df


# =============================================================================
# 2. FEATURE ENGINEERING & MODEL TRAINING
# =============================================================================

def train_isolation_forest(df: pd.DataFrame) -> None:
    """
    Train an Isolation Forest model on the engineered features.
    
    Features used:
        - amount_zscore:      How many σ the transfer amount deviates from mean
        - velocity_1h:        Number of transfers by this account in the last hour
        - std_dev_transfers:  Historical σ of the sender's past transfer amounts
        - ip_locality_score:  Simulated IP locality differential (0=same region, 1=very different)
    
    The model is unsupervised — it learns the boundary of "normal" and flags outliers.
    """
    feature_cols = ['amount_zscore', 'velocity_1h', 'std_dev_transfers', 'ip_locality_score']
    X = df[feature_cols].values

    # Scale features for consistent distance metrics
    scaler = StandardScaler()
    X_scaled = scaler.fit_transform(X)

    print("\n[INFO] Training Isolation Forest model...")
    print(f"[INFO] Features: {feature_cols}")
    print(f"[INFO] Training samples: {X_scaled.shape[0]}")

    # Train the Isolation Forest
    # contamination=0.05 tells the model ~5% of data is anomalous
    model = IsolationForest(
        n_estimators=200,          # Number of trees in the ensemble
        max_samples='auto',        # Subsample size for each tree
        contamination=0.05,        # Expected proportion of outliers
        max_features=1.0,          # Use all features
        random_state=42,
        n_jobs=-1                  # Use all CPU cores
    )
    model.fit(X_scaled)

    # Evaluate on training data
    predictions = model.predict(X_scaled)
    n_detected = (predictions == -1).sum()
    print(f"[INFO] Anomalies detected in training data: {n_detected} / {len(predictions)}")
    print(f"[INFO] Detection rate: {n_detected / len(predictions) * 100:.1f}%")

    # Cross-check with known labels
    if 'label' in df.columns:
        true_anomalies = df['label'].sum()
        detected_among_true = ((predictions == -1) & (df['label'] == 1)).sum()
        print(f"[INFO] True anomalies: {true_anomalies}")
        print(f"[INFO] Correctly detected: {detected_among_true} ({detected_among_true/true_anomalies*100:.1f}%)")

    # Persist model and scaler
    os.makedirs('model', exist_ok=True)
    joblib.dump(model, 'model/isolation_forest.joblib')
    joblib.dump(scaler, 'model/scaler.joblib')
    print("\n[SUCCESS] Model saved to model/isolation_forest.joblib")
    print("[SUCCESS] Scaler saved to model/scaler.joblib")


# =============================================================================
# 3. MAIN EXECUTION
# =============================================================================

if __name__ == '__main__':
    print("=" * 60)
    print("  BMS Fraud Detection — Model Training Pipeline")
    print("=" * 60)

    # Generate synthetic data
    data = generate_synthetic_data()

    # Train and persist the model
    train_isolation_forest(data)

    print("\n" + "=" * 60)
    print("  Training complete. Run 'uvicorn main:app --reload' to start the API.")
    print("=" * 60)
