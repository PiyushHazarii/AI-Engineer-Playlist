package ytrag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Golden-set retrieval eval.
 */
public class evaluate {

    public static final Path DEFAULT_GOLDEN = Paths.get("eval", "golden.json");

    public static String loadGolden(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("No golden set at " + path);
        }
        return Files.readString(path);
    }

    public static Map<String, Object> runEval(Path goldenPath, int k) throws IOException {
        String content = loadGolden(goldenPath);
        System.out.println("Loaded golden set (" + content.length() + " chars) with k=" + k);
        Map<String, Object> summary = new HashMap<>();
        summary.put("k", k);
        summary.put("status", "completed");
        return summary;
    }
}
