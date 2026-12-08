import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class Pydantic_Json {

    // structure it
    static class Ticket {
        String name;
        String email;
        String issue;

        Ticket(String name, String email, String issue) {
            this.name = name;
            this.email = email;
            this.issue = issue;
        }
    }

    public static void main(String[] args) throws Exception {
        String myApiKey = System.getenv("GROQ_API_KEY");
        if (myApiKey == null || myApiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String model = "openai/gpt-oss-20b";
        String role = "user";

        String schema = "{\"type\":\"object\",\"properties\":{\"name\":{\"type\":\"string\"},\"email\":{\"type\":\"string\"},\"issue\":{\"type\":\"string\"}},\"required\":[\"name\",\"email\",\"issue\"]}";

        String systemPrompt =
            "Extract the personal information from the ticket strictly based on this schema and give a json output.\n" +
            schema;

        Map<String, String> messageSystem = Map.of(
            "role", "system",
            "content", systemPrompt
        );

        String text = "Hello My name is Pratyush. Yesterday I broke up with my girlfriend sheetal I have an iphone which is not working at all. My address is delhi. My email is abc@gmail.com. My contact number is 82134";
        String prompt =
            "This is a customer ticket. Please extract the personal information from this.\n" +
            text;

        // message me role and content
        Map<String, String> message = Map.of(
            "role", role,
            "content", prompt
        );

        List<Map<String, String>> messages = List.of(messageSystem, message);

        String requestBody = buildChatRequestJson(model, messages);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + myApiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String answer = extractJsonString(response.body(), "\"content\":\"");

        // This answer is a string which contains json. We will read it and put it into Ticket class.
        System.out.println(answer);
        System.out.println(answer.getClass().getSimpleName());

        // isko padhte kaise hai
        String rawJson = answer;
        Ticket ticket = new Ticket(
            extractJsonString(rawJson, "\"name\":\""),
            extractJsonString(rawJson, "\"email\":\""),
            extractJsonString(rawJson, "\"issue\":\"")
        );

        // inko pass kr sakte hai aage!
        System.out.println(ticket.name);
        System.out.println(ticket.email);
        System.out.println(ticket.issue);

        // Homework
        // take resume in pdf or word
        // have hr give you a list of things like skill, experience, projects
        // extract these from resume
        // match against the hr list
        // generate a percentage of matching or not
    }

    private static String buildChatRequestJson(String model, List<Map<String, String>> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(model))
          .append("\",\"response_format\":{\"type\":\"json_object\"}")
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
