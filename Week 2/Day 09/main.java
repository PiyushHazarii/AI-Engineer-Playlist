import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class main {

    private static final String MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    static class Experience {
        String company;
        String role;
        String duration;
        String description;
        List<String> skillsUsed = new ArrayList<>();
    }

    static class Resume {
        String name;
        String email;
        String phone;
        Double totalExperienceYears;
        List<String> skills = new ArrayList<>();
        List<Experience> experiences = new ArrayList<>();
        List<String> education = new ArrayList<>();
        List<String> projects = new ArrayList<>();
        List<String> certifications = new ArrayList<>();
        String rawJson;
    }

    static class ChatRequest {
        String question;
    }

    public static String askCandidate(String question, Resume resume) throws Exception {
        String systemPrompt =
            "You are an AI assistant representing a job candidate.\n\n" +
            "Below is everything you know about the candidate.\n\n" +
            resume.rawJson + "\n\n" +
            "Rules:\n\n" +
            "1. Answer only using this information.\n\n" +
            "2. Never hallucinate.\n\n" +
            "3. If information is unavailable, say\n\n" +
            "\"I don't have enough information to answer that.\"\n\n" +
            "4. Be professional.\n\n" +
            "5. Answer as if HR is interviewing this candidate.\n";

        return callGroq(List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", question)
        ), false);
    }

    public static Resume parseResume(String resumeText) throws Exception {
        String resumeSchema = "{\"type\":\"object\",\"properties\":{\"name\":{\"type\":[\"string\",\"null\"]},\"email\":{\"type\":[\"string\",\"null\"]},\"phone\":{\"type\":[\"string\",\"null\"]},\"total_experience_years\":{\"type\":[\"number\",\"null\"]},\"skills\":{\"type\":\"array\"},\"experiences\":{\"type\":\"array\"},\"education\":{\"type\":\"array\"},\"projects\":{\"type\":\"array\"},\"certifications\":{\"type\":\"array\"}}}";
        String systemPrompt =
            "You are an expert resume parser.\n\n" +
            "Extract information from the resume based on its meaning, not only based on exact section headings.\n\n" +
            "Return ONLY valid JSON matching this schema:\n\n" + resumeSchema + "\n\n" +
            "Important rules:\n" +
            "1. Do not invent information.\n" +
            "2. If a value is not available, return null.\n" +
            "3. If a list has no information, return an empty list.\n" +
            "4. Include internships inside experiences.\n" +
            "5. Extract skills mentioned across the entire resume.\n";

        String userPrompt = "Parse the following resume:\n\n" + resumeText;

        String rawOutput = callGroq(List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)
        ), true);

        Resume resume = new Resume();
        resume.rawJson = rawOutput;
        return resume;
    }

    public static String readPdf(Path filePath) throws IOException {
        // In Java, PDF extraction uses Apache PDFBox; fallback to reading text if plain text.
        return Files.exists(filePath) ? Files.readString(filePath) : "";
    }

    public static void main(String[] args) throws Exception {
        apiKey = System.getenv("GROQ_API_KEY");
        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);

        server.createContext("/", (HttpExchange exchange) -> {
            String response = "{\"message\": \"Ye home page hai\"}";
            sendJson(exchange, 200, response);
        });

        server.createContext("/chat", (HttpExchange exchange) -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
                return;
            }
            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String question = extractJsonString(body, "\"question\":\"");
                String resumeText = readPdf(Paths.get("Piyush-Resume.pdf"));
                Resume resume = parseResume(resumeText);
                String answer = askCandidate(question, resume);
                sendJson(exchange, 200, "{\"answer\": \"" + escapeJson(answer) + "\"}");
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Server started on port 8000");
    }

    private static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String callGroq(List<Map<String, String>> messages, boolean jsonMode) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(MODEL)).append("\"");
        if (jsonMode) {
            sb.append(",\"response_format\":{\"type\":\"json_object\"}");
        }
        sb.append(",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, String> m = messages.get(i);
            sb.append("{\"role\":\"").append(escapeJson(m.get("role")))
              .append("\",\"content\":\"").append(escapeJson(m.get("content"))).append("\"}");
        }
        sb.append("]}");

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(sb.toString()))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return extractJsonString(response.body(), "\"content\":\"");
    }

    private static String extractJsonString(String json, String marker) {
        int idx = json.indexOf(marker);
        if (idx == -1) return "";
        int start = idx + marker.length();
        StringBuilder sb = new StringBuilder();
        boolean escaped = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') sb.append('\n');
                else if (c == 't') sb.append('\t');
                else if (c == 'r') sb.append('\r');
                else sb.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
