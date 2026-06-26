package srm_fm.ma.bt_ea_fraud_detection.dtos;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlaskBatchPredictionResponseDTO {

    private List<FlaskPredictionResultDTO> results;

    private Object summary;
}
