package srm_fm.ma.bt_ea_fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import srm_fm.ma.bt_ea_fraud_detection.entities.ActionLog;

public interface ActionLogRepository extends JpaRepository<ActionLog, Long>,
        JpaSpecificationExecutor<ActionLog> {
}
