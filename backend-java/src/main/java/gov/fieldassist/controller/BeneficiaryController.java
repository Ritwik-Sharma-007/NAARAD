package gov.fieldassist.controller;

import gov.fieldassist.dto.BeneficiaryLookupRequest;
import gov.fieldassist.entity.Beneficiary;
import gov.fieldassist.service.BeneficiaryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/beneficiary")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    /**
     * Phase 2 core endpoint. Tries local cache first, then the ID provider
     * (mock Aadhaar or real, depending on config) -- works fully offline
     * once a beneficiary is already cached locally.
     */
    @PostMapping("/lookup")
    public ResponseEntity<?> lookup(@Valid @RequestBody BeneficiaryLookupRequest req,
                                     @RequestHeader("X-Jurisdiction-Id") String jurisdictionId) {
        return beneficiaryService.lookup(req.getGovtIdType(), req.getGovtIdNumber(), jurisdictionId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body(java.util.Map.of(
                        "error", "Beneficiary not found in local cache or ID registry",
                        "action", "register_offline")));
    }

    /** Phase 2.3 -- manual offline registration when no record exists anywhere. */
    @PostMapping("/register-offline")
    public ResponseEntity<Beneficiary> registerOffline(@RequestBody OfflineRegistrationRequest req,
                                                         @RequestHeader("X-Jurisdiction-Id") String jurisdictionId) {
        Beneficiary b = beneficiaryService.registerOffline(
                req.govtIdType, req.govtIdNumber, req.name, req.dob,
                req.gender, req.phone, req.address, jurisdictionId);
        return ResponseEntity.ok(b);
    }

    public static class OfflineRegistrationRequest {
        public String govtIdType;
        public String govtIdNumber;
        public String name;
        public String dob;
        public String gender;
        public String phone;
        public String address;
    }
}
