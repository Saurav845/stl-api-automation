# STL API Automation

## Token Verification Migration Suite

The token validation suite lives under `src/test/java/com/sportstech/api/tokenvalidation` and validates the Spring WebFlux to Spring WebMVC token verification migration.

Full operating notes are available in [docs/token-validation-suite.md](docs/token-validation-suite.md).

Before running against a real environment, provide these properties in the target config file or with `-D` overrides:

- `token.validation.enabled=true`
- `token.validation.old.webflux.base.url`
- `token.validation.new.webmvc.base.url`
- `token.validation.endpoint.path`
- `token.validation.issuer`
- `token.validation.audience`
- `token.validation.signing.algorithm`
- `token.validation.valid.jwt` or environment-compatible test signing/JWK setup
- `token.validation.contract.parity.enabled=true` when old and new services are both reachable
- `token.validation.observability.enabled=true` when trace/log/metrics behavior can be validated
- `token.validation.metrics.enabled=true` when `/actuator/prometheus` or equivalent is exposed
- `token.validation.virtual.thread.check.enabled=true` when `/internal/test/thread-info` or equivalent is exposed

The suite intentionally redacts `Authorization` and `x-api-key` values from Allure attachments and does not use the existing verbose Rest Assured logging filter for token calls.

### Commands

```bash
mvn clean test -Denv=staging -Dgroups=token-regression
```

```bash
mvn clean test -Denv=staging -Dgroups=token-functional,token-security,token-contract
```

```bash
mvn clean test -Denv=staging -Dgroups=token-performance-smoke \
  -Dp95.threshold.ms=150 \
  -Dp99.threshold.ms=300 \
  -Derror.rate.threshold=0.001
```

With FitBot dashboard:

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

Report outputs:

- `target/token-validation-report/index.html`
- `target/token-validation-report/execution-summary.json`
- `target/token-validation-report/bug-report.html`

### Release Gates

- 100% critical functional token scenarios pass.
- No unresolved WebFlux vs WebMVC contract mismatch.
- No JWT `none`, algorithm confusion, invalid `kid`, tampering, role escalation, or scope manipulation bypass.
- P95 and P99 latency stay within configured SLA.
- Error rate stays below `token.validation.error.rate.threshold`.
- No 5xx spike during 100/500 concurrent request smoke.
- Trace headers are generated or preserved as designed.
- Metrics are exposed when enabled.
- Responses and reports do not expose full JWT values.

### Backend/DevOps Details Still Required

- Old WebFlux base URL.
- New WebMVC base URL.
- Token verification endpoint path.
- Expected success and error schemas.
- Issuer and audience.
- Test signing key, JWK, or externally minted valid JWT.
- Role and scope matrix.
- Revocation/blacklist mechanism.
- Actuator, metrics, and log access.
- Virtual-thread validation endpoint.
- Expected latency and throughput baseline.
