import java.util.Arrays;

public class Embedding {

    // Cosine similarity is a measure of similarity between two non-zero vectors of an inner product space that
    // measures the cosine of the angle between them. It is often used to measure document similarity in text analysis.
    //
    // The Formula for cosine similarity is:
    // cos(θ) = (A . B) / (||A|| * ||B||)
    // where A and B are vectors, ||A|| and ||B|| are the magnitudes of the vectors, and A . B is the dot product of the vectors.
    // Dot product example: A = [1, 2, 3], B = [4, 5, 6]
    // A . B = 1*4 + 2*5 + 3*6
    public static double cosineSimilarity(double[] a, double[] b) {
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    // Simple placeholder for SentenceTransformer("all-MiniLM-L6-v2") (384 dimensions)
    // In Java, you can use DJL (Deep Java Library) or ONNX Runtime to run all-MiniLM-L6-v2.
    public static double[] encode(String text) {
        double[] embedding = new double[384];
        int hash = text.hashCode();
        for (int i = 0; i < 384; i++) {
            embedding[i] = Math.sin(hash + i) * 0.1;
        }
        return embedding;
    }

    public static void main(String[] args) {
        String text = "Machine learning is fun.";

        // This will give you the embedding of the text. You can use this embedding to find the similarity between two texts.
        double[] embedding = encode(text);
        System.out.println("Shape: (" + embedding.length + ",)");
        System.out.println(Arrays.toString(Arrays.copyOfRange(embedding, 0, 10)));

        // String t1 = "There are 24 paid leaves";
        // String t2 = "cat is a wild animal";
        // double[] v1 = encode(t1);
        // double[] v2 = encode(t2);
        // System.out.println(cosineSimilarity(v1, v2));
    }
}
