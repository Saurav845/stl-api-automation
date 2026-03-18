# LLM Self-Healing Add-On Migration Guide

This guide explains how to enable and operate the newly integrated LLM Self-Healing module within your Rest Assured API automation framework. The add-on strictly follows your core architecture, ensuring 100% backward-compatibility and zero changes to existing tests.

## 1. What's Changed in the Codebase?

- **New Package Added**: `com.sportstech.api.addon.healing.*` (under `src/main/java`)
- **New Test File Added**: `com.sportstech.api.tests.demo.HealingDemoTest.java` (under `src/test/java`)
- **New Dependencies**: `aspectjrt` and `aspectjweaver` were added to `pom.xml`.
- **AOP Configuration file**: `META-INF/aop.xml`
- **Zero modification to your core `ApiClient` or existing test suites!**

## 2. Global Configuration

The healing module operates based on configurations defined either via JVM System properties (`-Dhealing.enabled=...`) or a fallback `healing.properties` file in your resources.

| Property Name                 | Default | Description                                                                                                   |
| ----------------------------- | ------- | ------------------------------------------------------------------------------------------------------------- |
| `healing.enabled`             | `false` | Master Kill-Switch. If `false`, the framework completely bypasses all healing paths and throws errors immediately. |
| `healing.persistence-enabled` | `false` | If `false`, the JSON Path assertion is fixed at runtime just to pass the test block. If `true`, (future plan) the framework will suggest code diffs for PRs. |
| `healing.confidence-threshold`| `0.85`  | The minimum confidence score (0.0 to 1.0) the LLM model must hit before auto-validating and rewriting a payload path.   |
| `healing.max-payload-size`    | `2048`  | Before forwarding any response payload to the LLM backend for debugging, it is trimmed to this length to preserve tokens and prevent out-of-memory errors on massive 10MB payloads.   |

## 3. How to Execute Tests with Healing ENABLED

By default, executing `mvn test` works exactly as before. The AI model is powered down.

To enable the healing logic explicitly:

```bash
mvn clean test -Dhealing.enabled=true
```

To run the specific demo created for the add-on:

```bash
mvn clean test -Dtest=HealingDemoTest
```

## 4. How the "Healer" Engine Prevents False Positives (Security & Safety)

When `healing.enabled=true` and a test assertion fails, it travels down this strict validation pipeline to prevent auto-passing critical bugs.

### Phase 1: Classifier Gate
* Any `500 Server Error`? **Rejected.** Real Bug!
* Any `401/403 Auth Error`? **Rejected.** Not eligible!
* The failure is flagged locally only if it is a JSON Schema divergence or JsonPath Exception mapping on a `2xx` HTTP response.
* The module immediately scrubs PII tokens, Emails, Phones, JWTs via `PayloadSanitizer` before reaching LLM components.

### Phase 2: Deterministic Matching (No-LLM)
* Before calling an expensive AI, `DeterministicHealer.java` runs lightning-fast heuristic sweeps on the response text to fix basic deviations (e.g. `userId` to `user_id` or `user_id` to `data.user_id`).
* Extremely resilient on large suites!

### Phase 3: The LLM Advisor Fallback
* A mocked `LlmAdvisor` interface sits ready. Currently, it's plugged with `DummyLlmAdvisor` to save API key costs during this trial!
* To swap to OpenAI or Bedrock, simply override `suggest()` to call the respective REST endpoints!

### Phase 4: Local Safety Verification
* Even if an AI says "Path `payload.data.id` is the new target with 99% confidence", the Engine will *first try executing `JsonPath.get("payload.data.id")` locally under the hood*.
* If that new path *still returns null or fails*, the LLM is flagged as hallucinating, and the AI output is **Discarded and the Original Error is Thrown.**

## 5. Integrating with Allure

The module dynamically uses `Allure.getLifecycle()` to append the `@Label("Self-Healed", "true")` and a `.txt` formatted diagnostic summary "🤖 Self-Healing Diagnostics" detailing the old code path, the new healed path, the LLM confidence logic, and the Runtime action executed.

It will **NOT** override your existing request and response logs! 

## 6. Integrating with Jenkins CI

Since the integration uses standard Maven parameter flags (`-Dhealing.enabled=...`), no complex pipeline transformations are needed. In Jenkins:

```groovy
// In your future Jenkinsfile, simply optionally append flags based on environment constraints
sh 'mvn test -Denv=${params.TEST_ENV} -Dhealing.enabled=${params.RUN_HEALING}'
```

---

*Written by your friendly Antigravity assistant.*
