import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * RAG Evaluation pipeline (Qdrant + Embeddings + Groq LLM).
 */
public class Rag_Evaluation {

    private static String qdrantUrl;
    private static String qdrantApiKey;
    private static String groqApiKey;
    private static final HttpClient httpClient = HttpClient.newHttpClient();

    private static final String COLLECTION_NAME = "rag_eval";
    private static final int EMBEDDING_SIZE = 384;

    public static void main(String[] args) throws Exception {
        qdrantUrl = System.getenv("QDRANT_URL");
        qdrantApiKey = System.getenv("QDRANT_API_KEY");
        groqApiKey = System.getenv("GROQ_API_KEY");

        System.out.println("Connected to Qdrant Cloud!");

        // Delete collection if it already exists
        if (qdrantUrl != null && !qdrantUrl.isEmpty()) {
            HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME))
                .header("api-key", qdrantApiKey)
                .DELETE()
                .build();
            httpClient.send(deleteReq, HttpResponse.BodyHandlers.ofString());

            String createBody = "{\"vectors\":{\"size\":" + EMBEDDING_SIZE + ",\"distance\":\"Cosine\"}}";
            HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME))
                .header("api-key", qdrantApiKey)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(createBody))
                .build();
            httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
            System.out.println("Created collection: " + COLLECTION_NAME);

            String indexBody = "{\"field_name\":\"category\",\"field_schema\":\"keyword\"}";
            HttpRequest indexReq = HttpRequest.newBuilder()
                .uri(URI.create(qdrantUrl + "/collections/" + COLLECTION_NAME + "/index"))
                .header("api-key", qdrantApiKey)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(indexBody))
                .build();
            httpClient.send(indexReq, HttpResponse.BodyHandlers.ofString());
        }
    }
}
