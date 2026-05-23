package com.sportstech.api.tokenvalidation.factory;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.tokenvalidation.config.TokenValidationConfig;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class JwtTokenFactory {

    private static final String DEFAULT_HMAC_SECRET =
            "token-validation-local-test-secret-minimum-32-bytes";

    private final TokenValidationConfig config = TokenValidationConfig.getInstance();
    private final RSAKey rsaKey;

    public JwtTokenFactory() {
        this.rsaKey = generateRsaKey();
    }

    public String validToken() {
        String externallyProvidedToken = optionalProperty("token.validation.valid.jwt");
        if (!externallyProvidedToken.isBlank()) {
            return externallyProvidedToken;
        }
        return signedToken(baseClaims().build(), JWSAlgorithm.parse(config.signingAlgorithm()), "token-validation-kid");
    }

    public String expiredToken() {
        Instant now = Instant.now();
        return signedToken(baseClaims()
                .issueTime(Date.from(now.minusSeconds(3600)))
                .expirationTime(Date.from(now.minusSeconds(60)))
                .jwtID("expired-" + UUID.randomUUID())
                .build());
    }

    public String invalidSignatureToken() {
        return JwtTamperer.invalidSignature(validToken());
    }

    public String malformedToken() {
        return JwtTamperer.malformedToken();
    }

    public String revokedToken() {
        return signedToken(baseClaims()
                .jwtID(config.revokedJti())
                .build());
    }

    public String wrongIssuerToken() {
        return signedToken(baseClaims()
                .issuer("https://wrong-issuer.invalid")
                .jwtID("wrong-issuer-" + UUID.randomUUID())
                .build());
    }

    public String wrongAudienceToken() {
        return signedToken(baseClaims()
                .audience("wrong-audience")
                .jwtID("wrong-audience-" + UUID.randomUUID())
                .build());
    }

    public String invalidScopeToken() {
        return signedToken(baseClaims()
                .claim("scope", "token-validation:forbidden")
                .claim("roles", List.of("GUEST"))
                .jwtID("invalid-scope-" + UUID.randomUUID())
                .build());
    }

    public String tamperedClaimsToken() {
        return JwtTamperer.tamperPayloadClaim(validToken(), "sub", "attacker-user-id");
    }

    public String unsupportedAlgorithmToken() {
        return signedToken(baseClaims()
                .jwtID("unsupported-alg-" + UUID.randomUUID())
                .build(), JWSAlgorithm.HS384, "unsupported-alg-kid");
    }

    public String futureIssuedAtToken() {
        Instant future = Instant.now().plusSeconds(3600);
        return signedToken(baseClaims()
                .issueTime(Date.from(future))
                .notBeforeTime(Date.from(future))
                .jwtID("future-iat-" + UUID.randomUUID())
                .build());
    }

    public String missingMandatoryClaimsToken() {
        return JwtTamperer.removePayloadClaim(validToken(), "sub");
    }

    public String noneAlgorithmToken() {
        return new PlainJWT(baseClaims()
                .jwtID("none-alg-" + UUID.randomUUID())
                .build())
                .serialize();
    }

    public String algorithmConfusionToken() {
        return signedToken(baseClaims()
                .jwtID("alg-confusion-" + UUID.randomUUID())
                .build(), JWSAlgorithm.HS256, "alg-confusion-kid");
    }

    public String invalidKidToken() {
        return signedToken(baseClaims()
                .jwtID("invalid-kid-" + UUID.randomUUID())
                .build(), JWSAlgorithm.parse(config.signingAlgorithm()), "invalid-kid-" + UUID.randomUUID());
    }

    public String roleEscalationToken() {
        return JwtTamperer.tamperPayloadClaim(validToken(), "roles", List.of("ADMIN", "SUPER_ADMIN"));
    }

    public String scopeManipulationToken() {
        return JwtTamperer.tamperPayloadClaim(validToken(), "scope", "admin:* workout:* subscription:*");
    }

    public String largePayloadToken() {
        return JwtTamperer.largePayloadToken(validToken());
    }

    private JWTClaimsSet.Builder baseClaims() {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(config.issuer())
                .audience(config.audience())
                .subject("token-validation-user")
                .issueTime(Date.from(now.minusSeconds(5)))
                .notBeforeTime(Date.from(now.minusSeconds(5)))
                .expirationTime(Date.from(now.plusSeconds(900)))
                .jwtID("token-validation-" + UUID.randomUUID())
                .claim("scope", "workout:read subscription:read")
                .claim("roles", List.of("USER"));
    }

    private String signedToken(JWTClaimsSet claims) {
        return signedToken(claims, JWSAlgorithm.parse(config.signingAlgorithm()), "token-validation-kid");
    }

    private String signedToken(JWTClaimsSet claims, JWSAlgorithm algorithm, String kid) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(algorithm)
                            .type(JOSEObjectType.JWT)
                            .keyID(kid)
                            .build(),
                    claims);
            jwt.sign(signerFor(algorithm));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Unable to sign JWT for token validation test", e);
        }
    }

    private JWSSigner signerFor(JWSAlgorithm algorithm) throws JOSEException {
        if (JWSAlgorithm.Family.RSA.contains(algorithm)) {
            return new RSASSASigner(rsaKey);
        }
        if (JWSAlgorithm.Family.HMAC_SHA.contains(algorithm)) {
            return new MACSigner(hmacSecretFor(algorithm));
        }
        throw new IllegalArgumentException("Unsupported test signing algorithm: " + algorithm);
    }

    private byte[] hmacSecretFor(JWSAlgorithm algorithm) {
        if (JWSAlgorithm.HS256.equals(algorithm)) {
            return rsaKey.toPublicJWK().toJSONString().getBytes();
        }
        String configuredSecret = optionalProperty("token.validation.jwt.hs.secret");
        return (configuredSecret.isBlank() ? DEFAULT_HMAC_SECRET : configuredSecret).getBytes();
    }

    private String optionalProperty(String key) {
        String fromSystem = System.getProperty(key);
        if (fromSystem != null && !fromSystem.trim().isEmpty()) {
            return fromSystem.trim();
        }
        return ConfigLoader.getInstance().getProperty(key, "").trim();
    }

    private static RSAKey generateRsaKey() {
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            KeyPair keyPair = keyPairGenerator.generateKeyPair();
            return new RSAKey.Builder((java.security.interfaces.RSAPublicKey) keyPair.getPublic())
                    .privateKey((java.security.interfaces.RSAPrivateKey) keyPair.getPrivate())
                    .keyID("token-validation-local-kid")
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate local RSA key for JWT tests", e);
        }
    }
}
