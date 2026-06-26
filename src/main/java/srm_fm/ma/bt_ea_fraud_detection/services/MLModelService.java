package srm_fm.ma.bt_ea_fraud_detection.services;

import java.util.List;


import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.entities.MLModel;
import srm_fm.ma.bt_ea_fraud_detection.repository.MLModelRepository;

@Service
@RequiredArgsConstructor
public class MLModelService {
    private final MLModelRepository mlModelRepository;

    public List<MLModel> getActiveModels() {
        return mlModelRepository.findByActiveTrue();
    }

    public List<MLModel> getAllModels() {
        return mlModelRepository.findAll();
    }

    public MLModel toggleModel(Long id) {

        MLModel model = mlModelRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Model not found"));

        model.setActive(!model.getActive());

        return mlModelRepository.save(model);
    }
}
