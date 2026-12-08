import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class rag_1st_iteration {

    private static final String MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    // step 1
    private static final Map<String, String> KNOWLEDGE_BASE = Map.of(
        "age", " The age of pratyush is 25 years",
        "net worth", "The net worth of pratyush is 2000"
    );

    // step 2 retrieval
    public static String retrieveInfo(String question) {
        question = question.toLowerCase();
        if (question.contains("age")) {
            return KNOWLEDGE_BASE.get("age");
        } else if (question.contains("net worth")) {
            return KNOWLEDGE_BASE.get("net worth");
        } else {
            return null;
        }
    }

    public static String askLlm(String question) throws Exception {
        String context = retrieveInfo(question);

        String sysPrompt = "answer in one line only. Answer only based on this context. do not hallucinate. Context: " + context;
        List<Map<String, String>> messages = List.of(
            Map.of("role", "system", "content", sysPrompt),
            Map.of("role", "user", "content", question)
        );

        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(MODEL)).append("\",\"messages\":[");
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

    public static void main(String[] args) throws Exception {
        apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String question = "what is pratyush's age?";
        // This will hallucinate because the context is not provided. The model will try to answer based on its training data.
        // which will exactly match the word by word. if the word is not present in the context, it will hallucinate.
        // this is the problem with rag 1st iteration. The model will try to answer based on its training data, which will exactly match the word by word. if the word is not present in the context, it will hallucinate.
        System.out.println(askLlm(question));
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
