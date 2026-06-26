ALTER TABLE fraud_predictions
    ADD COLUMN IF NOT EXISTS threshold DOUBLE PRECISION;

UPDATE fraud_predictions
SET threshold = 0.6
WHERE threshold IS NULL;
