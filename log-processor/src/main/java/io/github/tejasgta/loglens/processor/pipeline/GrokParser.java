package io.github.tejasgta.loglens.processor.pipeline;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts structured fields from unstructured message text using named patterns —
 * a minimal grok, not a full implementation. Named captures land in attributes.
 */
@Component
public class GrokParser {

    private static final Map<String, Pattern> PATTERNS = Map.of(
            "apache_common", Pattern.compile(
                    "(?<clientip>\\S+) \\S+ \\S+ \\[(?<ts>[^\\]]+)\\] \"(?<method>\\S+) (?<path>\\S+) \\S+\" (?<status>\\d{3}) (?<bytes>\\S+)"),
            "log4j", Pattern.compile(
                    "(?<ts>\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2},\\d{3}) \\[(?<thread>[^\\]]+)\\] (?<level>\\w+)\\s+(?<logger>[\\w.]+) - (?<msg>.*)"),
            "syslog", Pattern.compile(
                    "(?<ts>\\w{3} +\\d{1,2} \\d{2}:\\d{2}:\\d{2}) (?<host>\\S+) (?<program>[\\w.-]+)(?:\\[(?<pid>\\d+)\\])?: (?<msg>.*)"));

    /**
     * @return extracted fields if the message matches a known pattern
     */
    public Optional<Map<String, String>> extract(String format, String message) {
        Pattern pattern = PATTERNS.get(format);
        if (pattern == null || message == null) {
            return Optional.empty();
        }
        Matcher m = pattern.matcher(message);
        if (!m.matches()) {
            return Optional.empty();
        }
        Map<String, String> fields = new LinkedHashMap<>();
        for (String group : namedGroups(pattern)) {
            String value = m.group(group);
            if (value != null) {
                fields.put(group, value);
            }
        }
        return Optional.of(fields);
    }

    public boolean supports(String format) {
        return PATTERNS.containsKey(format);
    }

    private static List<String> namedGroups(Pattern pattern) {
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9]*)>").matcher(pattern.pattern());
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }
}
