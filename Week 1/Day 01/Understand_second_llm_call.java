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

public class Understand_second_llm_call {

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
        List<String> questions = List.of(
            "What is Padho with Pratyush?",
            "What subjects does it teach?",
            "Who is it for?"
        );

        StringBuilder promptBuilder = new StringBuilder("Answer each question separately:\n");
        for (int i = 0; i < questions.size(); i++) {
            promptBuilder.append(i + 1).append(". ").append(questions.get(i));
            if (i < questions.size() - 1) {
                promptBuilder.append("\n");
            }
        }
        String prompt = promptBuilder.toString();

        List<Map<String, String>> messages = List.of(
            Map.of("role", "user", "content", prompt)
        );

        String requestBody = buildChatRequestJson(model, messages);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String answer = extractFirstChoiceContent(response.body());

        System.out.println((answer != null && !answer.isEmpty()) ? answer : "The model returned an empty response.");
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

    private static String buildChatRequestJson(String model, List<Map<String, String>> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(model)).append("\",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, String> m = messages.get(i);
            sb.append("{\"role\":\"").append(escapeJson(m.get("role")))
              .append("\",\"content\":\"").append(escapeJson(m.get("content"))).append("\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String extractFirstChoiceContent(String json) {
        String marker = "\"content\":\"";
        int idx = json.indexOf(marker);
        if (idx == -1) return null;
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
