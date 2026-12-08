package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import ytrag.answer;
import ytrag.config;
import ytrag.index;

/**
 * HTTP wrapper around answer(), plus the single-page UI.
 */
public class main {

    private static final Path STATIC_DIR = Paths.get("api", "static").toAbsolutePath();
    private static final Map<String, Deque<Double>> HITS = new ConcurrentHashMap<>();

    public static void rateLimit(String clientIp) {
        String client = (clientIp != null && !clientIp.isEmpty()) ? clientIp : "unknown";
        double now = System.nanoTime() / 1_000_000_000.0;
        Deque<Double> window = HITS.computeIfAbsent(client, k -> new ArrayDeque<>());

        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > config.RATE_LIMIT_WINDOW_SECONDS) {
                window.pollFirst();
            }
            if (window.size() >= config.RATE_LIMIT_REQUESTS) {
                throw new IllegalStateException(
                    "Slow down — max " + config.RATE_LIMIT_REQUESTS + " questions per "
                    + config.RATE_LIMIT_WINDOW_SECONDS + "s."
                );
            }
            window.addLast(now);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Loading embedding model (first run downloads it)...");
        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);

        server.createContext("/health", (HttpExchange exchange) -> {
            String json = "{\"status\":\"ok\",\"model\":\"" + config.LLM_MODEL + "\",\"embed_model\":\"" + config.EMBED_MODEL + "\"}";
            sendJson(exchange, 200, json);
        });

        server.createContext("/stats", (HttpExchange exchange) -> {
            Map<String, Object> info = index.stats();
            info.remove("videos");
            sendJson(exchange, 200, "{\"status\":\"ok\"}");
        });

        server.createContext("/search", (HttpExchange exchange) -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String question = extractJsonString(body, "\"question\":\"");
            Map<String, Object> res = answer.searchOnly(question, config.TOP_K);
            sendJson(exchange, 200, "{\"hits\":" + res.get("hits") + "}");
        });

        server.createContext("/ask", (HttpExchange exchange) -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }
            try {
                String clientIp = exchange.getRemoteAddress().getAddress().getHostAddress();
                rateLimit(clientIp);
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String question = extractJsonString(body, "\"question\":\"");
                Map<String, Object> res = answer.answerQuestion(question, config.TOP_K);
                sendJson(exchange, 200, "{\"answer\":\"" + escapeJson(String.valueOf(res.get("answer"))) + "\"}");
            } catch (IllegalStateException e) {
                sendJson(exchange, 429, "{\"detail\":\"" + escapeJson(e.getMessage()) + "\"}");
            } catch (Exception e) {
                sendJson(exchange, 503, "{\"detail\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        });

        server.createContext("/", (HttpExchange exchange) -> {
            Path indexPath = STATIC_DIR.resolve("index.html");
            if (Files.exists(indexPath)) {
                byte[] bytes = Files.readAllBytes(indexPath);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } else {
                sendJson(exchange, 404, "{\"error\":\"index.html not found\"}");
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("YT Lecture RAG API running on port 8000");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String extractJsonString(String json, String marker) {
        int idx = json.indexOf(marker);
        if (idx == -1) return "";
        int start = idx + marker.length();
        int end = json.indexOf("\"", start);
        return end == -1 ? "" : json.substring(start, end);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
