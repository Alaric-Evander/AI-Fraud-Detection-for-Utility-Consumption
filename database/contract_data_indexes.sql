-- Run these outside a transaction, ideally during a quiet period.
-- CONCURRENTLY avoids blocking writes on the 23M-row contract_data table.

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_contracts_data_contract_number
    ON contracts_data (contract_number);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_contracts_data_contract_number_pattern
    ON contracts_data (contract_number text_pattern_ops);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_contracts_data_contract_number_reading_date
    ON contracts_data (contract_number, reading_date);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_contracts_data_meter_type
    ON contracts_data (meter_type);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_contracts_data_region
    ON contracts_data (region);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_fraud_predictions_contract_number
    ON fraud_predictions (contract_number);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_fraud_predictions_prediction_date
    ON fraud_predictions (prediction_date);
