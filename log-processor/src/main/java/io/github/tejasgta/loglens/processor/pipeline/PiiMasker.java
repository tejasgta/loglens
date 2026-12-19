package io.github.tejasgta.loglens.processor.pipeline;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Masks common PII patterns before logs are indexed. Masking happens once, in the
 * pipeline — the raw topic and the DLQ both keep the original message for replay,
 * so the masked form is what reaches Elasticsearch/S3.
 */
@Component
public class PiiMasker {

    private record Rule(Pattern pattern, String replacement) {}

    private static final List<Rule> RULES = List.of(
            new Rule(Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+"), "[EMAIL]"),
            new Rule(Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b"), "[CARD]"),
            new Rule(Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b"), "[SSN]"),
            new Rule(Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"), "[IP]"),
            new Rule(Pattern.compile("(?i)(bearer\\s+)[a-z0-9._~-]+"), "$1[TOKEN]"),
            new Rule(Pattern.compile("(?i)(password|passwd|pwd|secret|api[_-]?key)\\s*[=:]\\s*\\S+"), "$1=[REDACTED]"));

    public String mask(String message) {
        if (message == null || message.isBlank()) {
            return message;
        }
        String masked = message;
        for (Rule rule : RULES) {
            masked = rule.pattern().matcher(masked).replaceAll(rule.replacement());
        }
        return masked;
    }
}
