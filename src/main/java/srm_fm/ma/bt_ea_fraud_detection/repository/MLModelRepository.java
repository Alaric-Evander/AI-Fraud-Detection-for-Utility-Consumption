package srm_fm.ma.bt_ea_fraud_detection.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

import srm_fm.ma.bt_ea_fraud_detection.entities.MLModel;

public interface MLModelRepository extends JpaRepository<MLModel, Long> {
    Optional<MLModel> findByModelName(String modelName);

    List<MLModel> findByActiveTrue();
}
