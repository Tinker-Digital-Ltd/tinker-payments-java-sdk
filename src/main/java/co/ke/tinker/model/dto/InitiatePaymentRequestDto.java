package co.ke.tinker.model.dto;

import co.ke.tinker.enums.Gateway;

import java.util.HashMap;
import java.util.Map;

public class InitiatePaymentRequestDto {
    private final Double amount;
    private final String currency;
    private final String gateway;
    private final String merchantReference;
    private final String returnUrl;
    private final String customerPhone;
    private final String customerEmail;
    private final String transactionDesc;
    private final Map<String, Object> metadata;
    private final String paymentMethod;
    private final String customerName;
    private final String country;
    private final String productId;
    private final String externalCustomerId;
    private final String presentedOfferingId;

    public InitiatePaymentRequestDto(Double amount, String currency, String merchantReference, String returnUrl) {
        this(amount, currency, (String) null, merchantReference, returnUrl);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, String gateway, String merchantReference, String returnUrl) {
        this(amount, currency, gateway, merchantReference, returnUrl, null, null, null, null, null);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, Gateway gateway, String merchantReference, String returnUrl) {
        this(amount, currency, gateway, merchantReference, returnUrl, null, null, null, null);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, Gateway gateway, String merchantReference, String returnUrl,
                                     String customerPhone, String customerEmail, String transactionDesc, Map<String, Object> metadata) {
        this(amount, currency, gateway, merchantReference, returnUrl, customerPhone, customerEmail, transactionDesc, metadata, null);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, Gateway gateway, String merchantReference, String returnUrl,
                                     String customerPhone, String customerEmail, String transactionDesc, Map<String, Object> metadata,
                                     String paymentMethod) {
        this(amount, currency, gateway.getValue(), merchantReference, returnUrl, customerPhone, customerEmail, transactionDesc, metadata, paymentMethod);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, String gateway, String merchantReference, String returnUrl,
                                     String customerPhone, String customerEmail, String transactionDesc, Map<String, Object> metadata,
                                     String paymentMethod) {
        this(amount, currency, gateway, merchantReference, returnUrl, customerPhone, customerEmail, transactionDesc, metadata, paymentMethod, null, null);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, String gateway, String merchantReference, String returnUrl,
                                     String customerPhone, String customerEmail, String transactionDesc, Map<String, Object> metadata,
                                     String paymentMethod, String customerName, String country) {
        this(amount, currency, gateway, merchantReference, returnUrl, customerPhone, customerEmail, transactionDesc, metadata, paymentMethod, customerName, country, null, null, null);
    }

    public InitiatePaymentRequestDto(Double amount, String currency, String gateway, String merchantReference, String returnUrl,
                                     String customerPhone, String customerEmail, String transactionDesc, Map<String, Object> metadata,
                                     String paymentMethod, String customerName, String country,
                                     String productId, String externalCustomerId, String presentedOfferingId) {
        this.amount = amount;
        this.currency = currency;
        this.gateway = gateway;
        this.merchantReference = merchantReference;
        this.returnUrl = returnUrl;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.transactionDesc = transactionDesc;
        this.metadata = metadata;
        this.paymentMethod = paymentMethod;
        this.customerName = customerName;
        this.country = country;
        this.productId = productId;
        this.externalCustomerId = externalCustomerId;
        this.presentedOfferingId = presentedOfferingId;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", amount);
        payload.put("currency", currency);
        payload.put("merchantReference", merchantReference);
        payload.put("returnUrl", returnUrl);

        if (gateway != null) {
            payload.put("gateway", gateway);
        }
        if (customerPhone != null) {
            payload.put("customerPhone", customerPhone);
        }
        if (customerEmail != null) {
            payload.put("customerEmail", customerEmail);
        }
        if (customerName != null) {
            payload.put("customerName", customerName);
        }
        if (country != null) {
            payload.put("country", country);
        }
        if (transactionDesc != null) {
            payload.put("transactionDesc", transactionDesc);
        }
        if (metadata != null) {
            payload.put("metadata", metadata);
        }
        if (paymentMethod != null) {
            payload.put("paymentMethod", paymentMethod);
        }
        if (productId != null) {
            payload.put("product_id", productId);
        }
        if (externalCustomerId != null) {
            payload.put("external_customer_id", externalCustomerId);
        }
        if (presentedOfferingId != null) {
            payload.put("presented_offering_id", presentedOfferingId);
        }

        return payload;
    }

    public Double getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getGateway() {
        return gateway;
    }

    public String getGatewayId() {
        return gateway;
    }

    public String getMerchantReference() {
        return merchantReference;
    }

    public String getReturnUrl() {
        return returnUrl;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getTransactionDesc() {
        return transactionDesc;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCountry() {
        return country;
    }

    public String getProductId() {
        return productId;
    }

    public String getExternalCustomerId() {
        return externalCustomerId;
    }

    public String getPresentedOfferingId() {
        return presentedOfferingId;
    }
}
