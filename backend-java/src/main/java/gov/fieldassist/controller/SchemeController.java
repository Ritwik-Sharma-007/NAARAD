package gov.fieldassist.controller;

import gov.fieldassist.entity.Beneficiary;
import gov.fieldassist.repository.BeneficiaryRepository;
import gov.fieldassist.service.AiServiceClient;
import gov.fieldassist.service.EligibilityEngine;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/scheme")
public class SchemeController {

    private final EligibilityEngine eligibilityEngine;
    private final AiServiceClient aiServiceClient;
    private final BeneficiaryRepository beneficiaryRepository;

    // Hardcoded for demo scope; a SchemeRepository/EligibilityRuleRepository
    // would back this from the `schemes`/`eligibility_rules` tables in a fuller build.
    private static final String IMMUNIZATION_RULE = "[{\"field\":\"age_years\",\"op\":\"<=\",\"value\":5},"
            + "{\"field\":\"vaccination_status\",\"op\":\"!=\",\"value\":\"complete\"}]";
    private static final String IMMUNIZATION_MESSAGE =
            "Good news {beneficiary_name}. Your child is eligible for free vaccination under Mission "
            + "Indradhanush. Please visit the nearest PHC on the next scheduled date.";

    public SchemeController(EligibilityEngine eligibilityEngine, AiServiceClient aiServiceClient,
                             BeneficiaryRepository beneficiaryRepository) {
        this.eligibilityEngine = eligibilityEngine;
        this.aiServiceClient = aiServiceClient;
        this.beneficiaryRepository = beneficiaryRepository;
    }

    /**
     * Phase 6 end-to-end: evaluate eligibility (deterministic, Java) -> if eligible,
     * ask the Python service to phrase + translate + speak the announcement in the
     * beneficiary's chosen language. Eligibility itself never touches the LLM.
     */
    @PostMapping("/check-and-announce/{beneficiaryId}")
    public ResponseEntity<?> checkAndAnnounce(@PathVariable Long beneficiaryId,
                                               @RequestParam String targetLang,
                                               @RequestBody(required = false) Map<String, Object> contextFields) {
        Beneficiary beneficiary = beneficiaryRepository.findById(beneficiaryId)
                .orElseThrow(() -> new RuntimeException("Beneficiary not found"));

        boolean eligible = eligibilityEngine.isEligible(IMMUNIZATION_RULE, beneficiary, contextFields);
        if (!eligible) {
            return ResponseEntity.ok(Map.of("eligible", false));
        }

        Map<String, Object> announcement = aiServiceClient.announceScheme(
                IMMUNIZATION_MESSAGE, beneficiary.getName(), targetLang);

        return ResponseEntity.ok(Map.of(
                "eligible", true,
                "scheme", "mission_indradhanush",
                "announcement", announcement // { text: "...", audio_base64: "..." }
        ));
    }
}
