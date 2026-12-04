package cn.tycoding.hardware;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class HardwareSampleDecoder {
    private final ObjectMapper mapper;

    public HardwareSampleDecoder(ObjectMapper mapper) { this.mapper = mapper; }

    /** Null denotes boot text, unrelated output, or malformed JSON. */
    public Sample decode(String line) {
        if (line == null || line.length() > 4096) return null;
        try {
            JsonNode json = mapper.readTree(line);
            if (json == null || !json.isObject() || !json.path("status").isTextual()) return null;
            String status = json.path("status").asText();
            if ("ok".equals(status)) {
                JsonNode temperature = json.get("temperature_c");
                if (temperature == null || !temperature.isNumber()) return new Sample("invalid_reading", null);
                double value = temperature.doubleValue();
                if (!Double.isFinite(value) || value < -55 || value > 125) return new Sample("invalid_reading", null);
                return new Sample("ok", value);
            }
            if ("sensor_not_found".equals(status) || "read_failed".equals(status) || "multiple_sensors".equals(status)) {
                return new Sample(status, null);
            }
        } catch (Exception ignored) {
            // Boot banners and partial/non-JSON output are not measurements.
        }
        return null;
    }

    public static class Sample {
        public final String status;
        public final Double temperature;
        public Sample(String status, Double temperature) { this.status = status; this.temperature = temperature; }
    }
}
