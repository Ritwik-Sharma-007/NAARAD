package gov.fieldassist.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

/**
 * Thin client for the Python FastAPI AI microservice (Phase 4 & 5).
 * Runs on localhost alongside the Java backend on the field node, so this
 * call stays fully offline -- no external network dependency.
 */
@Service
public class AiServiceClient {

    private final WebClient webClient;

    public AiServiceClient(@Value("${ai.service.base-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public Map<String, Object> transcribe(String audioBase64, String language) {
        return webClient.post().uri("/asr")
                .bodyValue(Map.of("audio_base64", audioBase64, "language", language))
                .retrieve().bodyToMono(Map.class).block();
    }

    public Map<String, Object> translate(String text, String sourceLang, String targetLang) {
        return webClient.post().uri("/translate")
                .bodyValue(Map.of("text", text, "source_lang", sourceLang, "target_lang", targetLang))
                .retrieve().bodyToMono(Map.class).block();
    }

    public Map<String, Object> synthesizeSpeech(String text, String language) {
        return webClient.post().uri("/tts")
                .bodyValue(Map.of("text", text, "language", language))
                .retrieve().bodyToMono(Map.class).block();
    }

    /** Phase 5: turn translated free text into structured fields matching a service's form schema. */
    public Map<String, Object> extractForm(String text, String formSchemaJson) {
        return webClient.post().uri("/extract-form")
                .bodyValue(Map.of("text", text, "schema", formSchemaJson))
                .retrieve().bodyToMono(Map.class).block();
    }

    /** Phase 6 (announcement leg only -- eligibility itself is decided by EligibilityEngine). */
    public Map<String, Object> announceScheme(String messageEn, String beneficiaryName, String targetLang) {
        return webClient.post().uri("/scheme-announcement")
                .bodyValue(Map.of("message_template", messageEn, "beneficiary_name", beneficiaryName,
                        "target_lang", targetLang))
                .retrieve().bodyToMono(Map.class).block();
    }
}
