package com.Travel.util;

import com.Travel.config.AppConfig;
import com.Travel.exception.AuthenticationException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Verifies Google Sign-In ID tokens server-side using Google's {@code tokeninfo} endpoint,
 * checking audience ({@code aud}), expiration ({@code exp}), and verified email claims.
 */
public class GoogleTokenVerifier {

    private static final String TOKEN_INFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";
    private static final String PLACEHOLDER_CLIENT_ID = "your_google_client_id.apps.googleusercontent.com";

    private final HttpClient httpClient;

    /**
     * Creates a {@link GoogleTokenVerifier} with a default {@link HttpClient}.
     */
    public GoogleTokenVerifier() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    /**
     * Creates a {@link GoogleTokenVerifier} with an injected {@link HttpClient} (for testing).
     *
     * @param httpClient HTTP client instance
     */
    public GoogleTokenVerifier(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * Verifies a Google ID token against Google's tokeninfo endpoint and checks
     * audience, expiration, and email verification claims.
     *
     * @param idToken raw Google ID token JWT string
     * @return verified Google user profile claims
     * @throws AuthenticationException if the token is missing, invalid, expired,
     *                                 or issued for a different client ID
     */
    public GoogleUserInfo verify(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new AuthenticationException("Google ID token is required.");
        }

        String expectedClientId = AppConfig.getGoogleClientId();
        if (expectedClientId == null || expectedClientId.isBlank()
                || PLACEHOLDER_CLIENT_ID.equals(expectedClientId)) {
            throw new AuthenticationException("Google Sign-In is not configured on the server.");
        }

        String encodedToken = URLEncoder.encode(idToken.trim(), StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TOKEN_INFO_URL + encodedToken))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new AuthenticationException("Invalid Google ID token.");
            }

            Map<String, Object> claims = parseClaims(response.body());
            String audience = stringClaim(claims, "aud");
            if (!expectedClientId.equals(audience)) {
                throw new AuthenticationException("Google ID token audience mismatch.");
            }

            long expEpochSeconds = parseExp(stringClaim(claims, "exp"));
            if (expEpochSeconds <= Instant.now().getEpochSecond()) {
                throw new AuthenticationException("Google ID token has expired.");
            }

            String email = stringClaim(claims, "email");
            String emailVerified = stringClaim(claims, "email_verified");
            if (email == null || email.isBlank() || !"true".equalsIgnoreCase(emailVerified)) {
                throw new AuthenticationException("Google account email is not verified.");
            }

            String name = stringClaim(claims, "name");
            if (name == null || name.isBlank()) {
                name = "Google User";
            }
            return new GoogleUserInfo(email.trim(), name.trim());
        } catch (IOException e) {
            throw new AuthenticationException("Unable to verify Google ID token right now.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthenticationException("Google token verification was interrupted.");
        }
    }

    private Map<String, Object> parseClaims(String body) {
        try {
            return JsonUtil.parseObject(body);
        } catch (IllegalArgumentException e) {
            throw new AuthenticationException("Invalid response from Google token verification.");
        }
    }

    private String stringClaim(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        return value != null ? value.toString().trim() : null;
    }

    private long parseExp(String expValue) {
        if (expValue == null || expValue.isBlank()) {
            throw new AuthenticationException("Google ID token missing expiration claim.");
        }
        try {
            return Long.parseLong(expValue);
        } catch (NumberFormatException e) {
            throw new AuthenticationException("Google ID token has invalid expiration claim.");
        }
    }

    /**
     * Verified identity details extracted from a Google ID token.
     *
     * @param email verified Google account email
     * @param name  Google profile display name
     */
    public record GoogleUserInfo(String email, String name) {
    }
}
