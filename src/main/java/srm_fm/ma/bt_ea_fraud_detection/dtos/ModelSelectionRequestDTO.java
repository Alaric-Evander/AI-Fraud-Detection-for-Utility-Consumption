package srm_fm.ma.bt_ea_fraud_detection.dtos;

import java.util.List;

import lombok.Data;

@Data
public class ModelSelectionRequestDTO {

    private List<String> activeModels;
}
