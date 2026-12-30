package com.souvaniksaha.banking.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthServiceApplicationTests {
    @LocalServerPort
    int port;
    @Autowired
    ObjectMapper objectMapper;
    @Test
    void exposesAuthDocumentationAndKeepsOtherRoutesProtected() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> docs = client.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("/api/v1/auth/login"));
        assertTrue(docs.body().contains("/api/v1/auth/register"));
        assertTrue(docs.body().contains("\"bearerAuth\""));

        HttpResponse<String> ui = client.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/swagger-ui/index.html")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, ui.statusCode());

        HttpResponse<String> protectedRoute = client.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/not-public")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, protectedRoute.statusCode());
    }

    @Test
    void reportsInvalidCredentialsAndDuplicateRegistration() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String credentials = "{\"email\":\"test@example.test\",\"password\":\"test-password\"}";
        HttpRequest login = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(credentials)).build();
        assertEquals(401, client.send(login, HttpResponse.BodyHandlers.ofString()).statusCode());

        HttpRequest register = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(credentials)).build();
        assertEquals(201, client.send(register, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(409, client.send(register, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void rotatesRefreshTokensRevokesFamilyOnReuseAndLogoutIsIdempotent() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String body = "{\"email\":\"Rotate.User@Example.test\",\"password\":\"test-password\"}";
        HttpResponse<String> registered = post(client, "/api/v1/auth/register", body);
        assertEquals(201, registered.statusCode());
        String firstRefresh = objectMapper.readTree(registered.body()).get("refreshToken").asString();
        String firstAccess = objectMapper.readTree(registered.body()).get("accessToken").asString();

        assertEquals(200, post(client, "/api/v1/auth/login",
                "{\"email\":\"rotate.user@example.test\",\"password\":\"test-password\"}").statusCode());

        HttpResponse<String> rotated = post(client, "/api/v1/auth/refresh", refreshBody(firstRefresh));
        assertEquals(200, rotated.statusCode());
        String secondRefresh = objectMapper.readTree(rotated.body()).get("refreshToken").asString();
        assertNotEquals(firstRefresh, secondRefresh);

        assertEquals(401, post(client, "/api/v1/auth/refresh", refreshBody(firstRefresh)).statusCode());
        assertEquals(401, post(client, "/api/v1/auth/refresh", refreshBody(secondRefresh)).statusCode());
        assertEquals(401, post(client, "/api/v1/auth/refresh", refreshBody(firstAccess)).statusCode());

        assertEquals(204, post(client, "/api/v1/auth/logout", refreshBody("not-a-token")).statusCode());
        assertEquals(204, post(client, "/api/v1/auth/logout", refreshBody("not-a-token")).statusCode());
    }

    @Test
    void logoutRevokesTheRefreshTokenFamily() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> registered = post(client, "/api/v1/auth/register",
                "{\"email\":\"logout.user@example.test\",\"password\":\"test-password\"}");
        String refresh = objectMapper.readTree(registered.body()).get("refreshToken").asString();

        assertEquals(204, post(client, "/api/v1/auth/logout", refreshBody(refresh)).statusCode());
        assertEquals(401, post(client, "/api/v1/auth/refresh", refreshBody(refresh)).statusCode());
    }

    private HttpResponse<String> post(HttpClient client, String path, String json) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String refreshBody(String refreshToken) {
        return "{\"refreshToken\":\"" + refreshToken + "\"}";
    }

    private HttpResponse<String> get(HttpClient client, String url, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
