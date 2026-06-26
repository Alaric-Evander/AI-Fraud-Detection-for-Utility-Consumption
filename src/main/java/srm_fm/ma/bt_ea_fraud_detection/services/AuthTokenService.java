package srm_fm.ma.bt_ea_fraud_detection.services;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import srm_fm.ma.bt_ea_fraud_detection.entities.Role;
import srm_fm.ma.bt_ea_fraud_detection.entities.User;

@Service
public class AuthTokenService {

    private final ConcurrentMap<String, AuthTokenUser> tokens = new ConcurrentHashMap<>();

    public String issueToken(User user) {
        String token = UUID.randomUUID().toString();
        Role role = user.getRole() == null ? Role.USER : user.getRole();
        tokens.put(token, new AuthTokenUser(user.getUsername(), role));
        return token;
    }

    public Optional<Authentication> authenticate(String token) {
        AuthTokenUser user = tokens.get(token);
        if (user == null) {
            return Optional.empty();
        }

        return Optional.of(new UsernamePasswordAuthenticationToken(
                user.username(),
                token,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()))
        ));
    }

    private record AuthTokenUser(String username, Role role) {
    }
}
