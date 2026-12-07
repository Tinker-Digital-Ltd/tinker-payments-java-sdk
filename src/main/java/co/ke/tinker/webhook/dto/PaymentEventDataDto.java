package co.ke.tinker.webhook.dto;

import co.ke.tinker.enums.PaymentStatus;

import java.util.HashMap;
import java.util.Map;

public class PaymentEventDataDto {
    private final String id;
    private final PaymentStatus status;
    private final String statusValue;
    private final String reference;
    private final Double amount;
    private final String currency;
    private final String channel;
    private final String country;
    private final String createdAt;
    private final String paidAt;
    private final Double refundedAmount;
    private final Map<String, Object> refund;
    private final String subscriptionId;
    private final String externalCustomerId;

    @SuppressWarnings("unchecked")
    public PaymentEventDataDto(Map<String, Object> data) {
        this.id = (String) (data.get("id") != null ? data.get("id") : data.get("payment_id"));
        this.statusValue = PaymentStatus.normalize((String) data.get("status"));
        this.status = PaymentStatus.fromString(statusValue);
        this.reference = (String) data.get("reference");
        Object amountObj = data.get("amount");
        this.amount = amountObj != null ? ((Number) amountObj).doubleValue() : null;
        this.currency = (String) data.get("currency");
        this.channel = (String) data.get("channel");
        this.country = (String) data.get("country");
        this.createdAt = (String) data.get("created_at");
        this.paidAt = (String) data.get("paid_at");
        this.refundedAmount = data.get("refunded_amount") instanceof Number ? ((Number) data.get("refunded_amount")).doubleValue() : null;
        this.refund = data.get("refund") instanceof Map ? (Map<String, Object>) data.get("refund") : null;
        this.subscriptionId = (String) data.get("subscription_id");
        this.externalCustomerId = (String) data.get("external_customer_id");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("status", statusValue);
        result.put("reference", reference);
        result.put("amount", amount);
        result.put("currency", currency);
        result.put("channel", channel);
        if (country != null) {
            result.put("country", country);
        }
        result.put("created_at", createdAt);
        result.put("paid_at", paidAt);
        if (refundedAmount != null) {
            result.put("refunded_amount", refundedAmount);
        }
        if (refund != null) {
            result.put("refund", refund);
        }
        if (subscriptionId != null) {
            result.put("subscription_id", subscriptionId);
        }
        if (externalCustomerId != null) {
            result.put("external_customer_id", externalCustomerId);
        }
        return result;
    }

    public String getId() {
        return id;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getStatusValue() {
        return statusValue;
    }

    public String getReference() {
        return reference;
    }

    public Double getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getChannel() {
        return channel;
    }

    public String getCountry() {
        return country;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getPaidAt() {
        return paidAt;
    }

    public Double getRefundedAmount() {
        return refundedAmount;
    }

    public Map<String, Object> getRefund() {
        return refund;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public String getExternalCustomerId() {
        return externalCustomerId;
    }
}
