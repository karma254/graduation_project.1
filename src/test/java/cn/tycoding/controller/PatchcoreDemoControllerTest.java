package cn.tycoding.controller;

import cn.tycoding.entity.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.StreamUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatchcoreDemoControllerTest {

    @Test
    void proxiesModelDecisionWithoutTreatingTheScoreAsAProbability() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/predict", exchange -> {
            byte[] request = StreamUtils.copyToByteArray(exchange.getRequestBody());
            assertTrue(request.length > 0);
            byte[] response = "{\"isAnomaly\":true,\"anomalyScore\":14.2,\"threshold\":13.8,\"category\":\"metal_nut\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            PatchcoreDemoController controller = new PatchcoreDemoController(
                    new ObjectMapper(), "http://127.0.0.1:" + server.getAddress().getPort());
            MockMultipartFile file = new MockMultipartFile("file", "nut.png", "image/png", new byte[] {1, 2, 3});
            ResponseEntity<Result> response = controller.detect(file);
            assertEquals(200, response.getStatusCodeValue());
            assertEquals(1, response.getBody().getCode());
            assertEquals(14.2, ((Number) ((java.util.Map<?, ?>) response.getBody().getData()).get("anomalyScore")).doubleValue());
        } finally {
            server.stop(0);
        }
    }
}
