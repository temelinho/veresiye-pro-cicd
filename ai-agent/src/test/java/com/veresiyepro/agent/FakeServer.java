package com.veresiyepro.agent;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** Sırayla verilen yanıtları dönen ve gelen istekleri saklayan yerel HTTP sunucusu. */
final class FakeServer implements AutoCloseable {

    record Request(String method, String path, String authorization, String body) {
    }

    private record Response(int status, String body) {
    }

    final List<Request> requests = new ArrayList<>();
    private final Deque<Response> responses = new ArrayDeque<>();
    private final HttpServer server;

    FakeServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new Request(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            // Son yanıt yinelenir
            Response response = responses.size() > 1 ? responses.poll() : responses.peek();
            byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("retry-after", "0");
            exchange.sendResponseHeaders(response.status(), body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    FakeServer reply(int status, String body) {
        responses.add(new Response(status, body));
        return this;
    }

    /** LLM'in, içeriği verilen metin olan başarılı yanıtı. */
    FakeServer answer(String content) throws IOException {
        return reply(200, Scenario.JSON.writeValueAsString(Map.of("choices",
                List.of(Map.of("finish_reason", "stop", "message", Map.of("content", content))))));
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    LlmClient llm() {
        return new LlmClient(url() + "/v1", "test-modeli", "test-anahtari");
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
