package gov.fieldassist.service;

import java.util.Optional;

/**
 * Abstraction over any government ID verification backend.
 * Swap MockAadhaarProvider for a real UIDAI/State e-Governance client
 * by changing ONE @Primary annotation -- no controller/service code changes needed.
 */
public interface IdVerificationProvider {

    /** Returns demographic details for a given ID, or empty if not found / not verifiable. */
    Optional<VerifiedIdentity> verify(String idType, String idNumber);

    class VerifiedIdentity {
        public String name;
        public String dob;       // ISO yyyy-MM-dd
        public String gender;
        public String address;
        public String phone;      // may be masked depending on provider's consent scope

        public VerifiedIdentity(String name, String dob, String gender, String address, String phone) {
            this.name = name; this.dob = dob; this.gender = gender;
            this.address = address; this.phone = phone;
        }
    }
}
