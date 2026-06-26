package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class BatchPredictionResponseDTO {

    private Integer totalContracts;

    private Integer riskyContracts;

    private List<PredictionResponseDTO> predictions;
}
