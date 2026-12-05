package com.campusresolve.firebase;

import com.campusresolve.service.ValidationException;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Java 17 HttpClient-based REST client for Firebase Authentication (Email/Password).
 */
public class FirebaseAuthClient {
    private final HttpClient httpClient;
    private final String apiKey;

    public FirebaseAuthClient() {
        this(FirebaseConfig.API_KEY);
    }

    public FirebaseAuthClient(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(12))
                .build();
    }

    /**
     * Authenticates an existing user with Email and Password via Firebase Auth REST API.
     */
    public FirebaseSession signInWithEmailAndPassword(String email, String password) {
        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        payload.addProperty("password", password);
        payload.addProperty("returnSecureToken", true);

        String url = FirebaseConfig.AUTH_BASE_URL + "/accounts:signInWithPassword?key=" + apiKey;
        JsonObject response = postJson(url, payload);

        return new FirebaseSession(
                response.get("localId").getAsString(),
                response.get("email").getAsString(),
                response.get("idToken").getAsString(),
                response.get("refreshToken").getAsString(),
                response.get("expiresIn").getAsLong()
        );
    }

    /**
     * Creates a new Firebase Auth account with Email and Password.
     */
    public FirebaseSession signUpWithEmailAndPassword(String email, String password) {
        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        payload.addProperty("password", password);
        payload.addProperty("returnSecureToken", true);

        String url = FirebaseConfig.AUTH_BASE_URL + "/accounts:signUp?key=" + apiKey;
        JsonObject response = postJson(url, payload);

        return new FirebaseSession(
                response.get("localId").getAsString(),
                response.get("email").getAsString(),
                response.get("idToken").getAsString(),
                response.get("refreshToken").getAsString(),
                response.get("expiresIn").getAsLong()
        );
    }

    /**
     * Refreshes an expired ID token using the stored refresh token.
     */
    public void refreshSession(FirebaseSession session) {
        if (session == null || session.getRefreshToken() == null) {
            throw new ValidationException("No active Firebase session to refresh.");
        }
        String formBody = "grant_type=refresh_token&refresh_token=" + session.getRefreshToken();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(FirebaseConfig.TOKEN_REFRESH_URL + "?key=" + apiKey))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (response.statusCode() >= 400) {
                throw new ValidationException("Session refresh failed: " + extractError(json));
            }
            session.updateTokens(
                    json.get("id_token").getAsString(),
                    json.get("refresh_token").getAsString(),
                    json.get("expires_in").getAsLong()
            );
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Network error refreshing Firebase token", ex);
        }
    }

    private JsonObject postJson(String url, JsonObject payload) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (response.statusCode() >= 400) {
                throw new ValidationException(mapAuthError(extractError(json)));
            }
            return json;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ValidationException("Unable to reach Firebase Authentication: " + ex.getMessage());
        }
    }

    private String extractError(JsonObject json) {
        if (json.has("error") && json.getAsJsonObject("error").has("message")) {
            return json.getAsJsonObject("error").get("message").getAsString();
        }
        return "UNKNOWN_ERROR";
    }

    private String mapAuthError(String code) {
        if (code.contains("INVALID_LOGIN_CREDENTIALS") || code.contains("INVALID_PASSWORD")
                || code.contains("EMAIL_NOT_FOUND")) {
            return "Invalid email or password.";
        }
        if (code.contains("EMAIL_EXISTS")) {
            return "An account with this email already exists.";
        }
        if (code.contains("WEAK_PASSWORD")) {
            return "Password should be at least 6 characters.";
        }
        if (code.contains("INVALID_EMAIL")) {
            return "Please enter a valid email address.";
        }
        return "Authentication failed: " + code;
    }
}
