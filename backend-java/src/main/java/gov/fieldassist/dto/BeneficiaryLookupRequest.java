package gov.fieldassist.dto;

import jakarta.validation.constraints.NotBlank;

public class BeneficiaryLookupRequest {
    @NotBlank
    private String govtIdType;   // AADHAAR, VOTER_ID, RATION_CARD, HEALTH_ID

    @NotBlank
    private String govtIdNumber;

    public String getGovtIdType() { return govtIdType; }
    public void setGovtIdType(String govtIdType) { this.govtIdType = govtIdType; }
    public String getGovtIdNumber() { return govtIdNumber; }
    public void setGovtIdNumber(String govtIdNumber) { this.govtIdNumber = govtIdNumber; }
}
