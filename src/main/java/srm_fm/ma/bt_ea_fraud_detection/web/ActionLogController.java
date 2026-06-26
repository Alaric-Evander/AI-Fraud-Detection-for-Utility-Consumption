package srm_fm.ma.bt_ea_fraud_detection.web;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ActionLogDTO;
import srm_fm.ma.bt_ea_fraud_detection.services.ActionLogService;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class ActionLogController {

    private final ActionLogService actionLogService;

    @GetMapping
    public Page<ActionLogDTO> getLogs(
            @RequestParam(required = false) String userEmail,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "25") Integer size
    ) {
        return actionLogService.getLogs(userEmail, action, page, size);
    }
}
