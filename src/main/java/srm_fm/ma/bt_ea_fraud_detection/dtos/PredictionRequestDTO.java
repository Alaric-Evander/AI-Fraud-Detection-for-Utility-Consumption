package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.Data;

import java.util.List;

@Data
public class PredictionRequestDTO {

    private List<ContractHistoryDTO> contractHistory;

    private List<String> activeModels;
}