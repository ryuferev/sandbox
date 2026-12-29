package dev.sandbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
    void acceptsLeaseBoundariesAndHidesProviderTokens() throws Exception {
        var response = send("POST", "/environments", "{\"name\":\"test-1\",\"ttlMinutes\":1440}");
        assertEquals(202, response.statusCode());
        var body = json.readTree(response.body());
        var start = Instant.parse(body.get("createdAt").asText());
        var end = Instant.parse(body.get("expiresAt").asText());
        assertEquals(Duration.ofDays(1), Duration.between(start, end));
        assertFalse(body.has("allocationToken"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "null", "[]", "{\"name\":2}", "{\"name\":\"Bad name\"}",
            "{\"name\":\"a\",\"ttlMinutes\":0}", "{\"name\":\"a\",\"ttlMinutes\":1441}",
            "{\"name\":\"a\",\"ttlMinutes\":1.5}", "{\"name\":\"a\",\"extra\":1}",
            "{\"name\":\"a\",\"name\":\"b\"}", "{\"name\":\"a\"} {}"
    })
    void rejectsInvalidInput(String body) throws Exception {
        assertEquals(400, send("POST", "/environments", body).statusCode());
    }

    @Test
    void rejectsLargeBodiesAndInvalidPaths() throws Exception {
        assertEquals(413, send("POST", "/environments", "x".repeat(4097)).statusCode());
        assertEquals(400, send("GET", "/environments/1-1-1-1-1", "").statusCode());
        assertEquals(404, send("GET", "/health-check", "").statusCode());
        assertEquals(405, send("POST", "/health", "").statusCode());
    }

    @Test
    void metricsExposeLifecycleAndProviderCounts() throws Exception {
        var initial = json.readTree(send("GET", "/metrics", "").body());
        assertEquals(0, initial.get("activeAllocations").asInt());
        var created = send("POST", "/environments", "{\"name\":\"preview\"}");
        send("DELETE", created.headers().firstValue("Location").orElseThrow(), "");
        var current = json.readTree(send("GET", "/metrics", "").body());
        assertEquals(1, current.get("environments").get("DELETED").asInt());
        assertEquals(0, current.get("environments").get("READY").asInt());
    }

    @Test
    void unknownResourcesAndInvalidRequests() throws Exception {
        assertEquals(404, send("GET", "/environments/" + UUID.randomUUID(), "").statusCode());
        assertEquals(400, send("POST", "/environments", "{}").statusCode());
        assertEquals(400, send("POST", "/environments", "{").statusCode());
        assertEquals(405, send("GET", "/environments", "").statusCode());
    }
}
