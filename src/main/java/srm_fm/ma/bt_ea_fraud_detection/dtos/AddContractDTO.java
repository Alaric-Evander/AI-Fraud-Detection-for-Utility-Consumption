package srm_fm.ma.bt_ea_fraud_detection.dtos;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AddContractDTO {

    private String contractNumber;

    private String subscriptionCategory;

    private String billingCategory;

    private String urbanType;

    private LocalDate creationDate;

    private String meterState;

    private String meterType;

    private Integer readingYear;

    private Integer readingMonth;

    private LocalDate readingDate;

    private Double consumptionIndex;

    private Double consumedVolume;

    private Integer region;
}
