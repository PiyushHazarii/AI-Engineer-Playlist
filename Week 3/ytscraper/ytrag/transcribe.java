package ytrag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Audio -> Segment[], cached to JSON.
 */
public class transcribe {

    public static Path transcriptPath(String videoId) {
        return config.TRANSCRIPT_DIR.resolve(videoId + ".json");
    }

    public static List<String> cachedVideoIds() throws IOException {
        List<String> ids = new ArrayList<>();
        try (var stream = Files.list(config.TRANSCRIPT_DIR)) {
            stream.filter(p -> p.toString().endsWith(".json"))
                  .forEach(p -> {
                      String name = p.getFileName().toString();
                      ids.add(name.substring(0, name.length() - 5));
                  });
        }
        return ids;
    }

    public static String loadTranscript(String videoId) throws IOException {
        Path p = transcriptPath(videoId);
        if (!Files.exists(p)) return null;
        return Files.readString(p);
    }
}
