package srm_fm.ma.bt_ea_fraud_detection.services;

import java.time.OffsetDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ActionLogDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.ActionLog;
import srm_fm.ma.bt_ea_fraud_detection.entities.User;
import srm_fm.ma.bt_ea_fraud_detection.repository.ActionLogRepository;
import srm_fm.ma.bt_ea_fraud_detection.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ActionLogService {

    private final ActionLogRepository actionLogRepository;

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<ActionLogDTO> getLogs(String userEmail, String action, Integer page, Integer size) {
        PageRequest pageRequest = PageRequest.of(
                Math.max(0, page == null ? 0 : page),
                Math.max(1, Math.min(size == null ? 25 : size, 100)),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        return actionLogRepository.findAll(logFilters(userEmail, action), pageRequest)
                .map(this::toDTO);
    }

    @Transactional
    public void log(String action, String targetTable, Long targetId, String details) {
        currentUser().ifPresent(user -> logForUser(user, action, targetTable, targetId, details));
    }

    @Transactional
    public void logForUser(User user, String action, String targetTable, Long targetId, String details) {
        actionLogRepository.save(ActionLog.builder()
                .userId(user.getId())
                .userEmail(user.getEmail())
                .action(limit(action, 25))
                .targetTable(limit(targetTable, 100))
                .targetId(targetId)
                .details(details)
                .createdAt(OffsetDateTime.now())
                .build());
    }

    private java.util.Optional<User> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return java.util.Optional.empty();
        }

        return userRepository.findByUsername(authentication.getName());
    }

    private Specification<ActionLog> logFilters(String userEmail, String action) {
        Specification<ActionLog> spec = (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        String safeEmail = blankToNull(userEmail);
        String safeAction = blankToNull(action);

        if (safeEmail != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("userEmail")),
                            "%" + safeEmail.toLowerCase() + "%"));
        }

        if (safeAction != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("action"), safeAction.toUpperCase()));
        }

        return spec;
    }

    private ActionLogDTO toDTO(ActionLog log) {
        return ActionLogDTO.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .userEmail(log.getUserEmail())
                .action(log.getAction())
                .targetTable(log.getTargetTable())
                .targetId(log.getTargetId())
                .details(log.getDetails())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String limit(String value, int maxLength) {
        if (value == null) {
            return "";
        }

        String cleanValue = value.trim();
        return cleanValue.length() <= maxLength ? cleanValue : cleanValue.substring(0, maxLength);
    }
}
