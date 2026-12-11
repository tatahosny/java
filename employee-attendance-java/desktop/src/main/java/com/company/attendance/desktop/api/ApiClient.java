package com.company.attendance.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Robust HTTP client handling all REST calls to the Spring Boot backend.
 */
public class ApiClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:8080/api";
    private static ApiClient instance;

    private String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ApiClient() {
        this(DEFAULT_BASE_URL);
    }

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) {
            instance = new ApiClient();
        }
        return instance;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    private HttpRequest.Builder createRequestBuilder(String endpoint) {
        String url = endpoint.startsWith("http") ? endpoint : baseUrl + (endpoint.startsWith("/") ? endpoint : "/" + endpoint);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");

        String token = AuthManager.getInstance().getAccessToken();
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    public <T> CompletableFuture<T> getAsync(String endpoint, TypeReference<T> typeRef) {
        HttpRequest request = createRequestBuilder(endpoint)
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> handleResponse(response, typeRef));
    }

    public <T> CompletableFuture<T> postAsync(String endpoint, Object body, TypeReference<T> typeRef) {
        try {
            String json = body != null ? objectMapper.writeValueAsString(body) : "";
            HttpRequest request = createRequestBuilder(endpoint)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> handleResponse(response, typeRef));
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public <T> CompletableFuture<T> putAsync(String endpoint, Object body, TypeReference<T> typeRef) {
        try {
            String json = body != null ? objectMapper.writeValueAsString(body) : "";
            HttpRequest request = createRequestBuilder(endpoint)
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> handleResponse(response, typeRef));
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public <T> CompletableFuture<T> deleteAsync(String endpoint, TypeReference<T> typeRef) {
        HttpRequest request = createRequestBuilder(endpoint)
                .DELETE()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> handleResponse(response, typeRef));
    }

    public CompletableFuture<byte[]> downloadBytesAsync(String endpoint) {
        HttpRequest request = createRequestBuilder(endpoint)
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
                .thenApply(response -> {
                    if (response.statusCode() >= 200 && response.statusCode() < 300) {
                        return response.body();
                    } else {
                        throw new RuntimeException("Download failed with status: " + response.statusCode());
                    }
                });
    }

    private <T> T handleResponse(HttpResponse<String> response, TypeReference<T> typeRef) {
        int code = response.statusCode();
        String body = response.body();

        if (code >= 200 && code < 300) {
            try {
                if (typeRef == null) {
                    return null;
                }
                return objectMapper.readValue(body, typeRef);
            } catch (Exception e) {
                throw new RuntimeException("Failed to parse JSON response: " + e.getMessage(), e);
            }
        } else {
            String message = "Server responded with status " + code;
            try {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("message")) {
                    message = root.get("message").asText();
                } else if (root.has("error")) {
                    message = root.get("error").asText();
                }
            } catch (Exception ignored) {
            }
            throw new RuntimeException(message);
        }
    }
}
