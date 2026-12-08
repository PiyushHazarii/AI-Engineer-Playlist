import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

public class Prompt_Chaining {

    private static final String MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    private static final String JD = """
        We are hiring a Backend Python Developer.

        Requirements:
        - Strong Python
        - FastAPI or Django
        - PostgreSQL
        - Docker
        - AWS
        - REST APIs
        - 2+ years of experience
        """;

    private static final String RESUME = """
        Name: Rahul Sharma

        Experience:
        3 years as a Software Developer.

        Skills:
        Python, FastAPI, MySQL, Docker,
        REST APIs, Git

        Projects:
        Built a food delivery backend using
        FastAPI and MySQL.

        Deployed applications using Docker.
        """;

    public static String askLlm(String systemPrompt, String userPrompt) throws Exception {
        List<Map<String, String>> messages = List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)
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

    public static String step1ResExtract(String resume) throws Exception {
        System.out.println("STEP 1");
        String systemPrompt = """
            You are a professional HR assistant. Extract the skills from the candidates resume provided.
            Only return the skills no other information. Do not invent any skillsby yourself.
            Output Format:
            Skills should be separated by commas. Just return comma separated skills do not return any other filler information
            """;
        String userPrompt = "Extract the skills from this resume\n" + resume;
        return askLlm(systemPrompt, userPrompt);
    }

    public static String step2JdExtract(String jd) throws Exception {
        System.out.println("step2");
        String systemPrompt = """
            You are a professional HR assistant. Extract the skills from the Job description  provided.
            Only return the skills no other information. Do not invent any skills by yourself.
            Output Format:
            Skills should be separated by commas. Just return comma separated skills do not return any other filler information
            """;
        String userPrompt = "Extract the skills from this JD\n" + jd;
        return askLlm(systemPrompt, userPrompt);
    }

    public static String step3Match(String candidate, String jd) throws Exception {
        System.out.println("step3");
        String systemPrompt = """
            You are a professional HR assistant. compare the skills of candidate and the skills required in the JD and produce a final score between
            1 and 100. also produce a short verdict whther the candidate is a good fit for the role.
            """;
        String userPrompt = "Compare and match the skills\nJD:\n" + jd + "\nCandidate:\n" + candidate;
        return askLlm(systemPrompt, userPrompt);
    }

    public static void main(String[] args) throws Exception {
        apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String candidate = step1ResExtract(RESUME);
        System.out.println(candidate);
        Thread.sleep(5000);

        String jd = step2JdExtract(JD);
        System.out.println(jd);
        Thread.sleep(5000);

        String score = step3Match(candidate, jd);
        System.out.println(score);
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
