package com.course.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

final class ApiTestClient {

    private static final ObjectMapper JSON = new ObjectMapper();
    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies)
        .connectTimeout(Duration.ofSeconds(5)).build();
    private final String base;
    private String token;

    ApiTestClient(int port) {
        base = "http://127.0.0.1:" + port + "/api";
    }

    record Reply(int status, JsonNode body) {

        JsonNode expect(int expected) {
            assertThat(status).as("API HTTP status for %s", body).isEqualTo(expected);
            assertThat(body.path("code").asInt()).isEqualTo(expected);
            return body.path("data");
        }

        void error(int expected, String code) {
            expect(expected);
            assertThat(body.path("error").asText()).isEqualTo(code);
            assertThat(body.path("data").isNull()).isTrue();
        }
    }

    Reply get(String path) throws Exception {
        return request("GET", path, null, false);
    }

    Reply send(String method, String path, Object body) throws Exception {
        return request(method, path, body, true);
    }

    Reply request(String method, String path, Object body, boolean csrf) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + path))
            .timeout(Duration.ofSeconds(18)).header("Accept", "application/json");
        if (csrf && token != null) request.header("X-CSRF-TOKEN", token);
        if (body != null) request.header("Content-Type", "application/json");
        var response = client.send(request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
            HttpResponse.BodyHandlers.ofString());
        return new Reply(response.statusCode(), JSON.readTree(response.body()));
    }

    String csrf() throws Exception {
        var data = get("/auth/csrf").expect(200);
        assertThat(data.path("headerName").asText()).isEqualTo("X-CSRF-TOKEN");
        token = data.path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    JsonNode login(String username, String password) throws Exception {
        csrf();
        var user = send("POST", "/auth/login", credentials(username, password)).expect(200);
        csrf();
        return user;
    }

    String sessionId() {
        return cookies.getCookieStore().getCookies().stream()
            .filter(cookie -> cookie.getName().equals("JSESSIONID")).findFirst().orElseThrow().getValue();
    }

    static Map<String, String> credentials(String username, String password) {
        return Map.of("username", username, "password", password);
    }
}
