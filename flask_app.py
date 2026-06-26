from flask import Flask, request, jsonify
import pandas as pd
import numpy as np
import pickle
import os
from sklearn.preprocessing import RobustScaler
from tabpfn.model_loading import load_fitted_tabpfn_model
from flask_cors import CORS

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import io
import base64

app = Flask(__name__)

# os.environ["TABPFN_ALLOW_CPU_LARGE_DATASET"] = "1"
# os.environ["TABPFN_DISABLE_TELEMETRY"] = "1"

THRESHOLD = 0.6

MODEL_WEIGHTS = {
    'lgb': 0.40,
    'xgb': 0.30,
    'rf': 0.10,
    'gb': 0.10,
    'logreg': 0.10
}

print("Loading models...")

models = {}
for name in ['lgb', 'xgb', 'rf', 'gb', 'logreg']:
    with open(f'C:/Users/yassi/Jupyter/PFE_Model/Models/version_3/model_{name}_v3.pkl', 'rb') as f:
        models[name] = pickle.load(f)

with open('C:/Users/yassi/Jupyter/PFE_Model/Models/version_3/scaler.pkl', 'rb') as f:
    scaler = pickle.load(f)

# tabpfn = load_fitted_tabpfn_model(
#     "C:/Users/yassi/Jupyter/PFE_Model/Models/version_3/tabpfn_model.tabpfn_fit",
#     device="cuda"
# )

# models['tabpfn'] = tabpfn

print("Models loaded")


def create_temporal_features(df):
    df = df.sort_values('date_releve')
    df['diff_prev'] = df['volume_consomme'].diff()
    df['rolling_mean'] = df['volume_consomme'].rolling(3).mean()
    df['rolling_std'] = df['volume_consomme'].rolling(3).std()
    return df


def aggregate_features(df):
    return pd.Series({
        'volume_consomme_mean': df['volume_consomme'].mean(),
        'volume_consomme_std': df['volume_consomme'].std(),
        'volume_consomme_max': df['volume_consomme'].max(),
        'diff_prev_mean': df['diff_prev'].mean(),
        'rolling_mean_mean': df['rolling_mean'].mean(),
        'rolling_std_mean': df['rolling_std'].mean(),
        'type_compteur_encoded_first': df['type_compteur_encoded'].iloc[0],
        'is_short_history': 1 if df['volume_consomme'].std() == 0 else 0
    })


def normalize_active_models(active_models):
    if isinstance(active_models, str):
        active_models = active_models.split(',')

    if not isinstance(active_models, (list, tuple, set)):
        raise ValueError("activeModels must be a list of model names")

    selected_models = []
    for model_name in active_models:
        if not isinstance(model_name, str):
            raise ValueError("activeModels must contain only model names")

        normalized_name = model_name.strip().lower()
        if normalized_name and normalized_name not in selected_models:
            selected_models.append(normalized_name)

    if not selected_models:
        raise ValueError("At least one model must be selected")

    invalid_models = [model_name for model_name in selected_models if model_name not in models]
    if invalid_models:
        raise ValueError(f"Unknown model(s): {', '.join(invalid_models)}")

    return selected_models


def set_threshold_value(value):
    global THRESHOLD

    try:
        new_threshold = float(value)
    except (TypeError, ValueError):
        raise ValueError("threshold must be a number between 0 and 1")

    if new_threshold < 0 or new_threshold > 1:
        raise ValueError("threshold must be between 0 and 1")

    THRESHOLD = new_threshold
    return THRESHOLD


def compute_predictions(X_df, active_models):
    X_df = X_df.replace([np.inf, -np.inf], 0).fillna(0)

    X_raw = X_df.copy()
    X_scaled = scaler.transform(X_df)

    probas = {}

    weighted_sum = 0
    total_weight = 0

    for model_name in active_models:

        if model_name not in models:
            continue

        if model_name == 'tabpfn':
            proba = models[model_name].predict_proba(X_raw)[:, 1]

        else:
            proba = models[model_name].predict_proba(X_scaled)[:, 1]

        probas[model_name] = proba

        weight = MODEL_WEIGHTS.get(model_name, 1.0)

        weighted_sum += weight * proba
        total_weight += weight

    if total_weight == 0:
        raise Exception("No active models selected")

    proba_final = weighted_sum / total_weight

    return proba_final, probas


def extract_features_from_contract(contract):
    records = []
    if len(contract) == 0:
        raise Exception("Empty contract history")
    for r in contract:
        records.append({
            'date_releve': pd.to_datetime(r['date']),
            'volume_consomme': float(r['volume']),
            'type_compteur_encoded': 0 if r['type'] == 'BT' else 1
        })

    df = pd.DataFrame(records)
    df_feat = create_temporal_features(df)
    return aggregate_features(df_feat)


@app.route('/predict', methods=['POST'])
def predict_single():
    try:
        data = request.get_json(silent=True) or {}

        features = extract_features_from_contract(data['contractHistory'] )
        active_models = normalize_active_models(data.get('activeModels', []))
        feature_cols = [    
            'volume_consomme_mean',
            'volume_consomme_std',
            'volume_consomme_max',
            'diff_prev_mean',
            'rolling_mean_mean',
            'rolling_std_mean',
            'type_compteur_encoded_first',
            'is_short_history'
        ]

        X_df = pd.DataFrame([features[feature_cols]])

        proba_final, probas = compute_predictions(X_df,active_models)

        return jsonify({
            'probability': float(proba_final[0]),
            'risky': bool(proba_final[0] >= THRESHOLD),
            'threshold': THRESHOLD,
            'modelsUsed': active_models,
            'modelProbabilities': {
                name: float(values[0])
                for name, values in probas.items()
            }
        })

    except ValueError as e:
        return jsonify({'error': str(e)}), 400
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/predict_batch', methods=['POST'])
def predict_batch():
    try:
        data = request.get_json(silent=True) or {}
        active_models = normalize_active_models(data.get('activeModels', []))
        features_list = []
        contract_ids = []

        if not data.get('contracts'):
            raise ValueError("contracts must contain at least one contract")

        for contract in data['contracts']:
            features = extract_features_from_contract(contract['contractHistory'])
            features_list.append(features)
            contract_ids.append(contract.get('contractId', 'unknown'))

        feature_cols = [
            'volume_consomme_mean',
            'volume_consomme_std',
            'volume_consomme_max',
            'diff_prev_mean',
            'rolling_mean_mean',
            'rolling_std_mean',
            'type_compteur_encoded_first',
            'is_short_history'
        ]

        X_df = pd.DataFrame(features_list)[feature_cols]

        proba_final, _ = compute_predictions(X_df, active_models)

        results = []
        risky_count = 0

        for i, cid in enumerate(contract_ids):
            risky = proba_final[i] >= THRESHOLD

            results.append({
                'contractId': cid,
                'probability': float(proba_final[i]),
                'risky': bool(risky),
                'threshold': THRESHOLD
            })

            if risky:
                risky_count += 1

        return jsonify({
            'results': results,
            'summary': {
                'total': len(results),
                'risky': risky_count,
                'risky_rate': risky_count / len(results)
            },
            'modelsUsed': active_models,
            'threshold': THRESHOLD
        })

    except ValueError as e:
        return jsonify({'error': str(e)}), 400
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        'status': 'ok',
        'models_loaded': len(models),
        'threshold': THRESHOLD,
        'available_models': list(models.keys()),
        'model_weights': MODEL_WEIGHTS
    })


@app.route('/models', methods=['GET'])
def get_models():
    return jsonify({
        'models': [
            {
                'name': model_name,
                'weight': MODEL_WEIGHTS.get(model_name, 1.0)
            }
            for model_name in models.keys()
        ]
    })


@app.route('/threshold', methods=['GET'])
def get_threshold():
    return jsonify({
        'threshold': THRESHOLD
    })


@app.route('/threshold', methods=['POST'])
def update_threshold():
    try:
        data = request.get_json(silent=True) or {}
        new_threshold = set_threshold_value(data.get('threshold'))
        return jsonify({
            'status': 'ok',
            'threshold': new_threshold
        })
    except ValueError as e:
        return jsonify({'error': str(e)}), 400


@app.route('/set_threshold/<float:new_thrs>',methods=['POST'])
def set_threshold(new_thrs):
    try:
        new_threshold = set_threshold_value(new_thrs)
    except ValueError as e:
        return jsonify({'error': str(e)}), 400

    return jsonify({
        'status': 'ok',
        'threshold' : new_threshold
    })


if __name__ == '__main__':
    CORS(app)
    app.run(host='0.0.0.0', port=5000, debug=False)
