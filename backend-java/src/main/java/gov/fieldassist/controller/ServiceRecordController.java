package gov.fieldassist.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.fieldassist.entity.ServiceRecord;
import gov.fieldassist.repository.ServiceRecordRepository;
import gov.fieldassist.service.AiServiceClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/service-record")
public class ServiceRecordController {

    private final ServiceRecordRepository repository;
    private final AiServiceClient aiServiceClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public ServiceRecordController(ServiceRecordRepository repository, AiServiceClient aiServiceClient) {
        this.repository = repository;
        this.aiServiceClient = aiServiceClient;
    }

    @PostMapping("/voice-to-form")
public ResponseEntity<?> voiceToForm(@RequestBody VoiceToFormRequest req) {

    // STEP 1 — Speech to Text
    Map<String, Object> asrResult =
            aiServiceClient.transcribe(
                    req.audioBase64,
                    req.nativeLang
            );

    String nativeTranscript = "";

    if (asrResult != null && asrResult.get("transcript") != null) {
        nativeTranscript = asrResult.get("transcript").toString();
    }

    Object asrConfidence =
            asrResult != null ? asrResult.get("confidence") : 0;

    System.out.println("===== NAARAD ASR =====");
    System.out.println("Transcript: " + nativeTranscript);
    System.out.println("======================");

    // STEP 2 — Translation
    String translatedText = "";

    try {

        if (!nativeTranscript.isBlank()) {

            Map<String, Object> translation =
                    aiServiceClient.translate(
                            nativeTranscript,
                            req.nativeLang,
                            req.employeeLang
                    );

            if (translation != null &&
                translation.get("translated_text") != null) {

                translatedText =
                        translation.get("translated_text").toString();
            }
        }

    } catch (Exception e) {

        System.out.println(
                "Translation failed: " + e.getMessage()
        );

        // IMPORTANT:
        // Do NOT discard the transcript.
    }

    // STEP 3 — Form extraction
    Map<String, Object> fields = new java.util.HashMap<>();
    Map<String, Object> confidence = new java.util.HashMap<>();

    if (!translatedText.isBlank()) {

        try {

            Map<String, Object> extraction =
                    aiServiceClient.extractForm(
                            translatedText,
                            req.formSchemaJson
                    );

            if (extraction != null) {

                if (extraction.get("fields") instanceof Map) {
                    fields = (Map<String, Object>)
                            extraction.get("fields");
                }

                if (extraction.get("confidence") instanceof Map) {
                    confidence = (Map<String, Object>)
                            extraction.get("confidence");
                }
            }

        } catch (Exception e) {

            System.out.println(
                    "Form extraction failed: " + e.getMessage()
            );
        }
    }

    // STEP 4 — ALWAYS return ASR result
    Map<String, Object> response = new java.util.HashMap<>();

    response.put("nativeTranscript", nativeTranscript);
    response.put("translatedText", translatedText);
    response.put("asrConfidence", asrConfidence);
    response.put("fields", fields);
    response.put("confidence", confidence);

    return ResponseEntity.ok(response);
}

    public static class VoiceToFormRequest {
        public String audioBase64;
        public String nativeLang;
        public String employeeLang;
        public String formSchemaJson;
    }

    @PostMapping("/submit")
    public ResponseEntity<ServiceRecord> submit(@RequestBody SubmitRequest req) throws Exception {
        ServiceRecord record = new ServiceRecord();
        record.setLocalId(UUID.randomUUID().toString());
        record.setBeneficiaryLocalId(req.beneficiaryLocalId);
        record.setServiceId(req.serviceId);
        record.setEmployeeId(req.employeeId);
        record.setStatus(req.status == null ? "COMPLETED" : req.status);
        record.setDataJson(mapper.writeValueAsString(req.data));
        record.setConfidenceJson(req.confidence != null ? mapper.writeValueAsString(req.confidence) : null);
        record.setSyncStatus("PENDING_CREATE");
        return ResponseEntity.ok(repository.save(record));
    }

    @GetMapping("/history/{employeeId}")
    public ResponseEntity<List<ServiceRecord>> history(@PathVariable Long employeeId) {
        return ResponseEntity.ok(repository.findByEmployeeIdOrderByRecordedAtDesc(employeeId));
    }

    public static class SubmitRequest {
        public String beneficiaryLocalId;
        public String serviceId;
        public Long employeeId;
        public String status;
        public Map<String, Object> data;
        public Map<String, Object> confidence;
    }
}