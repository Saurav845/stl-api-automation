package com.sportstech.api.base;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import io.restassured.response.Response;
import org.junit.jupiter.api.TestInstance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Abstract base for all API test classes.
 *
 * <p>Centralises authentication so subclasses never need to repeat the
 * login boilerplate.  The class is annotated {@code PER_CLASS} so that
 * non-static {@code @BeforeAll} methods work in every subclass without
 * re-annotating each one.
 *
 * <p>Usage in a subclass:
 * <pre>{@code
 * public class MyTest extends BaseApiTest {
 *
 *     private MyClient myClient;
 *
 *     @BeforeAll
 *     public void setup() {
 *         myClient = new MyClient();
 *         loginWithDefaultUser();   // populates this.token
 *     }
 * }
 * }</pre>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseApiTest {

    protected static final ConfigLoader CONFIG = ConfigLoader.getInstance();

    /** Bearer token populated by any of the {@code login*} helpers. */
    protected String token;

    /**
     * User ID extracted from the login response ({@code data.userInfo.userId}).
     * Populated alongside {@link #token} when available.
     */
    protected String userId;

    public static void assertStatus(Response response, int expectedStatus, String message) {
        assertEquals(expectedStatus, response.statusCode(),
                message + " — response body: " + response.body().asString());
    }

    // ── Convenience login methods ────────────────────────────────────────────

    /** Authenticates with the configured default test user. */
    protected void loginWithDefaultUser() {
        token = authenticate(
                CONFIG.getProperty("test.user.email"),
                CONFIG.getProperty("test.user.password")
        );
    }

    /** Authenticates with the default test user using a specific STL client header. */
    protected void loginWithDefaultUser(String stlClient) {
        token = authenticate(
                CONFIG.getProperty("test.user.email"),
                CONFIG.getProperty("test.user.password"),
                stlClient
        );
    }

    // ── Generic authenticate helpers ─────────────────────────────────────────

    /** Authenticates with the given credentials and returns the bearer token. */
    protected String authenticate(String email, String password) {
        return authenticate(email, password, null);
    }

    /**
     * Authenticates with the given credentials and STL client, asserts a 200 response,
     * and returns the bearer token.
     *
     * @param email     user email
     * @param password  user password
     * @param stlClient optional {@code x-stl-client} header value; uses config default when null
     * @return bearer token
     */
    protected String authenticate(String email, String password, String stlClient) {
        LoginRequest req = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        AuthClient authClient = new AuthClient();
        Response response = stlClient != null
                ? authClient.login(req, stlClient)
                : authClient.login(req);

        assertEquals(200, response.statusCode(),
                "Login failed for user: " + email + " — " + response.body().asString());

        String tok = response.jsonPath().getString("data.token");
        assertNotNull(tok, "Bearer token must not be null after successful login");

        // Extract userId when present (not all endpoints return it)
        Object userIdObj = response.path("data.userInfo.userId");
        if (userIdObj != null) {
            this.userId = String.valueOf(userIdObj);
        }

        return tok;
    }
}
