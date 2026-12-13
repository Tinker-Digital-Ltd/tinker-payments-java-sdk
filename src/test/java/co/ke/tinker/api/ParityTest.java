package co.ke.tinker.api;

import co.ke.tinker.model.lifecycle.RefundCapability;
import co.ke.tinker.Payments;
import co.ke.tinker.exception.AuthenticationException;
import co.ke.tinker.exception.InvalidPayloadException;
import co.ke.tinker.exception.NetworkException;
import co.ke.tinker.model.Transaction;
import co.ke.tinker.model.dto.CreateSubscriptionRequestDto;
import co.ke.tinker.model.dto.InitiatePaymentRequestDto;
import co.ke.tinker.model.dto.ManagedCheckout;
import co.ke.tinker.model.dto.SubscriptionCustomerDto;
import co.ke.tinker.webhook.WebhookEvent;
import co.ke.tinker.webhook.WebhookHandler;
import co.ke.tinker.webhook.dto.DisputeEventDataDto;
import co.ke.tinker.webhook.dto.PaymentEventDataDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ParityTest {
    private HttpServer server;
    private int status = 200;
    private String reply = "{\"success\":true,\"data\":{\"ok\":true}}";
    private int authStatus = 200;
    private String authReply = "{\"token\":\"token\",\"expires_in\":3600}";
    private Payments client;
    private final ObjectMapper mapper = new ObjectMapper();
    private final List<String> authContentTypes = new ArrayList<>();
    private final List<String> authBodies = new ArrayList<>();
    private final List<String> paths = new ArrayList<>();
    private final List<String> queries = new ArrayList<>();
    private final List<Headers> headers = new ArrayList<>();
    private final List<Map<?, ?>> bodies = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String response;
            if (exchange.getRequestURI().getPath().endsWith("/auth/token")) {
                authContentTypes.add(exchange.getRequestHeaders().getFirst("Content-Type"));
                authBodies.add(body);
                response = authReply;
            } else {
                paths.add(exchange.getRequestURI().getRawPath());
                queries.add(exchange.getRequestURI().getRawQuery());
                headers.add(exchange.getRequestHeaders());
                bodies.add(body.isEmpty() ? null : mapper.readValue(body, Map.class));
                response = reply;
            }
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            int code = exchange.getRequestURI().getPath().endsWith("/auth/token") ? authStatus : status;
            exchange.sendResponseHeaders(code, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        client = new Payments("public", "secret", null, "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private Map<?, ?> lastBody() {
        return bodies.get(bodies.size() - 1);
    }

    @Test
    void initiateStillProcessingExposesOperation() {
        InitiatePaymentRequestDto request = new InitiatePaymentRequestDto(1.0, "KES", "m1", "https://e.com");
        assertNull(client.transactions().initiate(request).getOperationId());
        status = 202;
        reply = "{\"success\":true,\"data\":{\"operation_id\":\"op1\",\"execution_status\":\"executing\",\"retry_allowed\":false}}";
        Transaction pending = client.transactions().initiate(request, "key");
        assertEquals("op1", pending.getOperationId());
        assertEquals("executing", pending.getExecutionStatus());
        assertNull(pending.getInitiationData());
    }

    @Test
    void listsSendOptionalFilters() {
        reply = "{\"success\":true,\"data\":[]}";
        client.subscriptions().list(null, null);
        client.subscriptions().list(null, null, 5, "past_due");
        client.products().list();
        client.products().list(500, "one_time");
        assertEquals(java.util.Arrays.asList(null, "limit=5&status=past_due", null, "limit=500&type=one_time"), queries);
    }

    @Test
    void nonJsonSuccessResponseIsAnInvalidPayload() {
        status = 204;
        reply = "";
        assertDoesNotThrow(() -> client.metrics().get());
        status = 200;
        reply = "<html>";
        assertThrows(InvalidPayloadException.class, () -> client.metrics().get());
    }

    @Test
    void nonJsonTokenResponseIsAnInvalidPayload() {
        authReply = "<html>";
        assertThrows(InvalidPayloadException.class, () -> client.metrics().get());
    }

    @Test
    void tokenFailuresCarryStatusAndErrorCode() {
        authStatus = 401;
        authReply = "{\"success\":false,\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"bad\"}}";
        AuthenticationException rejected = assertThrows(AuthenticationException.class, () -> client.metrics().get());
        assertEquals(401, rejected.getHttpStatus());
        assertEquals("UNAUTHORIZED", rejected.getErrorCode());
        authStatus = 502;
        authReply = "<html>";
        NetworkException gateway = assertThrows(NetworkException.class, () -> client.metrics().get());
        assertEquals(502, gateway.getHttpStatus());
    }

    @Test
    void authTokenIsSentAsForm() {
        client.metrics().get();
        assertEquals(1, authContentTypes.size());
        assertTrue(authContentTypes.get(0).startsWith("application/x-www-form-urlencoded"));
        assertTrue(authBodies.get(0).startsWith("credentials="));
    }

    @Test
    void initiateSendsOptionalIdempotencyKey() {
        InitiatePaymentRequestDto request = new InitiatePaymentRequestDto(10.0, "KES", "paystack", "m1", "https://e.com");
        client.transactions().initiate(request, "key-1");
        assertEquals("key-1", headers.get(0).getFirst("Idempotency-Key"));
        client.transactions().initiate(request);
        assertNull(headers.get(1).getFirst("Idempotency-Key"));
        assertThrows(InvalidPayloadException.class, () -> client.transactions().initiate(request, " "));
    }

    @Test
    void subscriptionCreateSendsReturnUrlAndEscapesIds() {
        SubscriptionCustomerDto customer = new SubscriptionCustomerDto("c1", "n");
        client.subscriptions().create(new CreateSubscriptionRequestDto("p", "paystack", customer, "pm", "monthly", "KE", "https://e.com/r"));
        assertEquals("https://e.com/r", lastBody().get("return_url"));
        assertEquals("pm", lastBody().get("payment_method_id"));
        client.subscriptions().cancel("a/b");
        assertTrue(paths.get(1).endsWith("/subscriptions/a%2Fb/cancel"));
        client.subscriptions().uncancel("a/b");
        assertTrue(paths.get(2).endsWith("/subscriptions/a%2Fb/uncancel"));
    }

    @Test
    void managedCheckoutSendsEntitlements() {
        client.subscriptions().checkout(new ManagedCheckout("c", "e@x.com", "n", "KES", 100, 1, "month", "https://e.com", "k", 0, (Instant) null, List.of("pro")));
        assertEquals(List.of("pro"), lastBody().get("entitlements"));
        client.subscriptions().checkout(new ManagedCheckout("c", "e@x.com", "n", "KES", 100, 1, "month", "https://e.com", "k"));
        assertFalse(lastBody().containsKey("entitlements"));
    }

    @Test
    void initiateOmitsAnUnsetGateway() {
        client.transactions().initiate(new InitiatePaymentRequestDto(1.234, "KWD", "m1", "https://e.com"));
        assertFalse(lastBody().containsKey("gateway"));
        assertEquals(1.234, lastBody().get("amount"));
    }

    @Test
    void refundCapabilityKeepsAmountDecimals() throws Exception {
        RefundCapability capability = new ObjectMapper().readValue("{\"amount_decimals\":3,\"unavailable_reason\":\"collection_unposted\"}", RefundCapability.class);
        assertEquals(3, capability.getAmountDecimals());
        assertEquals("collection_unposted", capability.getUnavailableReason());
    }

    @Test
    void parsesDisputeWebhooks() {
        WebhookHandler handler = new WebhookHandler();
        WebhookEvent opened = handler.handle("{\"id\":\"e\",\"type\":\"dispute.opened\",\"source\":\"dispute\",\"data\":{\"dispute_case_id\":\"d1\",\"occurred_at\":\"2026-12-07T10:00:00Z\",\"normalized_case_status\":\"open\",\"deadline_at\":null,\"amount_minor\":5000,\"amount_exponent\":2,\"currency\":\"KES\"}}");
        assertTrue(opened.isDisputeEvent());
        DisputeEventDataDto dispute = opened.getDisputeData();
        assertEquals("d1", dispute.getDisputeCaseId());
        assertEquals("open", dispute.getNormalizedCaseStatus());
        assertEquals(5000L, dispute.getAmountMinor());
        assertEquals(2, dispute.getAmountExponent());
        assertEquals("KES", dispute.getCurrency());
        assertNull(dispute.getDeadlineAt());
        WebhookEvent pending = handler.handle("{\"id\":\"e\",\"type\":\"dispute.accept_pending\",\"source\":\"dispute\",\"data\":{\"dispute_case_id\":\"d1\",\"submission_id\":\"s1\",\"submission_type\":\"accept\",\"submission_status\":\"pending\",\"normalized_case_status\":\"open\"}}");
        assertEquals("s1", pending.getDisputeData().getSubmissionId());
        assertNull(pending.getDisputeData().getAmountMinor());
        assertNull(pending.toTransaction());
    }

    @Test
    void paymentWebhooksKeepRefundAndManagedFields() {
        WebhookHandler handler = new WebhookHandler();
        PaymentEventDataDto refunded = handler.handle("{\"id\":\"e\",\"type\":\"payment.partially_refunded\",\"source\":\"payment\",\"data\":{\"id\":\"p\",\"status\":\"partially_refunded\",\"reference\":\"r\",\"amount\":100,\"currency\":\"KES\",\"refunded_amount\":40,\"refund\":{\"id\":\"rf\",\"amount\":40}}}").getPaymentData();
        assertEquals(40.0, refunded.getRefundedAmount());
        assertEquals("rf", refunded.getRefund().get("id"));
        assertEquals(40.0, refunded.toMap().get("refunded_amount"));
        PaymentEventDataDto managed = handler.handle("{\"id\":\"e\",\"type\":\"payment.updated\",\"source\":\"payment\",\"data\":{\"payment_id\":\"p9\",\"subscription_id\":\"s1\",\"external_customer_id\":\"c1\",\"amount\":10,\"currency\":\"USD\",\"status\":\"success\"}}").getPaymentData();
        assertEquals("p9", managed.getId());
        assertEquals("s1", managed.getSubscriptionId());
        assertEquals("c1", managed.getExternalCustomerId());
    }

    @Test
    void verifiesSignaturesWithGoFloatFormatting() throws Exception {
        String canonical = "{\"id\":\"e\",\"type\":\"payment.updated\",\"source\":\"payment\",\"timestamp\":\"t\",\"data\":{\"a\":2e-7,\"b\":10,\"big\":1e+21,\"c\":100.5},\"meta\":{}}";
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec("s".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8))) hex.append(String.format("%02x", b));
        String payload = "{\"id\":\"e\",\"type\":\"payment.updated\",\"source\":\"payment\",\"timestamp\":\"t\",\"data\":{\"c\":100.5,\"big\":1e+21,\"b\":10.0,\"a\":2e-07},\"meta\":{},\"security\":{\"algorithm\":\"HMAC-SHA256\",\"signature\":\"sha256=" + hex + "\"}}";
        assertTrue(new WebhookHandler().verifySignature(payload, "s"));
    }
}
