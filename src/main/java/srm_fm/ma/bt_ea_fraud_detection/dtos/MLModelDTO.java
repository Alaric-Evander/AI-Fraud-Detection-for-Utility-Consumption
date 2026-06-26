package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MLModelDTO {

    private Long id;

    private String modelName;

    private Boolean active;

    private Double modelWeight;

    private String description;
}
