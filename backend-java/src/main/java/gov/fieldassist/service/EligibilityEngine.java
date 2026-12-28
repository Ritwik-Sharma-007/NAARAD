package gov.fieldassist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.fieldassist.entity.Beneficiary;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Evaluates eligibility rules against a beneficiary + their latest service data.
 *
 * DESIGN NOTE (Phase 6): eligibility is decided HERE, deterministically, never by
 * the LLM. The LLM's only job downstream is to phrase and translate the announcement
 * for a scheme this engine has already confirmed the beneficiary qualifies for.
 * This keeps the entitlement decision auditable and avoids an AI model making
 * incorrect eligibility calls that affect someone's access to a government scheme.
 */
@Service
public class EligibilityEngine {

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @param conditionsJson e.g. [{"field":"age_years","op":"<=","value":5},
     *                             {"field":"vaccination_status","op":"!=","value":"complete"}]
     * @param beneficiary    the beneficiary being evaluated
     * @param contextFields  extra fields from the current service record (e.g. vaccination_status)
     */
    public boolean isEligible(String conditionsJson, Beneficiary beneficiary, Map<String, Object> contextFields) {
        try {
            JsonNode conditions = mapper.readTree(conditionsJson);
            Map<String, Object> facts = buildFacts(beneficiary, contextFields);

            for (JsonNode cond : conditions) {
                String field = cond.get("field").asText();
                String op = cond.get("op").asText();
                JsonNode valueNode = cond.get("value");

                Object actual = facts.get(field);
                if (actual == null) return false; // missing fact -> cannot confirm eligibility, fail closed

                if (!evaluate(actual, op, valueNode)) return false;
            }
            return true;
        } catch (Exception e) {
            // Fail closed: any rule-parsing error means we do NOT announce a scheme.
            return false;
        }
    }

    private Map<String, Object> buildFacts(Beneficiary b, Map<String, Object> contextFields) {
        Map<String, Object> facts = new HashMap<>();
        facts.put("age_years", b.getAgeYears());
        facts.put("gender", b.getGender());
        if (contextFields != null) facts.putAll(contextFields);
        return facts;
    }

    private boolean evaluate(Object actual, String op, JsonNode expected) {
        return switch (op) {
            case "==" -> String.valueOf(actual).equalsIgnoreCase(expected.asText());
            case "!=" -> !String.valueOf(actual).equalsIgnoreCase(expected.asText());
            case "<=" -> toDouble(actual) <= expected.asDouble();
            case ">=" -> toDouble(actual) >= expected.asDouble();
            case "<"  -> toDouble(actual) < expected.asDouble();
            case ">"  -> toDouble(actual) > expected.asDouble();
            default -> false;
        };
    }

    private double toDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        return Double.parseDouble(String.valueOf(o));
    }
}
