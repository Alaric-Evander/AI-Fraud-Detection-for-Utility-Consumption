package srm_fm.ma.bt_ea_fraud_detection.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.AddContractDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractDataDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.services.ContractService;

@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    @GetMapping
    public Page<ContractDataDTO> getContracts(
            @RequestParam(required = false) String contractPrefix,
            @RequestParam(required = false) String meterType,
            @RequestParam(required = false) Integer region,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "25") Integer size
    ) {
        return contractService.getContracts(
                contractPrefix,
                meterType,
                region,
                fromDate,
                toDate,
                page,
                size
        );
    }

    @PostMapping
    public ContractDataDTO createContract(
            @RequestBody AddContractDTO dto
    ) {
        return contractService.createContract(dto);
    }

    @PutMapping("/rows/{id}")
    public ContractDataDTO updateContract(
            @PathVariable Long id,
            @RequestBody AddContractDTO dto
    ) {
        return contractService.updateContract(id, dto);
    }

    @DeleteMapping("/rows/{id}")
    public void deleteContract(
            @PathVariable Long id
    ) {
        contractService.deleteContract(id);
    }

    @GetMapping("/{contractNumber}")
    public List<ContractResponseDTO> getContractHistory(
            @PathVariable String contractNumber
    ) {

        return contractService.getContractHistory(
                contractNumber
        );
    }

    @GetMapping("/search")
    public List<String> searchContractNumbers(
            @RequestParam(defaultValue = "") String prefix,
            @RequestParam(defaultValue = "20") Integer limit
    ) {
        return contractService.searchContractNumbers(prefix, limit);
    }

}
