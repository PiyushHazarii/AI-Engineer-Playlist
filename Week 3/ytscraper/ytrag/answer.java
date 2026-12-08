package ytrag;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Retrieve -> grounded answer + citations.
 */
public class answer {

    private static final HttpClient httpClient = HttpClient.newHttpClient();

    public static final String SYSTEM_PROMPT =
        "You are answering using ONLY the transcript excerpts below, which come from\n" +
        "Pratyush's DSA lectures. The transcripts are auto-generated and may contain\n" +
        "minor errors — read past obvious mis-transcriptions of technical terms.\n\n" +
        "Rules:\n" +
        "- Answer only from the excerpts. If they don't cover it, say exactly:\n" +
        "  \"" + config.REFUSAL + "\"\n" +
        "- Cite with [1], [2] inline, using the excerpt numbers given below.\n" +
        "- Match the language of the question (Hinglish question -> Hinglish answer).\n" +
        "- 4-6 sentences max.\n" +
        "- Never invent a timestamp or a lecture name.";

    public static String chat(String system, String user) throws Exception {
        String backend = config.LLM_BACKEND.toLowerCase();
        if ("none".equals(backend)) {
            throw new RuntimeException("Explanations are disabled (YTRAG_LLM_BACKEND=none).");
        }

        String model = config.LLM_MODEL.isEmpty() ? config.GROQ_MODEL : config.LLM_MODEL;
        String body = "{\"model\":\"" + escapeJson(model) + "\",\"temperature\":0.2,\"messages\":[" +
            "{\"role\":\"system\",\"content\":\"" + escapeJson(system) + "\"}," +
            "{\"role\":\"user\",\"content\":\"" + escapeJson(user) + "\"}" +
            "]}";

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + config.GROQ_API_KEY)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return extractJsonString(resp.body(), "\"content\":\"");
    }

    public static String buildContext(List<models.Chunk> chunks) {
        List<String> blocks = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            models.Chunk chunk = chunks.get(i);
            blocks.add("[" + (i + 1) + "] \"" + chunk.videoTitle + "\" @ " + chunk.timestamp() + "\n" + chunk.text);
        }
        return String.join("\n\n", blocks);
    }

    public static Map<String, Object> searchOnly(String question, int topK) {
        List<index.ScoredChunk> hits = index.search(question, topK);
        Map<String, Object> result = new HashMap<>();
        result.put("question", question);
        result.put("hits", hits);
        return result;
    }

    public static Map<String, Object> answerQuestion(String question, int topK) throws Exception {
        List<index.ScoredChunk> hits = index.search(question, topK);
        if (hits.isEmpty()) {
            Map<String, Object> res = new HashMap<>();
            res.put("answer", config.REFUSAL);
            res.put("citations", List.of());
            return res;
        }
        List<models.Chunk> chunks = new ArrayList<>();
        for (index.ScoredChunk h : hits) {
            chunks.add(h.chunk);
        }
        String context = buildContext(chunks);
        String userPrompt = "Excerpts:\n" + context + "\n\nQuestion: " + question;
        String ans = chat(SYSTEM_PROMPT, userPrompt);

        Map<String, Object> res = new HashMap<>();
        res.put("answer", ans);
        res.put("citations", hits);
        return res;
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
