package co.ke.tinker.model.lifecycle;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Currency-unit lifecycle contract. Acceptance is separate from completion. */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class PaymentDetail {
    @JsonProperty("id")
    public String id;
    @JsonProperty("gateway")
    public String gateway;
    @JsonProperty("payment_reference")
    public String paymentReference;
    @JsonProperty("merchant_reference")
    public String merchantReference;
    @JsonProperty("status")
    public String status;
    @JsonProperty("amount")
    public Double amount;
    @JsonProperty("refunded_amount")
    public Double refundedAmount;
    @JsonProperty("currency")
    public String currency;
    @JsonProperty("country")
    public String country;
    @JsonProperty("refundable_amount")
    public Double refundableAmount;
    @JsonProperty("refund_capability")
    public RefundCapability refundCapability;
    @JsonProperty("refunds")
    public java.util.List<Refund> refunds;

    public PaymentDetail() {}

    public String getId() { return id; }

    public String getGateway() { return gateway; }

    public String getPaymentReference() { return paymentReference; }

    public String getMerchantReference() { return merchantReference; }

    public String getStatus() { return status; }

    public Double getAmount() { return amount; }

    public Double getRefundedAmount() { return refundedAmount; }

    public String getCurrency() { return currency; }

    public String getCountry() { return country; }

    public Double getRefundableAmount() { return refundableAmount; }

    public RefundCapability getRefundCapability() { return refundCapability; }

    public java.util.List<Refund> getRefunds() { return refunds; }
}
