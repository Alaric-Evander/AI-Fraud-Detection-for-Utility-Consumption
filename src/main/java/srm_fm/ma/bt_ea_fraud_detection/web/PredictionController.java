package srm_fm.ma.bt_ea_fraud_detection.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.BatchPredictionRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.BatchPredictionResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.FraudPredictionDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.MLModelDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ModelSelectionRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.PredictionResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ThresholdUpdateDTO;
import srm_fm.ma.bt_ea_fraud_detection.services.PredictionService;

@RestController
@RequestMapping("/api/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;

    @GetMapping("/history")
    public Page<FraudPredictionDTO> getPredictionHistory(
            @RequestParam(required = false) String contractPrefix,
            @RequestParam(required = false) Boolean risky,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "25") Integer size
    ) {
        return predictionService.getPredictionHistory(
                contractPrefix,
                risky,
                fromDate,
                toDate,
                page,
                size
        );
    }

    @DeleteMapping("/history/{id}")
    public void deletePrediction(
            @PathVariable Long id
    ) {
        predictionService.deletePrediction(id);
    }

    @GetMapping("/models")
    public List<MLModelDTO> getModelOptions() {
        return predictionService.getModelOptions();
    }

    @PostMapping("/threshold")
    public Object updateThreshold(
            @RequestBody ThresholdUpdateDTO request
    ) {
        return predictionService.updateThreshold(
                request == null ? null : request.getThreshold()
        );
    }

    @PostMapping("/batch")
    public BatchPredictionResponseDTO predictBatch(
            @RequestBody BatchPredictionRequestDTO request
    ) {
        return predictionService.predictBatch(request);
    }

    @PostMapping("/{contractNumber}")
    public PredictionResponseDTO predictContract(
            @PathVariable String contractNumber,
            @RequestBody(required = false) ModelSelectionRequestDTO request
    ) {

        return predictionService.predictContract(
                contractNumber,
                request == null ? null : request.getActiveModels()
        );
    }

    @GetMapping("/flask-health")
    public Object checkFlaskHealth() {
        return predictionService.checkFlaskHealth();
    }
}
