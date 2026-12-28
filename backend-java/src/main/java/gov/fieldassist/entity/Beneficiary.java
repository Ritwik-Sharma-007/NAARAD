package gov.fieldassist.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "beneficiaries")
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "beneficiary_id")
    private Long beneficiaryId;

    @Column(name = "local_id", unique = true, nullable = false)
    private String localId;                 // UUID generated on-device; central_id filled after sync

    @Column(name = "govt_id_type", nullable = false)
    private String govtIdType;               // AADHAAR, VOTER_ID, RATION_CARD, HEALTH_ID

    @Column(name = "govt_id_number", nullable = false)
    private String govtIdNumber;

    @Column(name = "govt_id_hash", nullable = false)
    private String govtIdHash;               // SHA-256 of govtIdNumber, used for lookup without storing plaintext twice

    @Column(nullable = false)
    private String name;

    private String dob;
    private String gender;
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(name = "jurisdiction_id", nullable = false)
    private String jurisdictionId;

    @Column(name = "photo_ref")
    private String photoRef;

    @Column(nullable = false)
    private Integer version = 1;

    @Column(name = "created_at")
    private String createdAt = java.time.LocalDateTime.now().toString();

    @Column(name = "updated_at")
    private String updatedAt = java.time.LocalDateTime.now().toString();

    @Column(name = "sync_status")
    private String syncStatus = "PENDING_CREATE";

    // ---- getters / setters ----
    public Long getBeneficiaryId() { return beneficiaryId; }
    public void setBeneficiaryId(Long beneficiaryId) { this.beneficiaryId = beneficiaryId; }
    public String getLocalId() { return localId; }
    public void setLocalId(String localId) { this.localId = localId; }
    public String getGovtIdType() { return govtIdType; }
    public void setGovtIdType(String govtIdType) { this.govtIdType = govtIdType; }
    public String getGovtIdNumber() { return govtIdNumber; }
    public void setGovtIdNumber(String govtIdNumber) { this.govtIdNumber = govtIdNumber; }
    public String getGovtIdHash() { return govtIdHash; }
    public void setGovtIdHash(String govtIdHash) { this.govtIdHash = govtIdHash; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getJurisdictionId() { return jurisdictionId; }
    public void setJurisdictionId(String jurisdictionId) { this.jurisdictionId = jurisdictionId; }
    public String getPhotoRef() { return photoRef; }
    public void setPhotoRef(String photoRef) { this.photoRef = photoRef; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }

    /** Age in years, used directly by the eligibility rule engine (Phase 6). */
    public int getAgeYears() {
        if (dob == null) return -1;
        LocalDate parsedDob = LocalDate.parse(this.dob);
        return LocalDate.now().getYear() - parsedDob.getYear() -
               (LocalDate.now().getDayOfYear() < parsedDob.getDayOfYear() ? 1 : 0);
    }
}
