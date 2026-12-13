# Tinker Payments Java SDK

Java 11+ SDK with automatic authentication, payments, subscriptions and signed webhooks. Keep secret keys on the server.

## Install and configure

Run `mvn install` from the SDK checkout to install locally, then add the dependency to your application:

```xml
<dependency>
    <groupId>co.ke.tinker</groupId>
    <artifactId>tinker-payments-java-sdk</artifactId>
    <version>0.7.0</version>
</dependency>
```

Gradle uses `implementation("co.ke.tinker:tinker-payments-java-sdk:0.7.0")`.

Test key prefixes select `https://sandbox-api.tinkerpayments.com/v1/`; other keys select `https://api.tinkerpayments.com/v1/`. Override with `new Payments(pk, sk, null, "https://custom-host/v1")`. A custom host gets `/v1` appended when absent.

## Payments

The examples share the same `client`; place executable statements inside an application method/function.

```java
import co.ke.tinker.Payments;
import co.ke.tinker.enums.Gateway;
import co.ke.tinker.model.dto.InitiatePaymentRequestDto;
import co.ke.tinker.model.dto.QueryPaymentRequestDto;

var client = new Payments("pk_test_xxx", "sk_test_xxx");
var payment = client.transactions().initiate(new InitiatePaymentRequestDto(
    100.0, "KES", Gateway.MPESA, "ORDER-12345",
    "https://merchant.example/payment/return", "+254712345678", null, null, null));
var result = client.transactions().query(new QueryPaymentRequestDto(
    "TXN-abc123xyz", Gateway.MPESA));
```

On initiate, `gateway` is optional: use `(amount, currency, merchantReference, returnUrl)` to let routing pick. Any registered provider id works: pass a string, e.g. `new QueryPaymentRequestDto("TXN-abc123xyz", "futurepay")`; `Gateway` constants (including `PESAPAL`) stay available, and `getGateway()` and `getGatewayId()` return the raw id string (`getGateway()` returned a `Gateway`, or null for an unknown id, before). List providers with `client.transactions().capabilities("KES", "KE")` (both arguments optional). Payment statuses: `completed` is read as `success`; `PaymentStatus` has every status the API sends (`AUTHORISED`, `BLOCKED`, `REFUNDED`, `PARTIALLY_REFUNDED`, `EXPIRED` included); a status this SDK does not know is `PaymentStatus.UNKNOWN` and `getStatusValue()` returns it as sent. `REVERSED` is new.

Payments use currency units. Mpesa requires `customerPhone`; `returnUrl` is the browser destination, while webhooks are configured separately in the dashboard. Hosted providers can return an authorization URL through `payment.getInitiationData().getAuthorizationUrl()`; check for absent initiation data before redirecting.

### Apple Pay / Google Pay

Set `paymentMethod` (`"apple_pay"` or `"google_pay"`; `"bnpl"`: Klarna on Stripe Checkout) with the Stripe gateway; `customerEmail` is optional. Return `clientSecret` and `publishableKey` from `payment.getInitiationData()` to the browser (`authorizationUrl` is null).

```java
var payment = client.transactions().initiate(new InitiatePaymentRequestDto(
    10.0, "USD", Gateway.STRIPE, "ORDER-12346",
    "https://merchant.example/payment/return", null, null, null, null, "apple_pay"));
var data = payment.getInitiationData();
var body = Map.of("clientSecret", data.getClientSecret(), "publishableKey", data.getPublishableKey());
```

```html
<div id="wallet"></div>
<p id="wallet-error" role="alert"></p>
<script src="https://js.stripe.com/v3/"></script>
<script type="module">
  const { clientSecret, publishableKey } = await fetch("/checkout/wallet", { method: "POST" }).then((r) => r.json());
  const stripe = Stripe(publishableKey);
  const elements = stripe.elements({ clientSecret });
  const wallet = elements.create("expressCheckout", { paymentMethods: { applePay: "always", googlePay: "always" } });
  wallet.mount("#wallet");
  wallet.on("confirm", async (event) => {
    const { error } = await stripe.confirmPayment({ elements, clientSecret, redirect: "if_required", confirmParams: { return_url: location.href } });
    if (error) {
      event.paymentFailed({ reason: "fail" });
      document.querySelector("#wallet-error").textContent = error.message;
    }
  });
</script>
```

The result arrives through `payment.*` webhooks. Apple Pay and Google Pay on the web need the checkout domain registered with Stripe.

## Provider examples

Every provider takes the same request. The fragments use the string-gateway constructor `(amount, currency, gateway, merchantReference, returnUrl, customerPhone, customerEmail, transactionDesc, metadata, paymentMethod, customerName, country)`. Keys and values are fake.

```java
import co.ke.tinker.exception.FeatureNotSupportedException;
import co.ke.tinker.model.dto.InitiatePaymentRequestDto;

var tx = client.transactions();
var returnUrl = "https://shop.example/return";

// Redirect (Paystack, Pesapal, PayPal, Flutterwave, DPO, Interswitch, Adyen, Plaid, hosted Stripe):
// send the customer to payment.getInitiationData().getAuthorizationUrl().
var payment = tx.initiate(new InitiatePaymentRequestDto(
    2500.0, "NGN", "paystack", "ORDER-1", returnUrl,
    null, "jane@example.com", null, null, null, null, null));

// Phone approval (M-Pesa, MTN MoMo): no authorization URL. The customer approves on their phone
// and the result arrives as a payment.completed or payment.failed webhook.
tx.initiate(new InitiatePaymentRequestDto(
    100.0, "KES", "mpesa", "ORDER-2", returnUrl,
    "+254712345678", null, null, null, null, null, null));

// Klarna (paymentMethod "bnpl" on Stripe or Adyen) is captured at once. Adyen also needs country
// (AT DK FI DE NO SE CH NL GB US) and that country's currency.
tx.initiate(new InitiatePaymentRequestDto(
    49.9, "EUR", "adyen", "ORDER-3", returnUrl,
    null, "jane@example.com", null, null, "bnpl", null, "DE"));

// Plaid (plaid_transfer, plaid_payments): customerName is required.
// Payment Initiation INITIATED counts as paid.
tx.initiate(new InitiatePaymentRequestDto(
    40.0, "GBP", "plaid_payments", "ORDER-4", returnUrl,
    null, "jane@example.com", null, null, null, "Jane Doe", "GB"));

// Ask first, then handle a refusal.
for (var p : tx.capabilities("KES", "KE").getProviders()) {
    System.out.println(p.getGateway() + " " + p.getCapabilities().get("pay_mobile_money"));
}
try {
    tx.initiate(new InitiatePaymentRequestDto(
        100.0, "KES", "mpesa", "ORDER-5", returnUrl,
        "+254712345678", null, null, null, "apple_pay", null, null));
} catch (FeatureNotSupportedException error) {
    System.out.println(error.getGateway() + " " + error.getFeature() + " " + String.join(",", error.getAlternatives()));
}
```

Pay-as-you-go apps use Tinker's provider credentials; your own need a paid plan (HTTP 403 `PAID_PLAN_REQUIRED`).

## Plan subscriptions

```java
var subscriptions = client.subscriptions();
var plan = subscriptions.createPlan(new CreateSubscriptionPlanRequestDto("Pro", 1000, "KES", List.of("monthly")));
subscriptions.listPlans();
var subscription = subscriptions.create(new CreateSubscriptionRequestDto(
        (String) plan.get("id"), "stripe",
        new SubscriptionCustomerDto("cust_123", "Jane Doe", "customer@example.com", null, null)));
subscriptions.list("plan_123", "cust_123", 100, "active"); // all may be null; the last two may be omitted
subscriptions.updatePlan("plan_123", new CreateSubscriptionPlanRequestDto("Pro", 10, "EUR", List.of("monthly")));
subscriptions.deletePlan("plan_123");
subscriptions.listInvoices("sub_123", 1, 25); // any argument may be null
subscriptions.cancel((String) subscription.get("subscription_id"));
subscriptions.uncancel((String) subscription.get("subscription_id")); // undo a cancellation scheduled for the period end; 409 SUBSCRIPTION_ENDED, SUBSCRIPTION_NOT_SCHEDULED_TO_CANCEL or UNCANCEL_NOT_SUPPORTED
```

DTOs are in `co.ke.tinker.model.dto`. `InitiatePaymentRequestDto` takes optional `customerName` and `country` (ISO alpha-2) in its last two arguments, `CreateSubscriptionRequestDto` an optional `country`; `getCountry()` returns it on payments and `payment.*` webhooks.

## Managed recurring billing

Checkout uses exact integer minor-unit prices (`15000` = EUR 150.00), a `month` or `year` interval, and a quantity. The SDK does not convert prices or apply discounts. Responses are unwrapped data maps/objects.

| Method | Purpose |
|---|---|
| `checkout` | Create an exact-price recurring checkout |
| `expireCheckout` | Expire an abandoned open checkout |
| `billingResource` | Read a managed billing resource |
| `changeQuantity` | Change the current quantity |
| `scheduleQuantity` | Schedule a quantity change |
| `clearScheduledQuantity` | Remove a scheduled quantity change |
| `setCancelAtRenewal` | Set cancellation at renewal; pass false to clear it |
| `setTrialEnd` | Move the trial end, or the next charge of a paid subscription |
| `endTrial` | End a trial now and charge the full period |
| `billingOperation` | Recover the durable result by idempotency key |
| `paymentMethodPortal` | Create a short-lived hosted payment-method link |
| `billingPaymentHistory` | Read one page of captured payments and adjustments |

```java
import co.ke.tinker.model.dto.ManagedCheckout;

var billing = client.subscriptions();
billing.checkout(new ManagedCheckout(
    "workspace-123", "buyer@example.com", "Buyer", "EUR", 15000L, 3, "year",
    "https://example.com/billing", "checkout-123"));
billing.changeQuantity("resource-id", 4, "quantity-123");
billing.setCancelAtRenewal("resource-id", false, "resume-123");
billing.paymentMethodPortal("resource-id", "https://example.com/billing", "portal-123");
var page = billing.billingPaymentHistory("resource-id", "", 0L);
// After an uncertain command response, recover using the SAME key:
var operation = billing.billingOperation("quantity-123");
```

`ManagedCheckout` uses `long` for minor-unit amounts and `int` for quantities.
`billingPaymentHistory(id)` is also available for the initial page.

### Expiring an abandoned checkout

An abandoned checkout link can still be completed later and create a second subscription. Expire it with a stable idempotency key (16 to 128 characters):

```java
billing.expireCheckout("checkout-id", "expire-checkout-123456")
```

An `open` checkout becomes `expired` (`managed_state.status` is `canceled`); an already `expired` checkout is returned unchanged, so retrying is safe. If the checkout was completed, the call fails with HTTP 409 `CHECKOUT_COMPLETED` and `outcome: not_applied`: read the checkout with `billingResource` and use its subscription. A subscription ID returns 400 `INVALID_ID`. An expired checkout sends no `subscription.cancelled` webhook.

### Trials with a required payment method

Set `trialDays` (1 to 730) to collect a card at checkout and charge first when the trial ends. The SDK sends `trial_days` only when it is above 0, so checkouts without a trial keep working against servers released before trial support. A gateway without trial support returns HTTP 422 `FEATURE_NOT_SUPPORTED` with `outcome: not_applied`. Limiting a customer to one trial is the app's responsibility.

Instead of `trialDays`, pass `trialEnd` (an `Instant` 48 hours to 730 days ahead) for an exact end. It cannot be combined with `trialDays` (HTTP 400). The SDK sends `trial_end` only when it is set.

```java
billing.checkout(new ManagedCheckout(
    "workspace-123", "buyer@example.com", "Buyer", "EUR", 15000L, 3, "year",
    "https://example.com/billing", "checkout-124", 14));
```

#### Changing the trial end

`setTrialEnd` moves the trial end earlier or later and must be 1 hour to 730 days ahead. On a paid (`active`) subscription it only accepts a time on or after `current_period_end`; the subscription then becomes `trialing` and nothing is charged. Clear scheduled seat changes first. `endTrial` ends a `trialing` subscription now and charges the full period immediately; if the charge fails the subscription becomes `past_due`. Both return the subscription with `managed_state`. State-dependent rejections come back as 502 `BILLING_GATEWAY_ERROR` with `outcome: not_applied`.

```java
billing.setTrialEnd("resource-id", Instant.parse("2027-01-15T00:00:00Z"), "trial-end-123");
billing.endTrial("resource-id", "end-trial-123");
```

Ending a trial early sends `invoice.paid` and `payment.updated` (not `subscription.renewed`). Extending a paid subscription produces a €0 `invoice.paid`.

Checkout and billing resource responses include a provider-neutral `managed_state` map: `status` (`pending`, `trialing`, `active`, `past_due`, `paused` or `canceled`), `trial_ends_at`, `current_period_end` and `cancel_at_period_end`. Read it instead of raw provider fields; grant access while `status` is `trialing` or `active` and `current_period_end` is in the future. Managed subscription webhooks carry `billing_status` and `trial_ends_at`, and `subscription.trial_will_end` arrives up to three days before the trial ends. The trial's €0 invoice sends `invoice.paid` with amount 0 and is not a payment.

Use a stable key per mutation and reuse it with the same payload after a lost response. Recover through the operation lookup; missing or pending results remain uncertain. Only an explicit `outcome` of `not_applied` confirms no mutation.

The payment-method portal changes payment details only; quantity, price and overdue invoice payment are separate actions. It requires an app-owned managed subscription with a dedicated customer. Reuse the operation key after a lost response and use a new key for a deliberately new session after expiry.

For payment history, keep the returned `snapshot` across `next_cursor` pages until `has_more` is false. Amounts are integer minor units and timestamps are UTC RFC3339. History covers captured cash, tax-exclusive eligible amounts, refunds, and dispute principal withdrawals/reinstatements (`reverses_id` identifies the reversed withdrawal).

Quarantine items with `reconciliation_reason` and verify every page before committing a scan. The snapshot is an event cutoff, not an immutable provider snapshot: rescan from the first page to discover later adjustments, then apply facts idempotently by payment/adjustment ID. Zero-cash invoices advance pagination without an item. Processing/dispute fees are excluded from eligible principal; currency conversion and customer credits need explicit reconciliation.

## Customer access

Server-side access for one-time products and subscriptions, keyed by your own customer ID. An unknown customer fails with 404 `CUSTOMER_NOT_FOUND`. Responses are `Map<String, Object>` (lists are `List<Map>`) and path IDs are URL-encoded.

```java
var customers = client.customers();
var customer = customers.getCustomer("cust_123");
var page = customers.listCustomers("jane", 1, 25); // any argument may be null (listCustomers() for none); search is a prefix of the customer ID or email; max 50 per page; returns items (external_customer_id, first_seen, email, phone, active_entitlements), total, page, page_size
var pro = customers.getEntitlement("cust_123", "pro");
if (Boolean.TRUE.equals(pro.get("is_active"))) { /* grant access */ }

customers.grantPromotionalEntitlement("cust_123", "pro", PromotionalGrant.ofDuration("P1W")); // or PromotionalGrant.endingAt(RFC3339); PromotionalGrant.untilRevoked() grants access until revoked
customers.revokePromotionalEntitlements("cust_123", "pro");
customers.alias("cust_123", "anon_456");
customers.transfer("anon_456", "cust_123");
customers.setAttributes("cust_123", Map.of("$email", "jane@example.com")); // a null value (HashMap, not Map.of) removes an attribute
var offerings = customers.getOfferings("cust_123"); // current_offering_identifier, experiment, offerings
var token = customers.createToken("cust_123", 3600); // token, public_key, expires_at; 60 to 86400 seconds, default 3600 when omitted; the app needs a public key first: new apps get one automatically, otherwise 409 PUBLIC_KEY_REQUIRED
```

Catalogue and reporting:

```java
var pro = client.entitlements().create(Map.of("identifier", "pro", "display_name", "Pro"));
client.entitlements().attachProducts((String) pro.get("id"), List.of(productId)); // also detachProducts, list, get, update, delete
client.products().create(Map.of("name", "Credit pack", "price", 5, "currency", "USD", "access_period", "P30D")); // list (optionally limit, type), get, update
client.offerings().create(Map.of("identifier", "default", "is_current", true, "packages", List.of(Map.of("identifier", "monthly", "product_id", productId)))); // list, get, update, delete
client.experiments().create(Map.of("name", "Price test", "control_offering_id", a, "treatment_offering_id", b)); // list, get, stop; control_offering_id and treatment_offering_id are null once an offering is deleted, so read control_offering_identifier and treatment_offering_identifier; result variants carry revenue_by_currency (currency, revenue, purchases)
client.integrations().put("slack", Map.of("secret", webhookUrl, "enabled", true)); // list, delete, test (kind: slack, segment, mixpanel)
client.metrics().get("2026-01-01", "2026-01-31"); // both dates optional (get() for none)
client.subscriptions().listInvoices("sub_123", 1, 25); // any argument may be null; returns items, total, page, page_size
client.subscriptions().listRenewalPrompts("sub_123", 1, 25); // same paging and result shape
client.subscriptions().sendRenewalPrompt("sub_123");
```

`InitiatePaymentRequestDto` accepts `productId`, `externalCustomerId` and `presentedOfferingId`. Webhooks add `subscription.billing_issue`, `subscription.uncancelled`, `subscription.product_changed`, `subscription.extended`, `customer.transferred`, `purchase.completed`, `entitlement.granted`, `entitlement.revoked` and `entitlement.expired`; read them with `getCustomerData()` and `getEntitlementData()`. Subscription events carry `getProductId()`, `getEntitlementIds()`, `getPeriodType()`, `getExpirationAt()` and `getGracePeriodExpirationAt()`.

## Refunds, wallet withdrawals and checkout cancellation

See the [typed workflow guide](docs/merchant-lifecycle.md) for refunds, payout quotes/requests and cancellation capability/history. A payout withdraws your merchant wallet balance to your own verified account and requires the owner's explicit app withdrawal permission. Each creation needs a persisted idempotency key; review, processing and unknown states are not completed money movement or provider cancellation.

## Webhooks

```java
var event = client.webhooks().handle(requestBody);
if (!client.webhooks().verifySignature(event, webhookSecret)) {
    throw new SecurityException("Invalid webhook signature");
}
var transaction = event.toTransaction(); // null for setup/lifecycle events
```

Verify the signature before consuming fields or converting the event to a transaction; reuse the parsed event rather than reading the request body twice. Deduplicate by event ID. The SDK verifies HMAC-SHA256 over the envelope excluding `security`, using the server's field order, map ordering and escaping.

After verification, acknowledge `setup.webhook_test` (`source: onboarding`) with HTTP 200, 202 or 204; it needs no payment lookup or fulfillment. The signed lifecycle events `refund.updated.v1`, `withdrawal.updated.v1` and `checkout.cancellation.updated.v1` carry `data.resource` with `source: payment`. Their typed resources never convert into payment transactions. Poll request IDs if delivery is delayed. `dispute.*` events (`source: dispute`) parse to `DisputeEventDataDto`; the amount is `getAmountMinor() / 10^getAmountExponent()`. `initiate(request, key)` takes an optional idempotency key.

## Errors and response metadata

API errors retain `getHttpStatus()`, `getErrorCode()`, `getProviderCode()`, `getRequestId()`, `getRetryAfter()`, `getOutcome()` and `getErrorDetails()` (the API's `error.details`). Request IDs prefer the response body over `X-Request-ID`; `Retry-After` remains its original string. Non-JSON HTTP failures retain status/headers and an uncertain outcome. Only an explicit `not_applied` outcome confirms no mutation. `getDetails()` (deprecated) is the full error envelope. Token failures carry the status and error code; a non-JSON success response throws `InvalidPayloadException`. Managers expose `getLastMeta()`; `client.getLastAuthMeta()` exposes authentication response metadata.

```java
import co.ke.tinker.exception.ApiException;

try {
    client.transactions().query(new QueryPaymentRequestDto("TXN-abc123xyz", Gateway.MPESA));
} catch (ApiException error) {
    System.err.println(error.getErrorCode() + ": " + error.getMessage());
}
```

An unsupported feature (HTTP 422 `FEATURE_NOT_SUPPORTED`) throws `FeatureNotSupportedException`, a subclass of `ApiException`, with `getGateway()`, `getFeature()` and `getAlternatives()`.

## Development

`mvn test package` builds and tests the Java 11 SDK. Lifecycle tests compare bundled fixtures to the canonical checkout when present; set `TINKER_LIFECYCLE_FIXTURE` to use another fixture path. Signed webhook tests include tampering checks.

MIT License.
