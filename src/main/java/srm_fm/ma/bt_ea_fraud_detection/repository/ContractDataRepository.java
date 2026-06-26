package srm_fm.ma.bt_ea_fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import srm_fm.ma.bt_ea_fraud_detection.dtos.ContractResponseDTO;
import srm_fm.ma.bt_ea_fraud_detection.entities.ContractData;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ContractDataRepository extends JpaRepository<ContractData, Long>,
        JpaSpecificationExecutor<ContractData> {

    boolean existsByContractNumber(String contractNumber);

    List<ContractData> findByContractNumberOrderByReadingDateAsc(String contractNumber);

    @Query("""
            SELECT new srm_fm.ma.bt_ea_fraud_detection.dtos.ContractResponseDTO(
                c.contractNumber,
                c.meterType,
                c.consumedVolume,
                c.consumptionIndex,
                c.readingDate,
                c.region
            )
            FROM ContractData c
            WHERE c.contractNumber = :contractNumber
            ORDER BY c.readingDate ASC
            """)
    List<ContractResponseDTO> findHistoryByContractNumber(
            @Param("contractNumber") String contractNumber
    );

    @Query("""
            SELECT
                c.contractNumber AS contractNumber,
                c.readingDate AS readingDate,
                c.consumedVolume AS consumedVolume,
                c.meterType AS meterType
            FROM ContractData c
            WHERE c.contractNumber = :contractNumber
              AND c.readingDate IS NOT NULL
              AND c.consumedVolume IS NOT NULL
            ORDER BY c.readingDate ASC
            """)
    List<ContractHistoryProjection> findHistoryForPrediction(
            @Param("contractNumber") String contractNumber
    );

    @Query("""
            SELECT
                c.contractNumber AS contractNumber,
                c.readingDate AS readingDate,
                c.consumedVolume AS consumedVolume,
                c.meterType AS meterType
            FROM ContractData c
            WHERE c.contractNumber IN :contractNumbers
              AND c.readingDate IS NOT NULL
              AND c.consumedVolume IS NOT NULL
            ORDER BY c.contractNumber ASC, c.readingDate ASC
            """)
    List<ContractHistoryProjection> findHistoryForPredictionBatch(
            @Param("contractNumbers") Collection<String> contractNumbers
    );

    @Query("""
            SELECT DISTINCT c.contractNumber
            FROM ContractData c
            WHERE c.contractNumber LIKE CONCAT(:prefix, '%')
            ORDER BY c.contractNumber
            """)
    List<String> searchContractNumbers(
            @Param("prefix") String prefix,
            Pageable pageable
    );

    interface ContractHistoryProjection {
        String getContractNumber();

        LocalDate getReadingDate();

        Double getConsumedVolume();

        String getMeterType();
    }
}
