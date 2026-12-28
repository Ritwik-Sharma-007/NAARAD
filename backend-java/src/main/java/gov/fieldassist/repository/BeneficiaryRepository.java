package gov.fieldassist.repository;

import gov.fieldassist.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    Optional<Beneficiary> findByGovtIdHashAndGovtIdType(String govtIdHash, String govtIdType);
    Optional<Beneficiary> findByLocalId(String localId);
}
