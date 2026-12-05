package com.campusresolve.firebase;

import java.time.Instant;

/**
 * Stores the active Firebase Authentication session tokens for the logged-in user.
 */
public class FirebaseSession {
    private String uid;
    private String email;
    private String idToken;
    private String refreshToken;
    private Instant expiresAt;

    public FirebaseSession(String uid, String email, String idToken, String refreshToken, long expiresInSeconds) {
        this.uid = uid;
        this.email = email;
        this.idToken = idToken;
        this.refreshToken = refreshToken;
        this.expiresAt = Instant.now().plusSeconds(Math.max(60, expiresInSeconds - 60));
    }

    public String getUid() {
        return uid;
    }

    public String getEmail() {
        return email;
    }

    public String getIdToken() {
        return idToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public boolean isExpired() {
        return expiresAt == null || Instant.now().isAfter(expiresAt);
    }

    public void updateTokens(String newIdToken, String newRefreshToken, long expiresInSeconds) {
        this.idToken = newIdToken;
        this.refreshToken = newRefreshToken;
        this.expiresAt = Instant.now().plusSeconds(Math.max(60, expiresInSeconds - 60));
    }
}
