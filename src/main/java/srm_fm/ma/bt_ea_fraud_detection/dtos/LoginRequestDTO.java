package srm_fm.ma.bt_ea_fraud_detection.dtos;


import lombok.Data;



@Data
public class LoginRequestDTO {

    private String username;

    private String password;
}