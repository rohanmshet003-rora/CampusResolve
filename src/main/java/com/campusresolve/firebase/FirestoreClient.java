package com.campusresolve.firebase;

import com.campusresolve.service.ValidationException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * REST API client for Cloud Firestore CRUD operations authenticated with a Firebase ID token.
 */
public class FirestoreClient {
    private final HttpClient httpClient;
    private final String baseUrl;

    public FirestoreClient() {
        this(FirebaseConfig.FIRESTORE_BASE_URL);
    }

    public FirestoreClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public Optional<Map<String, Object>> getDocument(String documentPath, String idToken) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/" + documentPath))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + idToken)
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return Optional.empty();
            }
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (response.statusCode() >= 400) {
                throw new ValidationException("Firestore read error: " + extractError(json));
            }
            return Optional.of(FirestoreValueMapper.fromFirestoreDocument(json));
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ValidationException("Network error reading Firestore: " + ex.getMessage());
        }
    }

    public Map<String, Object> createDocument(String collectionPath, String documentId,
                                              Map<String, Object> fields, String idToken) {
        String url = baseUrl + "/" + collectionPath;
        if (documentId != null && !documentId.isBlank()) {
            url += "?documentId=" + URLEncoder.encode(documentId, StandardCharsets.UTF_8);
        }
        JsonObject body = FirestoreValueMapper.toFirestoreDocument(fields);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        return executeAndParse(request);
    }

    public Map<String, Object> patchDocument(String documentPath, Map<String, Object> fields,
                                             List<String> updateMaskFields, String idToken) {
        StringBuilder url = new StringBuilder(baseUrl + "/" + documentPath);
        if (updateMaskFields != null && !updateMaskFields.isEmpty()) {
            String query = updateMaskFields.stream()
                    .map(f -> "updateMask.fieldPaths=" + URLEncoder.encode(f, StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            url.append("?").append(query);
        }
        JsonObject body = FirestoreValueMapper.toFirestoreDocument(fields);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        return executeAndParse(request);
    }

    public List<Map<String, Object>> listDocuments(String collectionPath, String idToken) {
        List<Map<String, Object>> results = new ArrayList<>();
        String pageToken = null;

        do {
            String url = baseUrl + "/" + collectionPath + "?pageSize=100";
            if (pageToken != null) {
                url += "&pageToken=" + URLEncoder.encode(pageToken, StandardCharsets.UTF_8);
            }
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + idToken)
                    .GET()
                    .build();
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                if (response.statusCode() >= 400) {
                    throw new ValidationException("Firestore list error: " + extractError(json));
                }
                if (json.has("documents")) {
                    for (JsonElement el : json.getAsJsonArray("documents")) {
                        results.add(FirestoreValueMapper.fromFirestoreDocument(el.getAsJsonObject()));
                    }
                }
                pageToken = json.has("nextPageToken") ? json.get("nextPageToken").getAsString() : null;
            } catch (IOException | InterruptedException ex) {
                if (ex instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new ValidationException("Network error listing Firestore documents: " + ex.getMessage());
            }
        } while (pageToken != null);

        return results;
    }

    public void deleteDocument(String documentPath, String idToken) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/" + documentPath))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + idToken)
                .DELETE()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400 && response.statusCode() != 404) {
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                throw new ValidationException("Firestore delete error: " + extractError(json));
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ValidationException("Network error deleting Firestore document: " + ex.getMessage());
        }
    }

    private Map<String, Object> executeAndParse(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (response.statusCode() >= 400) {
                throw new ValidationException("Firestore error: " + extractError(json));
            }
            return FirestoreValueMapper.fromFirestoreDocument(json);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ValidationException("Network error writing to Firestore: " + ex.getMessage());
        }
    }

    private String extractError(JsonObject json) {
        if (json.has("error") && json.getAsJsonObject("error").has("message")) {
            return json.getAsJsonObject("error").get("message").getAsString();
        }
        return json.toString();
    }
}
