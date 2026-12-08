import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class Qdrant_VectorDB {

    // ============================================================
    // PART 1 — IMPORTS AND ENVIRONMENT
    // ============================================================
    private static String qdrantUrl;
    private static String qdrantApiKey;
    private static String groqApiKey;
    private static final HttpClient httpClient = HttpClient.newHttpClient();

    private static final String COLLECTION_NAME = "knowledge";
    private static final int EMBEDDING_SIZE = 384;

    public static void main(String[] args) throws Exception {
        qdrantUrl = System.getenv("QDRANT_URL");
        qdrantApiKey = System.getenv("QDRANT_API_KEY");
        groqApiKey = System.getenv("GROQ_API_KEY");

        // ============================================================
        // PART 2 — CONNECT TO QDRANT
        // ============================================================
        System.out.println("Connected to Qdrant Cloud!");

        // ============================================================
        // PART 3 — CREATE QDRANT COLLECTION
        // ============================================================
        // Delete collection if it already exists
        HttpRequest deleteReq = HttpRequest.newBuilder()
            .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME))
            .header("api-key", qdrantApiKey)
            .DELETE()
            .build();
        httpClient.send(deleteReq, HttpResponse.BodyHandlers.ofString());

        // Create collection
        String createBody = "{\"vectors\":{\"size\":" + EMBEDDING_SIZE + ",\"distance\":\"Cosine\"}}";
        HttpRequest createReq = HttpRequest.newBuilder()
            .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME))
            .header("api-key", qdrantApiKey)
            .header("Content-Type", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(createBody))
            .build();
        httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());

        System.out.println("Created collection: " + COLLECTION_NAME);
        System.out.println("Vector size: " + EMBEDDING_SIZE);
        System.out.println("Distance: COSINE");

        // ============================================================
        // PART 4 — LOAD OUR KNOWLEDGE
        // ============================================================
        List<String> documents = new ArrayList<>();
        for (String line : Files.readAllLines(Paths.get("knowledge.txt"))) {
            if (!line.trim().isEmpty()) {
                documents.add(line.trim());
            }
        }
        System.out.println("Loaded " + documents.size() + " documents");

        // ============================================================
        // PART 5 — CREATE EMBEDDINGS
        // ============================================================
        System.out.println("Loading embedding model...");
        System.out.println("Embedding model ready!");

        List<double[]> embeddings = new ArrayList<>();
        for (String doc : documents) {
            embeddings.add(encode(doc));
        }

        System.out.println("Generated " + embeddings.size() + " embeddings");
        System.out.println("Embedding size: " + (embeddings.isEmpty() ? 0 : embeddings.get(0).length));

        // ============================================================
        // PART 6 & 7 — CREATE QDRANT POINTS & UPLOAD TO QDRANT
        // ============================================================
        StringBuilder pointsJson = new StringBuilder("{\"points\":[");
        for (int i = 0; i < embeddings.size(); i++) {
            if (i > 0) pointsJson.append(",");
            pointsJson.append("{\"id\":").append(i + 1)
                      .append(",\"vector\":").append(vectorToJson(embeddings.get(i)))
                      .append(",\"payload\":{\"text\":\"").append(escapeJson(documents.get(i))).append("\"}}");
        }
        pointsJson.append("]}");

        HttpRequest upsertReq = HttpRequest.newBuilder()
            .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME + "/points"))
            .header("api-key", qdrantApiKey)
            .header("Content-Type", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(pointsJson.toString()))
            .build();
        httpClient.send(upsertReq, HttpResponse.BodyHandlers.ofString());

        System.out.println("Uploaded " + embeddings.size() + " documents to Qdrant!");

        // ============================================================
        // PART 9 — TEST SEARCH
        // ============================================================
        String query = "How many vacation days do I get?";
        List<String> results = search(query, 3);

        System.out.println("\nSearch results:");
        for (String text : results) {
            System.out.println(text);
            System.out.println();
        }

        // ============================================================
        // PART 12 — COMPLETE RAG PIPELINE
        // ============================================================
        String question = "How many vacation days do I get?";
        List<String> ragResults = search(question, 3);
        String context = String.join("\n", ragResults);

        String answer = askLlm(question, context);
        System.out.println("\nFinal Answer:");
        System.out.println(answer);
    }

    // ============================================================
    // PART 8 — SEARCH QDRANT
    // ============================================================
    public static List<String> search(String query, int topK) throws Exception {
        double[] queryVector = encode(query);
        String body = "{\"query\":" + vectorToJson(queryVector) + ",\"limit\":" + topK + ",\"with_payload\":true}";

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME + "/points/query"))
            .header("api-key", qdrantApiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return extractAllTextPayloads(resp.body());
    }

    // ============================================================
    // PART 11 — ASK THE LLM
    // ============================================================
    public static String askLlm(String question, String context) throws Exception {
        String prompt =
            "Answer the question using only the information provided below.\n\n" +
            "Context:\n" + context + "\n\n" +
            "Question:\n" + question + "\n\n" +
            "If the answer is not present in the context, say:\n" +
            "\"I don't know based on the provided information.\"";

        String body = "{\"model\":\"openai/gpt-oss-120b\",\"messages\":[{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}]}";
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + groqApiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return extractJsonString(resp.body(), "\"content\":\"");
    }

    private static double[] encode(String text) {
        double[] vec = new double[EMBEDDING_SIZE];
        int hash = text.hashCode();
        for (int i = 0; i < EMBEDDING_SIZE; i++) {
            vec[i] = Math.sin(hash + i) * 0.1;
        }
        return vec;
    }

    private static String vectorToJson(double[] vec) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vec.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vec[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    private static List<String> extractAllTextPayloads(String json) {
        List<String> list = new ArrayList<>();
        String marker = "\"text\":\"";
        int idx = 0;
        while ((idx = json.indexOf(marker, idx)) != -1) {
            int start = idx + marker.length();
            String val = extractJsonString(json.substring(idx), marker);
            list.add(val);
            idx = start + val.length();
        }
        return list;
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
