package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class PredictionResponseDTO {

    private String contractNumber;

    private Double probability;

    private Boolean risky;

    private Double threshold;
}
