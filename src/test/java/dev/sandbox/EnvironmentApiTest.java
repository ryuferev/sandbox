package dev.sandbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnvironmentApiTest {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();
    private Sandbox server;
    private URI root;

    @BeforeEach
    void start() throws IOException {
        server = new Sandbox(0);
        server.start();
        root = URI.create("http://127.0.0.1:" + server.port());
    }

    @AfterEach
    void stop() {
        server.close();
        client.close();
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(root.resolve(path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void createReturnsAStatusLocation() throws Exception {
        var response = send("POST", "/environments", "{\"name\":\"preview\"}");
        assertEquals(202, response.statusCode());
        var environment = json.readTree(response.body());
        assertEquals("PROVISIONING", environment.get("status").asText());
        var path = response.headers().firstValue("Location").orElseThrow();
        assertEquals("/environments/" + environment.get("id").asText(), path);
        var current = send("GET", path, "");
        assertEquals(200, current.statusCode());
        assertEquals("preview", json.readTree(current.body()).get("name").asText());
    }

    @Test
    void deletionIsIdempotentAndLeavesAStatusRecord() throws Exception {
        var created = send("POST", "/environments", "{\"name\":\"preview\"}");
        var path = created.headers().firstValue("Location").orElseThrow();
        assertEquals(204, send("DELETE", path, "").statusCode());
        assertEquals(204, send("DELETE", path, "").statusCode());
        var current = json.readTree(send("GET", path, "").body());
        assertEquals("DELETED", current.get("status").asText());
    }

    @Test
    void unknownResourcesAndInvalidRequests() throws Exception {
        assertEquals(404, send("GET", "/environments/" + UUID.randomUUID(), "").statusCode());
        assertEquals(400, send("POST", "/environments", "{}").statusCode());
        assertEquals(400, send("POST", "/environments", "{").statusCode());
        assertEquals(405, send("GET", "/environments", "").statusCode());
    }
}
