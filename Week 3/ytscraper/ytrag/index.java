package ytrag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Qdrant upsert + query.
 */
public class index {

    public static class ScoredChunk {
        public models.Chunk chunk;
        public double distance;

        public ScoredChunk(models.Chunk chunk, double distance) {
            this.chunk = chunk;
            this.distance = distance;
        }
    }

    public static String collectionName() {
        return config.COLLECTION + "_" + embed.getEmbedder().getDim();
    }

    public static List<ScoredChunk> search(String query, int topK) {
        // Placeholder for Qdrant vector search
        return new ArrayList<>();
    }

    public static Map<String, Object> stats() {
        Map<String, Object> map = new HashMap<>();
        map.put("collection", collectionName());
        map.put("points_count", 0);
        return map;
    }
}
