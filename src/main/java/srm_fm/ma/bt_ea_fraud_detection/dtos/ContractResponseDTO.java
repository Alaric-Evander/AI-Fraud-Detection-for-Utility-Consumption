package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class ContractResponseDTO {

    private String contractNumber;

    private String meterType;

    private Double consumedVolume;

    private Double consumptionIndex;

    private LocalDate readingDate;

    private Integer region;
}
