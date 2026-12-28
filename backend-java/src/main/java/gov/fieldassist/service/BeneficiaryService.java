package gov.fieldassist.service;

import gov.fieldassist.entity.Beneficiary;
import gov.fieldassist.repository.BeneficiaryRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final IdVerificationProvider idVerificationProvider;

    public BeneficiaryService(BeneficiaryRepository beneficiaryRepository,
                               IdVerificationProvider idVerificationProvider) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.idVerificationProvider = idVerificationProvider;
    }

    /**
     * Phase 2 core flow:
     *  1. Look in local cache first (works fully offline).
     *  2. If not found, try the ID verification provider (mock or real).
     *  3. If the provider has no record either, hand back empty so the caller
     *     can offer manual/offline registration (Phase 2.3).
     */
    public Optional<Beneficiary> lookup(String govtIdType, String govtIdNumber, String jurisdictionId) {
        String hash = sha256(govtIdNumber);

        Optional<Beneficiary> local = beneficiaryRepository.findByGovtIdHashAndGovtIdType(hash, govtIdType);
        if (local.isPresent()) return local;

        return idVerificationProvider.verify(govtIdType, govtIdNumber).map(identity -> {
            Beneficiary b = new Beneficiary();
            b.setLocalId(UUID.randomUUID().toString());
            b.setGovtIdType(govtIdType);
            b.setGovtIdNumber(govtIdNumber);
            b.setGovtIdHash(hash);
            b.setName(identity.name);
            if (identity.dob != null) b.setDob((identity.dob));
            b.setGender(identity.gender);
            b.setAddress(identity.address);
            b.setPhone(identity.phone);
            b.setJurisdictionId(jurisdictionId);
            b.setSyncStatus("PENDING_CREATE"); // cached locally; central sync happens in Phase 7
            return beneficiaryRepository.save(b);
        });
    }

    /** Manual offline registration when the beneficiary exists in neither local cache nor the ID provider. */
    public Beneficiary registerOffline(String govtIdType, String govtIdNumber, String name,
                                        String dob, String gender, String phone, String address,
                                        String jurisdictionId) {
        Beneficiary b = new Beneficiary();
        b.setLocalId(UUID.randomUUID().toString());
        b.setGovtIdType(govtIdType);
        b.setGovtIdNumber(govtIdNumber);
        b.setGovtIdHash(sha256(govtIdNumber));
        b.setName(name);
        b.setDob(dob);
        b.setGender(gender);
        b.setPhone(phone);
        b.setAddress(address);
        b.setJurisdictionId(jurisdictionId);
        b.setSyncStatus("PENDING_CREATE");
        return beneficiaryRepository.save(b);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
}
