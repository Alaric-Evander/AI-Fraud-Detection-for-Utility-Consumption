package srm_fm.ma.bt_ea_fraud_detection.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;

import srm_fm.ma.bt_ea_fraud_detection.entities.FraudPrediction;

public interface FraudPredictionRepository extends JpaRepository<FraudPrediction, Long>,
        JpaSpecificationExecutor<FraudPrediction> {

    List<FraudPrediction> findByContractNumber(String contractNumber);

    List<FraudPrediction> findByRisky(Boolean risky);
}
