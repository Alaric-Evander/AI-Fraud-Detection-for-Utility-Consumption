package srm_fm.ma.bt_ea_fraud_detection.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.AddContractDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractDataDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.ContractData;
import srm_fm.ma.bt_ea_fraud_detection.repository.ContractDataRepository;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractDataRepository contractDataRepository;

    private final ActionLogService actionLogService;

    @Transactional(readOnly = true)
    public Page<ContractDataDTO> getContracts(
            String contractPrefix,
            String meterType,
            Integer region,
            LocalDate fromDate,
            LocalDate toDate,
            Integer page,
            Integer size
    ) {
        Pageable pageable = PageRequest.of(
                safePage(page),
                safeSize(size),
                Sort.by(
                        Sort.Order.desc("readingDate").nullsLast(),
                        Sort.Order.desc("consumptionId")
                )
        );

        return contractDataRepository.findAll(
                contractFilters(contractPrefix, meterType, region, fromDate, toDate),
                pageable
        ).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public List<ContractResponseDTO> getContractHistory(
            String contractNumber
    ) {
        String safeContractNumber = requireContractNumber(contractNumber);

        List<ContractResponseDTO> history =
                contractDataRepository.findHistoryByContractNumber(safeContractNumber);

        if (history.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Contract not found: " + safeContractNumber
            );
        }

        return history;
    }

    @Transactional(readOnly = true)
    public List<String> searchContractNumbers(String prefix, Integer limit) {
        String safePrefix = prefix == null ? "" : prefix.trim();
        int safeLimit = Math.max(1, Math.min(limit == null ? 20 : limit, 100));

        return contractDataRepository.searchContractNumbers(
                safePrefix,
                PageRequest.of(0, safeLimit)
        );
    }

    @Transactional(readOnly = true)
    public long countContracts() {

        return contractDataRepository.count();
    }

    @Transactional
    public ContractDataDTO createContract(AddContractDTO dto) {
        ContractData contract = new ContractData();
        applyContract(dto, contract);
        ContractData savedContract = contractDataRepository.save(contract);
        actionLogService.log("CREATE", "contracts_data", savedContract.getConsumptionId(),
                "Created contract row for " + savedContract.getContractNumber());
        return toDTO(savedContract);
    }

    @Transactional
    public ContractDataDTO updateContract(Long id, AddContractDTO dto) {
        ContractData contract = contractDataRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Contract row not found: " + id
                ));

        applyContract(dto, contract);
        ContractData savedContract = contractDataRepository.save(contract);
        actionLogService.log("UPDATE", "contracts_data", savedContract.getConsumptionId(),
                "Updated contract row for " + savedContract.getContractNumber());
        return toDTO(savedContract);
    }

    @Transactional
    public void deleteContract(Long id) {
        if (!contractDataRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Contract row not found: " + id
            );
        }

        contractDataRepository.deleteById(id);
        actionLogService.log("DELETE", "contracts_data", id, "Deleted contract row " + id);
    }

    private String requireContractNumber(String contractNumber) {
        if (contractNumber == null || contractNumber.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Contract number is required"
            );
        }

        return contractNumber.trim();
    }

    private void applyContract(AddContractDTO dto, ContractData contract) {
        if (dto == null || dto.getContractNumber() == null || dto.getContractNumber().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Contract number is required"
            );
        }

        validateReadingDate(dto);

        contract.setContractNumber(dto.getContractNumber().trim());
        contract.setSubscriptionCategory(blankToNull(dto.getSubscriptionCategory()));
        contract.setBillingCategory(blankToNull(dto.getBillingCategory()));
        contract.setUrbanType(blankToNull(dto.getUrbanType()));
        contract.setCreationDate(dto.getCreationDate());
        contract.setMeterState(blankToNull(dto.getMeterState()));
        contract.setMeterType(blankToNull(dto.getMeterType()));
        contract.setReadingYear(dto.getReadingYear());
        contract.setReadingMonth(dto.getReadingMonth());
        contract.setReadingDate(dto.getReadingDate());
        contract.setConsumptionIndex(dto.getConsumptionIndex());
        contract.setConsumedVolume(dto.getConsumedVolume());
        contract.setRegion(dto.getRegion());
    }

    private ContractDataDTO toDTO(ContractData contract) {
        return ContractDataDTO.builder()
                .consumptionId(contract.getConsumptionId())
                .contractNumber(contract.getContractNumber())
                .subscriptionCategory(contract.getSubscriptionCategory())
                .billingCategory(contract.getBillingCategory())
                .urbanType(contract.getUrbanType())
                .creationDate(contract.getCreationDate())
                .meterState(contract.getMeterState())
                .meterType(contract.getMeterType())
                .readingYear(contract.getReadingYear())
                .readingMonth(contract.getReadingMonth())
                .readingDate(contract.getReadingDate())
                .consumptionIndex(contract.getConsumptionIndex())
                .consumedVolume(contract.getConsumedVolume())
                .region(contract.getRegion())
                .build();
    }

    private int safePage(Integer page) {
        return Math.max(0, page == null ? 0 : page);
    }

    private int safeSize(Integer size) {
        return Math.max(1, Math.min(size == null ? 25 : size, 100));
    }

    private void validateReadingDate(AddContractDTO dto) {
        Integer month = dto.getReadingMonth();

        if (month != null && (month < 1 || month > 12)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reading month must be between 1 and 12"
            );
        }

        LocalDate readingDate = dto.getReadingDate();
        if (readingDate == null) {
            return;
        }

        int maxDay = maxDayForMonth(readingDate.getMonthValue());
        if (readingDate.getDayOfMonth() > maxDay) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid reading date for the selected month"
            );
        }

        if (month != null && month != readingDate.getMonthValue()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reading month must match the reading date"
            );
        }

        if (dto.getReadingYear() != null && !dto.getReadingYear().equals(readingDate.getYear())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reading year must match the reading date"
            );
        }
    }

    private int maxDayForMonth(int month) {
        return switch (month) {
            case 2 -> 28;
            case 4, 6, 9, 11 -> 30;
            default -> 31;
        };
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private Specification<ContractData> contractFilters(
            String contractPrefix,
            String meterType,
            Integer region,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        Specification<ContractData> spec = (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        String safeContractPrefix = blankToNull(contractPrefix);
        String safeMeterType = blankToNull(meterType);

        if (safeContractPrefix != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.like(root.get("contractNumber"), safeContractPrefix + "%"));
        }

        if (safeMeterType != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("meterType"), safeMeterType));
        }

        if (region != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("region"), region));
        }

        if (fromDate != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.get("readingDate"), fromDate));
        }

        if (toDate != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThanOrEqualTo(root.get("readingDate"), toDate));
        }

        return spec;
    }
}
