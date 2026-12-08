import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * SINGLE AGENT: one LLM, two tools, max 5 attempts
 */
public class single_agent {

    private static final String SYSTEM_PROMPT =
        "You are a research assistant with two tools.\n\n" +
        "Rules:\n" +
        "1. Use web_search for facts you are not sure about. Search each fact ONCE; take the first\n" +
        "   reasonable number you find and do not re-verify it.\n" +
        "2. Use calculate for EVERY piece of arithmetic. Never do maths in your head.\n" +
        "3. You only get 5 turns, so call several tools at once when they don't depend on each other.\n" +
        "4. When you have everything, give a short final answer with the numbers and source URLs.";

    private static final int MAX_ATTEMPTS = 5;
    private static final HttpClient client = HttpClient.newHttpClient();

    public static String askLlm(String question, String systemPrompt, String label) throws Exception {
        String apiKey = System.getenv("GROQ_API_KEY");
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            System.out.println("  [" + label + "] attempt " + attempt);
            String body = "{\"model\":\"" + tools.MODEL + "\",\"messages\":[" +
                "{\"role\":\"system\",\"content\":\"" + escapeJson(systemPrompt) + "\"}," +
                "{\"role\":\"user\",\"content\":\"" + escapeJson(question) + "\"}" +
                "]}";

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                return resp.body();
            }
        }
        return "Failed after " + MAX_ATTEMPTS + " attempts.";
    }

    public static void main(String[] args) throws Exception {
        String ans = askLlm("What is 2 + 2?", SYSTEM_PROMPT, "agent");
        System.out.println(ans);
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
