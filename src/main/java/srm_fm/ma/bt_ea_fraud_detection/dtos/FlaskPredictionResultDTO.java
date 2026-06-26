package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlaskPredictionResultDTO {

    private String contractId;

    private Double probability;

    private Boolean risky;

    private Double threshold;
}
