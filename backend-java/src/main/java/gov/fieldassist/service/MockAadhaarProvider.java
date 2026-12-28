package gov.fieldassist.service;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * DEMO-ONLY provider. UIDAI's real e-KYC API requires a licensed AUA/KUA
 * registration that a hackathon team will not have -- this stub simulates
 * the same response shape so the rest of the system (form-fill, sync,
 * eligibility) can be built and demoed honestly against realistic data.
 *
 * To go live: implement IdVerificationProvider against the real UIDAI/State
 * e-Governance API (see RealUidaiProvider.java.template for the request
 * contract) and move @Primary onto that class instead of this one.
 */
@Service
@Primary
public class MockAadhaarProvider implements IdVerificationProvider {

    private final Map<String, VerifiedIdentity> demoDatabase = new HashMap<>();

    public MockAadhaarProvider() {
        demoDatabase.put("AADHAAR:123456789012",
            new VerifiedIdentity("Ramesh Kumar", "2022-03-14", "MALE",
                    "Village Rampur, Block Sadar, Dist. East Singhbhum, Jharkhand", "98XXXXXX10"));
        demoDatabase.put("AADHAAR:234567890123",
            new VerifiedIdentity("Sita Kumari", "1996-07-02", "FEMALE",
                    "Village Rampur, Block Sadar, Dist. East Singhbhum, Jharkhand", "97XXXXXX44"));
        demoDatabase.put("VOTER_ID:JH0123456",
            new VerifiedIdentity("Manoj Soren", "1988-11-20", "MALE",
                    "Village Barudih, Block Potka, Dist. East Singhbhum, Jharkhand", "99XXXXXX02"));
    }

    @Override
    public Optional<VerifiedIdentity> verify(String idType, String idNumber) {
        return Optional.ofNullable(demoDatabase.get(idType.toUpperCase() + ":" + idNumber));
    }
}
