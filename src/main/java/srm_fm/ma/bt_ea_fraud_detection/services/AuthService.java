package srm_fm.ma.bt_ea_fraud_detection.services;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.LoginRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.LoginResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.User;
import srm_fm.ma.bt_ea_fraud_detection.repository.UserRepository;

@Service
@RequiredArgsConstructor

public class AuthService {

    private final UserRepository userRepository;

    private final AuthTokenService authTokenService;

    private final PasswordEncoder passwordEncoder;

    private final ActionLogService actionLogService;

    @Transactional
    public LoginResponseDTO login(LoginRequestDTO dto) {
        if (dto == null || dto.getUsername() == null || dto.getPassword() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username and password are required"
            );
        }

        User user = userRepository
                .findByUsername(dto.getUsername().trim())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid username or password"
                        )
                );

        if (!passwordMatches(user, dto.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        String token = authTokenService.issueToken(user);
        actionLogService.logForUser(user, "LOGIN", "users", user.getId(), "User logged in");

        return LoginResponseDTO.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole() == null ? "USER" : user.getRole().name())
                .build();
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO currentSession(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid session"));

        String token = authentication.getCredentials() == null ? null : authentication.getCredentials().toString();

        return LoginResponseDTO.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole() == null ? "USER" : user.getRole().name())
                .build();
    }

    private boolean passwordMatches(User user, String rawPassword) {
        String storedPassword = user.getPassword();

        if (storedPassword == null) {
            return false;
        }

        if (passwordEncoder.matches(rawPassword, storedPassword)) {
            return true;
        }

        if (storedPassword.equals(rawPassword)) {
            user.setPassword(passwordEncoder.encode(rawPassword));
            userRepository.save(user);
            return true;
        }

        return false;
    }
}
