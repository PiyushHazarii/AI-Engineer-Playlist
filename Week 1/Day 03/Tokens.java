import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

public class Tokens {

    public static void main(String[] args) throws Exception {
        Path projectRoot = Paths.get("").toAbsolutePath().getParent().getParent();
        String apiKey = loadEnvValue(projectRoot.resolve(".env"), "GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getenv("GROQ_API_KEY");
        }

        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException(
                "GROQ_API_KEY was not found. Add it to " + projectRoot.resolve(".env")
            );
        }

        String model = "openai/gpt-oss-20b";
        List<String> prompts = List.of(
            "Hii?",
            "What is Java?",
            "What is Spring Boot?",
            "What is Python?",
            "What is REST API?"
        );

        String role = "user";
        HttpClient client = HttpClient.newHttpClient();

        for (String prompt : prompts) {
            Map<String, String> message = Map.of(
                "role", role,
                "content", prompt
            );
            List<Map<String, String>> messages = List.of(message);

            String requestBody = buildChatRequestJson(model, messages, 100);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();

            String promptTokens = extractJsonValue(body, "\"prompt_tokens\":");
            String completionTokens = extractJsonValue(body, "\"completion_tokens\":");
            String totalTokens = extractJsonValue(body, "\"total_tokens\":");
            String finishReason = extractJsonString(body, "\"finish_reason\":\"");
            String answer = extractJsonString(body, "\"content\":\"");

            System.out.println(
                "Prompt: " + prompt + " --> Your tokens: " + promptTokens +
                " Completion tokens: " + completionTokens +
                " Total tokens: " + totalTokens +
                " Finish reason: " + finishReason
            );
            System.out.println("Answer: " + answer + "\n");
        }

        // Finish reason "stop" aayega agar wo max token ke andar stop word aa jaye ya fir wo max token ke andar hi complete ho jaye.
        // Agar wo max token ke andar complete nahi hota hai to finish reason hamesha "length" aayega.
    }

    private static String loadEnvValue(Path envPath, String key) throws IOException {
        if (!Files.exists(envPath)) return null;
        for (String line : Files.readAllLines(envPath)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int idx = trimmed.indexOf('=');
            if (idx > 0 && trimmed.substring(0, idx).trim().equals(key)) {
                String value = trimmed.substring(idx + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                return value;
            }
        }
        return null;
    }

    private static String buildChatRequestJson(String model, List<Map<String, String>> messages, int maxTokens) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(model))
          .append("\",\"max_tokens\":").append(maxTokens)
          .append(",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, String> m = messages.get(i);
            sb.append("{\"role\":\"").append(escapeJson(m.get("role")))
              .append("\",\"content\":\"").append(escapeJson(m.get("content"))).append("\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String extractJsonValue(String json, String marker) {
        int idx = json.indexOf(marker);
        if (idx == -1) return "";
        int start = idx + marker.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.')) {
            end++;
        }
        return json.substring(start, end);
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
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
