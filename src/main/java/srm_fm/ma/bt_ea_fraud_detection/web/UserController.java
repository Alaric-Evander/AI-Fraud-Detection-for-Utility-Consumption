package srm_fm.ma.bt_ea_fraud_detection.web;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.RegisterRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.UserDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.UserRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.services.UserService;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor

public class UserController {

    private final UserService userService;

    @PostMapping

    public UserDTO createUser(
            @RequestBody RegisterRequestDTO dto
    ) {

        return userService.createUser(dto);
    }

    @GetMapping

    public List<UserDTO> getAllUsers() {
        return userService.getAllUsers();
    }

    @PutMapping("/{id}")
    public UserDTO updateUser(
            @PathVariable Long id,
            @RequestBody UserRequestDTO dto
    ) {
        return userService.updateUser(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(
            @PathVariable Long id
    ) {
        userService.deleteUser(id);
    }
}
