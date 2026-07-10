package com.emergency.dispatch.service;

import com.emergency.dispatch.config.SupersetProperties;
import com.emergency.dispatch.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class SupersetGuestTokenService {

    private final SupersetProperties supersetProperties;
    private final ObjectMapper objectMapper;

    public String createGuestToken() {
        if (supersetProperties.getDashboardId() == null
                || supersetProperties.getDashboardId().isBlank()) {
            throw new BusinessException(
                    "Superset dashboard id is not configured",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }

        try {
            CookieManager cookieManager = new CookieManager();
            cookieManager.setCookiePolicy(CookiePolicy.ACCEPT_ALL);
            HttpClient client = HttpClient.newBuilder()
                    .cookieHandler(cookieManager)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            String baseUrl = trimTrailingSlash(supersetProperties.getUrl());
            String accessToken = login(client, baseUrl);
            String csrfToken = fetchCsrfToken(client, baseUrl, accessToken);
            return requestGuestToken(
                    client,
                    baseUrl,
                    accessToken,
                    csrfToken,
                    supersetProperties.getDashboardId());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(
                    "Failed to create Superset guest token: " + ex.getMessage(),
                    HttpStatus.BAD_GATEWAY);
        }
    }

    private String login(HttpClient client, String baseUrl) throws Exception {
        String body = objectMapper.writeValueAsString(
                new LoginRequest(
                        supersetProperties.getUsername(),
                        supersetProperties.getPassword(),
                        "db",
                        true));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/security/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = objectMapper.readTree(response.body());

        if (response.statusCode() >= 400 || json.path("access_token").isMissingNode()) {
            throw new BusinessException(
                    "Superset login failed. Check superset.username and superset.password.",
                    HttpStatus.BAD_GATEWAY);
        }

        return json.path("access_token").asText();
    }

    private String fetchCsrfToken(HttpClient client, String baseUrl, String accessToken)
            throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/security/csrf_token/"))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = objectMapper.readTree(response.body());

        if (response.statusCode() >= 400 || json.path("result").isMissingNode()) {
            throw new BusinessException(
                    "Failed to fetch Superset CSRF token",
                    HttpStatus.BAD_GATEWAY);
        }

        return json.path("result").asText();
    }

    private String requestGuestToken(
            HttpClient client,
            String baseUrl,
            String accessToken,
            String csrfToken,
            String dashboardId) throws Exception {
        String body = """
                {
                  "resources": [
                    { "type": "dashboard", "id": "%s" }
                  ],
                  "rls": [],
                  "user": {
                    "username": "embedded-viewer",
                    "first_name": "Embedded",
                    "last_name": "Viewer"
                  }
                }
                """.formatted(dashboardId);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/security/guest_token/"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + accessToken)
                .header("X-CSRFToken", csrfToken)
                .header("Referer", baseUrl + "/")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = objectMapper.readTree(response.body());

        if (response.statusCode() >= 400 || json.path("token").isMissingNode()) {
            String message = json.path("message").asText(
                    "Enable EMBEDDED_SUPERSET and embed this dashboard in Superset.");
            throw new BusinessException(
                    "Superset guest token failed: " + message,
                    HttpStatus.BAD_GATEWAY);
        }

        return json.path("token").asText();
    }

    private static String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private record LoginRequest(String username, String password, String provider, boolean refresh) {}
}
