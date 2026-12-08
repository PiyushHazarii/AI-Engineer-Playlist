import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Chunks {

    public static void main(String[] args) throws Exception {
        String myApiKey = System.getenv("GROQ_API_KEY");
        if (myApiKey == null || myApiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String model = "openai/gpt-oss-120b";
        String prompt = "Explain how internet works.";

        String requestBody = "{\"model\":\"" + model + "\",\"stream\":true,\"messages\":[{\"role\":\"user\",\"content\":\"" + prompt + "\"}]}";

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + myApiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        HttpResponse<java.io.InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ") && !line.equals("data: [DONE]")) {
                    String json = line.substring(6);
                    String content = extractDeltaContent(json);
                    if (content != null && !content.isEmpty()) {
                        System.out.print(content);
                        System.out.flush();
                    }
                }
            }
        }

        // System.out.flush() tells Java to flush that buffer immediately.
        // This helps display each incoming chunk without unnecessary buffering.
        // It makes the streaming experience feel more real-time.
    }

    private static String extractDeltaContent(String json) {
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
}
