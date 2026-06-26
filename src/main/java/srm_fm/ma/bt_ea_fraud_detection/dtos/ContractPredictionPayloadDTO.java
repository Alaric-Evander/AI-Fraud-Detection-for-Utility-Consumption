package srm_fm.ma.bt_ea_fraud_detection.dtos;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContractPredictionPayloadDTO {

    private String contractId;

    private List<ContractHistoryDTO> contractHistory;
}
