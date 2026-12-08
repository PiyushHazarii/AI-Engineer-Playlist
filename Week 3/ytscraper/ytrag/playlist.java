package ytrag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Playlist -> Video[], and Video -> a local audio file.
 */
public class playlist {

    public static List<models.Video> listPlaylist(String playlistUrl) throws IOException, InterruptedException {
        // Uses yt-dlp CLI in Java to list playlist videos
        ProcessBuilder pb = new ProcessBuilder("yt-dlp", "--flat-playlist", "--print", "%(id)s\t%(title)s\t%(duration)s", playlistUrl);
        Process p = pb.start();
        String output = new String(p.getInputStream().readAllBytes());
        p.waitFor();

        List<models.Video> videos = new ArrayList<>();
        for (String line : output.split("\n")) {
            String[] parts = line.trim().split("\t");
            if (parts.length >= 2) {
                int dur = parts.length >= 3 ? (int) Double.parseDouble(parts[2]) : 0;
                videos.add(new models.Video(parts[0], parts[1], dur));
            }
        }
        return videos;
    }

    public static Path findAudio(String videoId) throws IOException {
        try (var stream = Files.list(config.AUDIO_DIR)) {
            return stream
                .filter(p -> p.getFileName().toString().startsWith(videoId + "."))
                .filter(p -> {
                    String name = p.getFileName().toString();
                    return !name.endsWith(".part") && !name.endsWith(".ytdl") && !name.endsWith(".tmp");
                })
                .findFirst()
                .orElse(null);
        }
    }

    public static Path downloadAudio(models.Video video, boolean force) throws Exception {
        if (!force) {
            Path existing = findAudio(video.videoId);
            if (existing != null) return existing;
        }
        ProcessBuilder pb = new ProcessBuilder(
            "yt-dlp", "-f", "bestaudio", "-o", config.AUDIO_DIR.resolve(video.videoId + ".%(ext)s").toString(), video.url()
        );
        pb.start().waitFor();
        return findAudio(video.videoId);
    }
}
