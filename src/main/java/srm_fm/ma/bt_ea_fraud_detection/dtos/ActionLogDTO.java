package srm_fm.ma.bt_ea_fraud_detection.dtos;

import java.time.OffsetDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActionLogDTO {

    private Long id;

    private Long userId;

    private String userEmail;

    private String action;

    private String targetTable;

    private Long targetId;

    private String details;

    private OffsetDateTime createdAt;
}
