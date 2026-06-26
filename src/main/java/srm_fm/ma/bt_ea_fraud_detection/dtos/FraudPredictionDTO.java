package srm_fm.ma.bt_ea_fraud_detection.dtos;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FraudPredictionDTO {

    private Long id;

    private String contractNumber;

    private Double fraudProbability;

    private Boolean risky;

    private Double threshold;

    private String modelUsed;

    private LocalDateTime predictedAt;
}
