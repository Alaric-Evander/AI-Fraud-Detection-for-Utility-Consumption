package srm_fm.ma.bt_ea_fraud_detection.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_predictions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class FraudPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pd")
    private Long id;

    private String contractNumber;

    @Column(name = "probability")
    private Double fraudProbability;

    @Column(name = "is_risky")
    private Boolean risky;

    @Column(name = "threshold")
    private Double threshold;

    private String modelUsed;

    @Column(name = "prediction_date")
    private LocalDateTime predictedAt;
}
