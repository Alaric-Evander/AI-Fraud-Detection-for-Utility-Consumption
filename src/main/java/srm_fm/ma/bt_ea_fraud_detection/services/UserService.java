package srm_fm.ma.bt_ea_fraud_detection.services;

import java.time.LocalDateTime;


import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import srm_fm.ma.bt_ea_fraud_detection.dtos.UserDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.UserRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.RegisterRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.Role;
import srm_fm.ma.bt_ea_fraud_detection.entities.User;
import srm_fm.ma.bt_ea_fraud_detection.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import java.util.List;

@Service
@RequiredArgsConstructor

public class UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final ActionLogService actionLogService;

    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public UserDTO createUser(RegisterRequestDTO dto) {
        if (dto == null || dto.getUsername() == null || dto.getEmail() == null || dto.getPassword() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username, email and password are required"
            );
        }

        if (userRepository.existsByUsername(dto.getUsername().trim())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        if (userRepository.existsByEmail(dto.getEmail().trim())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        User user = new User();

        user.setUsername(dto.getUsername().trim());

        user.setEmail(dto.getEmail().trim());

        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        user.setRole(parseRole(dto.getRole()));

        user.setCreatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);
        actionLogService.log("CREATE", "users", savedUser.getId(), "Created user " + savedUser.getUsername());
        return toDTO(savedUser);
    }

    @Transactional
    public UserDTO updateUser(Long id, UserRequestDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + id
                ));

        if (dto == null || dto.getUsername() == null || dto.getUsername().isBlank()
                || dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username and email are required"
            );
        }

        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim();

        userRepository.findByUsername(username)
                .filter(existingUser -> !existingUser.getId().equals(id))
                .ifPresent(existingUser -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
                });

        userRepository.findByEmail(email)
                .filter(existingUser -> !existingUser.getId().equals(id))
                .ifPresent(existingUser -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
                });

        user.setUsername(username);
        user.setEmail(email);
        user.setRole(parseRole(dto.getRole()));

        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        User savedUser = userRepository.save(user);
        actionLogService.log("UPDATE", "users", savedUser.getId(), "Updated user " + savedUser.getUsername());
        return toDTO(savedUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + id
                ));

        userRepository.delete(user);
        actionLogService.log("DELETE", "users", id, "Deleted user " + user.getUsername());
    }

    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {

        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private Role parseRole(String role) {
        try {
            return Role.valueOf((role == null ? "USER" : role).toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role"
            );
        }
    }

    private UserDTO toDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole() == null ? "USER" : user.getRole().name())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
