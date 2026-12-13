package co.ke.tinker.webhook.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class DisputeEventDataDto {
    private final String disputeCaseId;
    private final String normalizedCaseStatus;
    private final String occurredAt;
    private final String deadlineAt;
    private final Long amountMinor;
    private final Integer amountExponent;
    private final String currency;
    private final String submissionId;
    private final String submissionType;
    private final String submissionStatus;

    public DisputeEventDataDto(Map<String, Object> data) {
        this.disputeCaseId = text(data.get("dispute_case_id"));
        this.normalizedCaseStatus = text(data.get("normalized_case_status"));
        this.occurredAt = text(data.get("occurred_at"));
        this.deadlineAt = text(data.get("deadline_at"));
        this.amountMinor = data.get("amount_minor") instanceof Number ? ((Number) data.get("amount_minor")).longValue() : null;
        this.amountExponent = data.get("amount_exponent") instanceof Number ? ((Number) data.get("amount_exponent")).intValue() : null;
        this.currency = text(data.get("currency"));
        this.submissionId = text(data.get("submission_id"));
        this.submissionType = text(data.get("submission_type"));
        this.submissionStatus = text(data.get("submission_status"));
    }

    private static String text(Object value) {
        return value instanceof String ? (String) value : null;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dispute_case_id", disputeCaseId);
        result.put("normalized_case_status", normalizedCaseStatus);
        result.put("occurred_at", occurredAt);
        result.put("deadline_at", deadlineAt);
        result.put("amount_minor", amountMinor);
        result.put("amount_exponent", amountExponent);
        result.put("currency", currency);
        result.put("submission_id", submissionId);
        result.put("submission_type", submissionType);
        result.put("submission_status", submissionStatus);
        return result;
    }

    public String getDisputeCaseId() { return disputeCaseId; }
    public String getNormalizedCaseStatus() { return normalizedCaseStatus; }
    public String getOccurredAt() { return occurredAt; }
    public String getDeadlineAt() { return deadlineAt; }
    public Long getAmountMinor() { return amountMinor; }
    public Integer getAmountExponent() { return amountExponent; }
    public String getCurrency() { return currency; }
    public String getSubmissionId() { return submissionId; }
    public String getSubmissionType() { return submissionType; }
    public String getSubmissionStatus() { return submissionStatus; }
}
