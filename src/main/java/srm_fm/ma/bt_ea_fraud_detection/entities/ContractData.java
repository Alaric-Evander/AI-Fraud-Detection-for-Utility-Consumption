package srm_fm.ma.bt_ea_fraud_detection.entities;

import java.time.LocalDate;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;


@Entity
@Table(
        name = "contracts_data",
        indexes = {
                @Index(name = "idx_contract_number", columnList = "contract_number"),
                @Index(name = "idx_consumption_contract", columnList = "consumption_id"),
                @Index(name = "idx_reading_date", columnList = "reading_date"),
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ContractData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "consumption_id")
    private Long consumptionId;

    @Column(name = "contract_number")
    private String contractNumber;

    @Column(name = "subscription_category")
    private String subscriptionCategory;

    @Column(name = "billing_category")
    private String billingCategory;

    @Column(name = "urban_type")
    private String urbanType;

    @Column(name = "creation_date")
    private LocalDate creationDate;

    @Column(name = "meter_state")
    private String meterState;

    @Column(name = "meter_type")
    private String meterType;

    @Column(name = "reading_year")
    private Integer readingYear;

    @Column(name = "reading_month")
    private Integer readingMonth;

    @Column(name = "reading_date")
    private LocalDate readingDate;

    @Column(name = "consumption_index")
    private Double consumptionIndex;

    @Column(name = "consumed_volume")
    private Double consumedVolume;

    @Column(name = "region")
    private Integer region;
}
