# Token Validation Suite

## Purpose

The token validation suite validates the token verification service migration from Spring WebFlux to Spring WebMVC with Java virtual-thread readiness checks. It covers functional JWT regression, security negative testing, WebFlux/WebMVC contract parity, concurrency, performance smoke, observability, integration placeholders, FitBot live dashboard visibility, and release sign-off reporting.

Branch: `feature/token-validation`

## Test Groups

- `token-functional`
- `token-security`
- `token-contract`
- `token-concurrency`
- `token-performance-smoke`
- `token-observability`
- `token-integration`
- `token-regression`

## Core Config Properties

- `token.validation.enabled`
- `token.validation.old.webflux.base.url`
- `token.validation.new.webmvc.base.url`
- `token.validation.endpoint.path`
- `token.validation.issuer`
- `token.validation.audience`
- `token.validation.signing.algorithm`
- `token.validation.trace.header.name`
- `token.validation.span.header.name`
- `token.validation.contract.parity.enabled`
- `token.validation.observability.enabled`
- `token.validation.metrics.enabled`
- `token.validation.virtual.thread.check.enabled`
- `token.validation.integration.enabled`
- `token.validation.revoked.enabled`
- `token.validation.p95.threshold.ms`
- `token.validation.p99.threshold.ms`
- `token.validation.error.rate.threshold`

## FitBot Dashboard Run

```bash
mvn clean test \
  -Denv=staging \
  -Dgroups=token-regression \
  -Ddashboard.enabled=true \
  -Ddashboard.autoOpen=true \
  -Ddashboard.keepalive.seconds=120 \
  -Ddashboard.report.preferred=custom-html \
  -Ddashboard.voice.enabled=true \
  -Ddashboard.voice.name=FitBot \
  -Ddashboard.greeting.user=Saurav \
  -Dself.healing.enabled=true \
  -Dself.healing.auto.write.enabled=false \
  -Dauto.rca.enabled=true
```

## Performance Smoke With Dashboard

```bash
mvn clean test \
  -Denv=staging \
  -Dgroups=token-performance-smoke \
  -Dp95.threshold.ms=150 \
  -Dp99.threshold.ms=300 \
  -Derror.rate.threshold=0.001 \
  -Ddashboard.enabled=true \
  -Ddashboard.autoOpen=true \
  -Ddashboard.report.preferred=custom-html \
  -Dauto.rca.enabled=true
```

## Report Outputs

- HTML report: `target/token-validation-report/index.html`
- JSON execution summary: `target/token-validation-report/execution-summary.json`
- Bug report: `target/token-validation-report/bug-report.html`

When `dashboard.enabled=true`, FitBot exposes links to the generated report and bug report after execution.

## Sensitive Data Handling

- Authorization headers are masked.
- API keys are masked.
- JWT-like values in response/report attachments are redacted.
- Full JWTs are not committed or logged by the token validation client.

## Required Backend / DevOps Inputs

- Old WebFlux base URL.
- New WebMVC base URL.
- Token verification endpoint path.
- Expected success and error schemas.
- Issuer and audience.
- Test signing key, JWK, or externally minted valid JWT.
- Role and scope matrix.
- Revocation/blacklist mechanism.
- API Gateway and downstream protected endpoints.
- Actuator, metrics, and log access.
- Virtual-thread validation endpoint.
- Expected SLA baseline.

## Release Sign-off Checklist

- 100% critical functional scenarios passed.
- No WebFlux/WebMVC contract mismatch.
- No security bypass.
- P95/P99 latency within approved SLA.
- Error rate below accepted threshold.
- No 5xx spike under concurrency.
- Trace behavior generated/preserved as designed.
- No token leakage in responses, report artifacts, or logs.
- Metrics exposed when observability checks are enabled.
- Dependent service auth behavior validated or explicitly signed off.
