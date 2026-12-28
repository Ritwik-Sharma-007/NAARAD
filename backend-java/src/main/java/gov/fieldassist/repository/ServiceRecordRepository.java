package gov.fieldassist.repository;

import gov.fieldassist.entity.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Long> {
    List<ServiceRecord> findByEmployeeIdOrderByRecordedAtDesc(Long employeeId);
    List<ServiceRecord> findByBeneficiaryLocalId(String beneficiaryLocalId);
    List<ServiceRecord> findBySyncStatus(String syncStatus);
}
