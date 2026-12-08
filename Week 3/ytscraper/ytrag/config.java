package ytrag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * All tunables live here, every one of them env-driven.
 */
public class config {

    public static final Path ROOT = Paths.get(env("YTRAG_ROOT", Paths.get(System.getProperty("user.home"), ".ytrag").toString()));
    public static final Path AUDIO_DIR = ROOT.resolve("audio");
    public static final Path TRANSCRIPT_DIR = ROOT.resolve("transcripts");

    static {
        try {
            Files.createDirectories(AUDIO_DIR);
            Files.createDirectories(TRANSCRIPT_DIR);
        } catch (Exception ignored) {
        }
    }

    // Transcription
    public static final String WHISPER_MODEL = env("YTRAG_WHISPER_MODEL", "large-v3");
    public static final String WHISPER_DEVICE = env("YTRAG_WHISPER_DEVICE", "auto");
    public static final String WHISPER_COMPUTE = env("YTRAG_WHISPER_COMPUTE", "");
    public static final String WHISPER_LANG = env("YTRAG_WHISPER_LANG", "en");
    public static final int WHISPER_BEAM = Integer.parseInt(env("YTRAG_WHISPER_BEAM", "5"));
    public static final int WHISPER_BATCH = Integer.parseInt(env("YTRAG_WHISPER_BATCH", "8"));

    // Chunking
    public static final int CHUNK_SECONDS = Integer.parseInt(env("YTRAG_CHUNK_SECONDS", "75"));
    public static final int CHUNK_OVERLAP_SECONDS = Integer.parseInt(env("YTRAG_CHUNK_OVERLAP", "15"));
    public static final int MIN_CHUNK_WORDS = Integer.parseInt(env("YTRAG_MIN_CHUNK_WORDS", "15"));
    public static final int LINK_REWIND_SECONDS = Integer.parseInt(env("YTRAG_LINK_REWIND", "5"));

    // Embeddings
    public static final String EMBED_MODEL = env("YTRAG_EMBED_MODEL", "all-MiniLM-L6-v2");
    public static final int EMBED_BATCH = Integer.parseInt(env("YTRAG_EMBED_BATCH", "16"));
    public static final String EMBED_QUERY_PREFIX = env("YTRAG_EMBED_QUERY_PREFIX", "");

    // Vector store (Qdrant)
    public static final double DOWNLOAD_SLEEP_MIN = Double.parseDouble(env("YTRAG_DOWNLOAD_SLEEP_MIN", "2"));
    public static final double DOWNLOAD_SLEEP_MAX = Double.parseDouble(env("YTRAG_DOWNLOAD_SLEEP_MAX", "6"));
    public static final String COOKIES_FROM_BROWSER = env("YTRAG_COOKIES_FROM_BROWSER", "");
    public static final String COOKIES_FILE = env("YTRAG_COOKIES_FILE", "");

    public static final String QDRANT_URL = env("QDRANT_URL", "");
    public static final Path QDRANT_PATH = Paths.get(env("YTRAG_QDRANT_PATH", ROOT.resolve("qdrant").toString()));
    public static final String QDRANT_API_KEY = env("QDRANT_API_KEY", "");
    public static final String COLLECTION = env("YTRAG_COLLECTION", "dsa_lectures");
    public static final int UPSERT_BATCH = Integer.parseInt(env("YTRAG_UPSERT_BATCH", "128"));

    // Retrieval + answering
    public static final int TOP_K = Integer.parseInt(env("YTRAG_TOP_K", "6"));
    public static final double MAX_DISTANCE = Double.parseDouble(env("YTRAG_MAX_DISTANCE", "0.6"));
    public static final double CONFIDENT_DISTANCE = Double.parseDouble(env("YTRAG_CONFIDENT_DISTANCE", "0.45"));
    public static final double TITLE_BOOST = Double.parseDouble(env("YTRAG_TITLE_BOOST", "0.06"));

    public static final String GROQ_API_KEY = env("GROQ_API_KEY", "");
    public static final String GEMINI_API_KEY = !env("GEMINI_API_KEY", "").isEmpty()
        ? env("GEMINI_API_KEY", "")
        : env("GOOGLE_API_KEY", "");
    public static final String LLM_BACKEND = env("YTRAG_LLM_BACKEND",
        !GEMINI_API_KEY.isEmpty() ? "gemini" : (!GROQ_API_KEY.isEmpty() ? "groq" : "none"));
    public static final String LLM_MODEL = env("YTRAG_LLM_MODEL", "");
    public static final String GROQ_MODEL = env("YTRAG_GROQ_MODEL", "openai/gpt-oss-120b");
    public static final String GEMINI_MODEL = env("YTRAG_GEMINI_MODEL", "gemini-2.0-flash");

    public static final String REFUSAL = "Ye topic in lectures me cover nahi hua.";

    // API
    public static final int MAX_QUESTION_CHARS = Integer.parseInt(env("YTRAG_MAX_QUESTION_CHARS", "500"));
    public static final int RATE_LIMIT_REQUESTS = Integer.parseInt(env("YTRAG_RATE_LIMIT_REQUESTS", "20"));
    public static final int RATE_LIMIT_WINDOW_SECONDS = Integer.parseInt(env("YTRAG_RATE_LIMIT_WINDOW", "60"));

    private static String env(String key, String defaultVal) {
        String v = System.getenv(key);
        return (v != null && !v.isEmpty()) ? v : defaultVal;
    }
}
