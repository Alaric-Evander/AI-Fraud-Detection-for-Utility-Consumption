package srm_fm.ma.bt_ea_fraud_detection.services;

import lombok.RequiredArgsConstructor;
import srm_fm.ma.bt_ea_fraud_detection.dtos.BatchPredictionRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.BatchPredictionResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractHistoryDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractPredictionPayloadDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.FlaskBatchPredictionRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.FlaskBatchPredictionResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.FlaskPredictionResultDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.FraudPredictionDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.MLModelDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.PredictionRequestDTO;
import srm_fm.ma.bt_ea_fraud_detection.dtos.PredictionResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.FraudPrediction;
import srm_fm.ma.bt_ea_fraud_detection.entities.MLModel;
import srm_fm.ma.bt_ea_fraud_detection.repository.ContractDataRepository;
import srm_fm.ma.bt_ea_fraud_detection.repository.ContractDataRepository.ContractHistoryProjection;
import srm_fm.ma.bt_ea_fraud_detection.repository.FraudPredictionRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final ContractDataRepository contractDataRepository;

    private final FraudPredictionRepository fraudPredictionRepository;

    private final MLModelService mlModelService;

    private final RestTemplate restTemplate;

    private final ActionLogService actionLogService;

    @Value("${app.flask.base-url:http://localhost:5000}")
    private String flaskBaseUrl;

    @Value("${app.prediction.default-active-models:lgb,xgb,rf,gb,logreg}")
    private String defaultActiveModels;

    @Value("${app.prediction.batch-size-limit:100}")
    private int batchSizeLimit;

    @Transactional(readOnly = true)
    public Page<FraudPredictionDTO> getPredictionHistory(
            String contractPrefix,
            Boolean risky,
            LocalDate fromDate,
            LocalDate toDate,
            Integer page,
            Integer size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page == null ? 0 : page),
                Math.max(1, Math.min(size == null ? 25 : size, 100)),
                Sort.by(Sort.Direction.DESC, "predictedAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        LocalDateTime fromDateTime = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate == null ? null : toDate.plusDays(1).atStartOfDay();

        return fraudPredictionRepository.findAll(
                predictionFilters(contractPrefix, risky, fromDateTime, toDateTime),
                pageable
        ).map(this::toPredictionDTO);
    }

    @Transactional
    public void deletePrediction(Long id) {
        if (!fraudPredictionRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Prediction not found: " + id
            );
        }

        fraudPredictionRepository.deleteById(id);
        actionLogService.log("DELETE", "fraud_predictions", id, "Deleted prediction " + id);
    }

    @Transactional
    public PredictionResponseDTO predictContract(
            String contractNumber,
            List<String> requestedActiveModels
    ) {
        String safeContractNumber = requireContractNumber(contractNumber);

        List<ContractHistoryProjection> contracts =
                contractDataRepository.findHistoryForPrediction(safeContractNumber);

        if (contracts.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Contract not found: " + safeContractNumber
            );
        }

        List<ContractHistoryDTO> history =
                contracts.stream()
                        .map(this::toHistoryDTO)
                        .toList();

        List<String> activeModels = resolveActiveModels(requestedActiveModels);

        PredictionRequestDTO request =
                new PredictionRequestDTO();

        request.setContractHistory(history);

        request.setActiveModels(activeModels);

        PredictionResponseDTO response =
                postToFlask("/predict", request, PredictionResponseDTO.class);

        validatePredictionResponse(response, safeContractNumber);
        response.setContractNumber(safeContractNumber);
        FraudPrediction prediction =
                FraudPrediction.builder()
                        .contractNumber(safeContractNumber)
                        .fraudProbability(
                                response.getProbability()
                        )
                        .risky(response.getRisky())
                        .threshold(response.getThreshold())
                        .modelUsed(
                                String.join(
                                        ",",
                                        activeModels
                                )
                        )
                        .predictedAt(
                                LocalDateTime.now()
                        )
                        .build();

        FraudPrediction savedPrediction = fraudPredictionRepository.save(prediction);
        actionLogService.log("PREDICT", "fraud_predictions", savedPrediction.getId(),
                "Predicted contract " + safeContractNumber);

        return response;
    }

    @Transactional
    public BatchPredictionResponseDTO predictBatch(BatchPredictionRequestDTO request) {
        if (request == null || request.getContractNumbers() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "contractNumbers is required"
            );
        }

        List<String> contractNumbers = request.getContractNumbers()
                .stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(contractNumber -> !contractNumber.isBlank())
                .distinct()
                .toList();

        if (contractNumbers.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one contract number is required"
            );
        }

        if (contractNumbers.size() > batchSizeLimit) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Batch size is limited to " + batchSizeLimit + " contracts"
            );
        }

        List<ContractHistoryProjection> rows =
                contractDataRepository.findHistoryForPredictionBatch(contractNumbers);

        Map<String, List<ContractHistoryDTO>> historiesByContract =
                new LinkedHashMap<>();
        rows.forEach(row -> historiesByContract
                .computeIfAbsent(row.getContractNumber(), key -> new ArrayList<>())
                .add(toHistoryDTO(row)));

        List<String> missingContracts = contractNumbers.stream()
                .filter(contractNumber -> !historiesByContract.containsKey(contractNumber))
                .toList();

        if (!missingContracts.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Contracts not found: " + String.join(", ", missingContracts)
            );
        }

        List<String> activeModels = resolveActiveModels(request.getActiveModels());
        FlaskBatchPredictionRequestDTO flaskRequest =
                FlaskBatchPredictionRequestDTO.builder()
                        .activeModels(activeModels)
                        .contracts(historiesByContract.entrySet()
                                .stream()
                                .map(entry -> ContractPredictionPayloadDTO.builder()
                                        .contractId(entry.getKey())
                                        .contractHistory(entry.getValue())
                                        .build())
                                .toList())
                        .build();

        FlaskBatchPredictionResponseDTO flaskResponse =
                postToFlask("/predict_batch", flaskRequest, FlaskBatchPredictionResponseDTO.class);

        if (flaskResponse == null || flaskResponse.getResults() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask returned an empty batch prediction response"
            );
        }

        List<PredictionResponseDTO> predictions = flaskResponse.getResults()
                .stream()
                .map(result -> toPredictionResponse(result, activeModels))
                .toList();

        predictions.forEach(prediction -> {
            FraudPrediction savedPrediction = fraudPredictionRepository.save(
                    FraudPrediction.builder()
                        .contractNumber(prediction.getContractNumber())
                        .fraudProbability(prediction.getProbability())
                        .risky(prediction.getRisky())
                        .threshold(prediction.getThreshold())
                        .modelUsed(String.join(",", activeModels))
                        .predictedAt(LocalDateTime.now())
                        .build()
            );
            actionLogService.log("PREDICT", "fraud_predictions", savedPrediction.getId(),
                    "Batch predicted contract " + prediction.getContractNumber());
        });

        int riskyCount = (int) predictions.stream()
                .filter(prediction -> Boolean.TRUE.equals(prediction.getRisky()))
                .count();

        return BatchPredictionResponseDTO.builder()
                .totalContracts(predictions.size())
                .riskyContracts(riskyCount)
                .predictions(predictions)
                .build();
    }

    @Transactional(readOnly = true)
    public Object checkFlaskHealth() {
        String url = flaskUrl("/health");
        try {
            return restTemplate.getForObject(url, Object.class);
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Flask prediction service is unavailable at " + url,
                    ex
            );
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask prediction service health check failed",
                    ex
            );
        }
    }

    @Transactional(readOnly = true)
    public List<MLModelDTO> getModelOptions() {
        List<MLModelDTO> flaskModels = getModelOptionsFromFlask();

        if (!flaskModels.isEmpty()) {
            return flaskModels;
        }

        List<MLModel> savedModels = mlModelService.getAllModels();

        if (!savedModels.isEmpty()) {
            return savedModels.stream()
                    .map(this::toModelDTO)
                    .toList();
        }

        return configuredDefaultActiveModels()
                .stream()
                .map(modelName -> MLModelDTO.builder()
                        .modelName(modelName)
                        .active(true)
                        .build())
                .toList();
    }

    @Transactional
    public Object updateThreshold(Double threshold) {
        if (threshold == null || threshold < 0 || threshold > 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Threshold must be between 0 and 1"
            );
        }

        return postToFlask("/threshold", Map.of("threshold", threshold), Object.class);
    }

    private List<String> resolveActiveModels(List<String> requestedActiveModels) {
        if (requestedActiveModels != null) {
            List<String> cleanedModels = normalizeModelNames(requestedActiveModels);

            if (cleanedModels.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "At least one model must be selected"
                );
            }

            validateRequestedModels(cleanedModels);

            return cleanedModels;
        }

        return resolveConfiguredActiveModels();
    }

    private List<String> resolveConfiguredActiveModels() {
        List<MLModel> configuredModels = mlModelService.getAllModels();
        List<String> activeModels = configuredModels
                .stream()
                .filter(model -> Boolean.TRUE.equals(model.getActive()))
                .map(MLModel::getModelName)
                .filter(Objects::nonNull)
                .map(this::normalizeModelName)
                .filter(model -> !model.isBlank())
                .toList();

        if (!activeModels.isEmpty()) {
            return activeModels;
        }

        if (!configuredModels.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one ML model must be active"
            );
        }

        List<String> fallbackModels = configuredDefaultActiveModels();

        if (fallbackModels.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No active ML models are configured"
            );
        }

        return fallbackModels;
    }

    private List<String> configuredDefaultActiveModels() {
        return List.of(defaultActiveModels.split(","))
                .stream()
                .map(this::normalizeModelName)
                .filter(model -> !model.isBlank())
                .toList();
    }

    private List<String> normalizeModelNames(List<String> modelNames) {
        return modelNames.stream()
                .filter(Objects::nonNull)
                .map(this::normalizeModelName)
                .filter(model -> !model.isBlank())
                .distinct()
                .toList();
    }

    private String normalizeModelName(String modelName) {
        return modelName.trim().toLowerCase(Locale.ROOT);
    }

    private void validateRequestedModels(List<String> requestedModels) {
        Set<String> availableModels = availableModelNames();
        List<String> unknownModels = requestedModels.stream()
                .filter(model -> !availableModels.contains(model))
                .toList();

        if (!unknownModels.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unknown model(s): " + String.join(", ", unknownModels)
            );
        }
    }

    private Set<String> availableModelNames() {
        Set<String> availableModels = new HashSet<>(configuredDefaultActiveModels());

        getModelOptionsFromFlask()
                .stream()
                .map(MLModelDTO::getModelName)
                .filter(Objects::nonNull)
                .map(this::normalizeModelName)
                .filter(model -> !model.isBlank())
                .forEach(availableModels::add);

        mlModelService.getAllModels()
                .stream()
                .map(MLModel::getModelName)
                .filter(Objects::nonNull)
                .map(this::normalizeModelName)
                .filter(model -> !model.isBlank())
                .forEach(availableModels::add);

        return availableModels;
    }

    private ContractHistoryDTO toHistoryDTO(ContractHistoryProjection row) {
        return ContractHistoryDTO.builder()
                .date(row.getReadingDate().toString())
                .volume(row.getConsumedVolume())
                .type(row.getMeterType())
                .build();
    }

    private PredictionResponseDTO toPredictionResponse(
            FlaskPredictionResultDTO result,
            List<String> activeModels
    ) {
        if (result.getContractId() == null || result.getProbability() == null || result.getRisky() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask returned an invalid batch prediction item"
            );
        }

        return PredictionResponseDTO.builder()
                .contractNumber(result.getContractId())
                .probability(result.getProbability())
                .risky(result.getRisky())
                .threshold(result.getThreshold())
                .build();
    }

    private void validatePredictionResponse(
            PredictionResponseDTO response,
            String contractNumber
    ) {
        if (response == null || response.getProbability() == null || response.getRisky() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask returned an invalid prediction response for " + contractNumber
            );
        }
    }

    private <T> T postToFlask(String path, Object request, Class<T> responseType) {
        String url = flaskUrl(path);
        try {
            return restTemplate.postForObject(url, request, responseType);
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask prediction service failed: " + ex.getResponseBodyAsString(),
                    ex
            );
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Flask prediction service is unavailable at " + url,
                    ex
            );
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Flask prediction service call failed",
                    ex
            );
        }
    }

    private String flaskUrl(String path) {
        return UriComponentsBuilder
                .fromUriString(flaskBaseUrl)
                .path(path)
                .toUriString();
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

    private FraudPredictionDTO toPredictionDTO(FraudPrediction prediction) {
        return FraudPredictionDTO.builder()
                .id(prediction.getId())
                .contractNumber(prediction.getContractNumber())
                .fraudProbability(prediction.getFraudProbability())
                .risky(prediction.getRisky())
                .threshold(prediction.getThreshold())
                .modelUsed(prediction.getModelUsed())
                .predictedAt(prediction.getPredictedAt())
                .build();
    }

    private MLModelDTO toModelDTO(MLModel model) {
        return MLModelDTO.builder()
                .id(model.getId())
                .modelName(normalizeModelName(model.getModelName()))
                .active(Boolean.TRUE.equals(model.getActive()))
                .modelWeight(model.getModelWeight())
                .description(model.getDescription())
                .build();
    }

    private List<MLModelDTO> getModelOptionsFromFlask() {
        try {
            Object response = restTemplate.getForObject(flaskUrl("/models"), Object.class);

            if (!(response instanceof Map<?, ?> responseMap)) {
                return List.of();
            }

            Object modelsValue = responseMap.get("models");
            if (!(modelsValue instanceof List<?> modelRows)) {
                return List.of();
            }

            return modelRows.stream()
                    .map(this::toFlaskModelDTO)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (RestClientException ex) {
            return List.of();
        }
    }

    private MLModelDTO toFlaskModelDTO(Object rawModel) {
        if (!(rawModel instanceof Map<?, ?> modelMap)) {
            return null;
        }

        Object nameValue = modelMap.get("modelName");
        if (nameValue == null) {
            nameValue = modelMap.get("name");
        }

        if (!(nameValue instanceof String modelName) || modelName.isBlank()) {
            return null;
        }

        Object descriptionValue = modelMap.get("description");

        return MLModelDTO.builder()
                .modelName(normalizeModelName(modelName))
                .active(asBoolean(modelMap.get("active"), true))
                .modelWeight(asDouble(modelMap.get("modelWeight"), asDouble(modelMap.get("weight"), null)))
                .description(descriptionValue instanceof String description ? description : null)
                .build();
    }

    private Boolean asBoolean(Object value, Boolean defaultValue) {
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }

        return defaultValue;
    }

    private Double asDouble(Object value, Double defaultValue) {
        if (value instanceof Number numberValue) {
            return numberValue.doubleValue();
        }

        if (value instanceof String stringValue && !stringValue.isBlank()) {
            try {
                return Double.parseDouble(stringValue);
            } catch (NumberFormatException ex) {
                return defaultValue;
            }
        }

        return defaultValue;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private Specification<FraudPrediction> predictionFilters(
            String contractPrefix,
            Boolean risky,
            LocalDateTime fromDate,
            LocalDateTime toDate
    ) {
        Specification<FraudPrediction> spec = (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        String safeContractPrefix = blankToNull(contractPrefix);

        if (safeContractPrefix != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.like(root.get("contractNumber"), safeContractPrefix + "%"));
        }

        if (risky != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("risky"), risky));
        }

        if (fromDate != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.get("predictedAt"), fromDate));
        }

        if (toDate != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThan(root.get("predictedAt"), toDate));
        }

        return spec;
    }
}
