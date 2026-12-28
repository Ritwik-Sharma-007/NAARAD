package gov.fieldassist.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_records")
public class ServiceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "local_id", unique = true, nullable = false)
    private String localId;

    @Column(name = "beneficiary_local_id", nullable = false)
    private String beneficiaryLocalId;

    @Column(name = "service_id", nullable = false)
    private String serviceId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    private String status = "PENDING";           // PENDING | COMPLETED | FAILED

    @Lob
    @Column(name = "data_json", nullable = false)
    private String dataJson;                       // filled form fields, JSON string

    @Lob
    @Column(name = "confidence_json")
    private String confidenceJson;                  // per-field ASR/LLM confidence scores

    @Column(nullable = false)
    private Integer version = 1;

    @Column(name = "recorded_at")
    private String recordedAt = java.time.LocalDateTime.now().toString();

    @Column(name = "sync_status")
    private String syncStatus = "PENDING_CREATE";

    // ---- getters / setters ----
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public String getLocalId() { return localId; }
    public void setLocalId(String localId) { this.localId = localId; }
    public String getBeneficiaryLocalId() { return beneficiaryLocalId; }
    public void setBeneficiaryLocalId(String beneficiaryLocalId) { this.beneficiaryLocalId = beneficiaryLocalId; }
    public String getServiceId() { return serviceId; }
    public void setServiceId(String serviceId) { this.serviceId = serviceId; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDataJson() { return dataJson; }
    public void setDataJson(String dataJson) { this.dataJson = dataJson; }
    public String getConfidenceJson() { return confidenceJson; }
    public void setConfidenceJson(String confidenceJson) { this.confidenceJson = confidenceJson; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public String getRecordedAt() { return recordedAt; }
    public void setRecordedAt(String recordedAt) { this.recordedAt = recordedAt; }
    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }
}
