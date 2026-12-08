package ytrag;

import java.util.ArrayList;
import java.util.List;

/**
 * Pluggable embedder.
 */
public class embed {

    public interface Embedder {
        String getName();
        int getDim();
        List<double[]> embedDocuments(List<String> texts);
        double[] embedQuery(String text);
    }

    public static class SentenceTransformerEmbedder implements Embedder {
        private final String name;
        private final int dim = 384;

        public SentenceTransformerEmbedder(String modelName) {
            this.name = modelName;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public int getDim() {
            return dim;
        }

        @Override
        public List<double[]> embedDocuments(List<String> texts) {
            List<double[]> result = new ArrayList<>();
            for (String t : texts) {
                result.add(encode(t));
            }
            return result;
        }

        @Override
        public double[] embedQuery(String text) {
            return encode(config.EMBED_QUERY_PREFIX + text);
        }

        private double[] encode(String text) {
            double[] vec = new double[dim];
            int hash = text.hashCode();
            for (int i = 0; i < dim; i++) {
                vec[i] = Math.sin(hash + i) * 0.1;
            }
            return vec;
        }
    }

    private static Embedder EMBEDDER = null;

    public static Embedder getEmbedder() {
        if (EMBEDDER == null) {
            EMBEDDER = new SentenceTransformerEmbedder(config.EMBED_MODEL);
        }
        return EMBEDDER;
    }
}
