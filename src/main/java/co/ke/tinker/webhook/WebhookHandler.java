package co.ke.tinker.webhook;

import co.ke.tinker.exception.InvalidPayloadException;
import co.ke.tinker.exception.WebhookException;
import co.ke.tinker.model.Transaction;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.List;
import java.util.stream.Collectors;

public class WebhookHandler {
    private final ObjectMapper objectMapper;

    public WebhookHandler() {
        this.objectMapper = new ObjectMapper();
    }

    private static final ObjectMapper SIGNING_MAPPER = new ObjectMapper().registerModule(new SimpleModule().addSerializer(Double.class, new JsonSerializer<Double>() {
        @Override
        public void serialize(Double value, JsonGenerator generator, SerializerProvider provider) throws java.io.IOException {
            BigDecimal number = new BigDecimal(Double.toString(value)).stripTrailingZeros();
            int exponent = number.precision() - number.scale() - 1;
            if (number.signum() == 0 || (exponent >= -6 && exponent < 21)) {
                generator.writeNumber(number.toPlainString());
                return;
            }
            String digits = number.unscaledValue().abs().toString();
            String mantissa = (number.signum() < 0 ? "-" : "") + digits.charAt(0) + (digits.length() > 1 ? "." + digits.substring(1) : "");
            generator.writeNumber(mantissa + "e" + (exponent < 0 ? "-" : "+") + Math.abs(exponent));
        }
    }));

    public WebhookEvent handle(String payload) {
        Map<String, Object> data;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(payload, Map.class);
            data = parsed;
        } catch (Exception e) {
            throw new InvalidPayloadException("Invalid JSON payload: " + e.getMessage());
        }

        if (!(data instanceof Map)) {
            throw new InvalidPayloadException("Webhook payload must be a hash");
        }

        return new WebhookEvent(data);
    }

    public WebhookEvent handle(Map<String, Object> payload) {
        if (payload == null) {
            throw new InvalidPayloadException("Webhook payload must be a hash");
        }
        return new WebhookEvent(payload);
    }

    public WebhookEvent handleFromRequest(String requestBody) {
        if (requestBody == null || requestBody.isEmpty()) {
            throw new WebhookException("Unable to read request body");
        }
        return handle(requestBody);
    }

    public Transaction handleAsTransaction(String payload) {
        WebhookEvent event = handle(payload);
        return event.toTransaction();
    }

    public Transaction handleAsTransaction(Map<String, Object> payload) {
        WebhookEvent event = handle(payload);
        return event.toTransaction();
    }

    public boolean verifySignature(WebhookEvent event, String webhookSecret) {
        if (webhookSecret == null || webhookSecret.isEmpty()) {
            return false;
        }

        String signature = event.getSecurity().getSignature();
        if (!"HMAC-SHA256".equals(event.getSecurity().getAlgorithm()) || signature == null || !signature.startsWith("sha256=")) {
            return false;
        }

        try {
            Map<String, Object> payloadWithoutSecurity = new LinkedHashMap<>();
            payloadWithoutSecurity.put("id", event.getId());
            payloadWithoutSecurity.put("type", event.getType());
            payloadWithoutSecurity.put("source", event.getSource());
            payloadWithoutSecurity.put("timestamp", event.getTimestamp());
            payloadWithoutSecurity.put("data", sortMaps(event.getRawData()));
            payloadWithoutSecurity.put("meta", sortMaps(event.getRawMeta()));

            String encoded = SIGNING_MAPPER.writeValueAsString(payloadWithoutSecurity)
                .replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026")
                .replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
            String computed = "sha256=" + hmacSha256Hex(encoded, webhookSecret);
            return java.security.MessageDigest.isEqual(signature.getBytes(StandardCharsets.UTF_8), computed.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    public boolean verifySignature(String payload, String webhookSecret) {
        return verifySignature(handle(payload), webhookSecret);
    }

    public boolean verifySignature(Map<String, Object> payload, String webhookSecret) {
        return verifySignature(handle(payload), webhookSecret);
    }

    @SuppressWarnings("unchecked")
    private Object sortMaps(Object value) {
        if (value instanceof Map) {
            Map<String, Object> sorted = new TreeMap<>();
            ((Map<String, Object>) value).forEach((key, item) -> sorted.put(key, sortMaps(item)));
            return sorted;
        }
        if (value instanceof List) {
            return ((List<?>) value).stream().map(this::sortMaps).collect(Collectors.toList());
        }
        return value;
    }

    private String hmacSha256Hex(String payload, String secret) throws Exception {
        Mac sha256Hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256Hmac.init(secretKey);
        byte[] hash = sha256Hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
