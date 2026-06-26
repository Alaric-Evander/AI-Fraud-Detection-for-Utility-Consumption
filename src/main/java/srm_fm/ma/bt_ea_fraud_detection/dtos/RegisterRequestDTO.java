package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.Data;

@Data
public class RegisterRequestDTO {
    private String username;

    private String email;

    private String password;

    private String role;
}
