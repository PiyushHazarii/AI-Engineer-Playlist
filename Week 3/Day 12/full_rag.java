import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class full_rag {

    private static final String GROQ_MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    private static final List<String> DOCUMENTS = List.of(
        "Employees receive 24 days of paid leave per year.",
        "Employees work from the office on Tuesday, Wednesday and Thursday. Monday and Friday are optional work-from-home days.",
        "Employees receive Rs 3000 per month for gym reimbursement.",
        "Employees can claim Rs 2000 per month for home internet.",
        "Employees have a 90 day notice period."
    );

    static class ScoredDocument {
        double score;
        String text;

        ScoredDocument(double score, String text) {
            this.score = score;
            this.text = text;
        }
    }

    // Placeholder for SentenceTransformer("all-MiniLM-L6-v2") (384 dims)
    public static double[] encode(String text) {
        double[] vec = new double[384];
        int hash = text.hashCode();
        for (int i = 0; i < 384; i++) {
            vec[i] = Math.sin(hash + i) * 0.1;
        }
        return vec;
    }

    public static double cosineSimilarity(double[] a, double[] b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public static ScoredDocument retrieve(double[] qEmbedding, List<double[]> documentEmbeddings) {
        List<ScoredDocument> scores = new ArrayList<>();
        for (int i = 0; i < documentEmbeddings.size(); i++) {
            double score = cosineSimilarity(qEmbedding, documentEmbeddings.get(i));
            scores.add(new ScoredDocument(score, DOCUMENTS.get(i)));
        }
        scores.sort(Comparator.comparingDouble((ScoredDocument s) -> s.score).reversed());
        return scores.get(0);
    }

    public static String askLlm(String question, String context) throws Exception {
        String sysPrompt = "answer in one line only. Answer only based on this context. do not hallucinate. Context: " + context;
        List<Map<String, String>> messages = List.of(
            Map.of("role", "system", "content", sysPrompt),
            Map.of("role", "user", "content", question)
        );

        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(GROQ_MODEL)).append("\",\"messages\":[");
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

        List<double[]> documentEmbeddings = new ArrayList<>();
        for (String doc : DOCUMENTS) {
            documentEmbeddings.add(encode(doc));
        }

        String query = "How much vacation do I get?";
        double[] qEmbedding = encode(query);
        ScoredDocument best = retrieve(qEmbedding, documentEmbeddings);
        String answer = askLlm(query, best.text);
        System.out.println(answer);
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
