package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.Data;

import java.util.List;

@Data
public class BatchPredictionRequestDTO {

    private List<String> contractNumbers;

    private List<String> activeModels;
}
