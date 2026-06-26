package srm_fm.ma.bt_ea_fraud_detection.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.LoginResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.LoginRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.services.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor

public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponseDTO login(
            @RequestBody LoginRequestDTO dto
    ) {

        return authService.login(dto);
    }

    @GetMapping("/me")
    public LoginResponseDTO me(Authentication authentication) {
        return authService.currentSession(authentication);
    }
}
