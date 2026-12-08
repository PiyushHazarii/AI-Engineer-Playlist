package ytrag;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The three data structures the whole pipeline moves around.
 */
public class models {

    public static String formatTimestamp(int seconds) {
        seconds = Math.max(0, seconds);
        int hours = seconds / 3600;
        int rem = seconds % 3600;
        int minutes = rem / 60;
        int secs = rem % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, secs);
        }
        return String.format("%02d:%02d", minutes, secs);
    }

    public static class Video {
        public String videoId;
        public String title;
        public int duration;

        public Video(String videoId, String title, int duration) {
            this.videoId = videoId;
            this.title = title;
            this.duration = duration;
        }

        public String url() {
            return "https://www.youtube.com/watch?v=" + videoId;
        }
    }

    public static class Segment {
        public double start;
        public double end;
        public String text;

        public Segment(double start, double end, String text) {
            this.start = start;
            this.end = end;
            this.text = text;
        }

        public int wordCount() {
            if (text == null || text.trim().isEmpty()) return 0;
            return text.trim().split("\\s+").length;
        }
    }

    public static class Chunk {
        public String chunkId;
        public String videoId;
        public String videoTitle;
        public int startSec;
        public int endSec;
        public String text;

        public Chunk(String chunkId, String videoId, String videoTitle, int startSec, int endSec, String text) {
            this.chunkId = chunkId;
            this.videoId = videoId;
            this.videoTitle = videoTitle;
            this.startSec = startSec;
            this.endSec = endSec;
            this.text = text;
        }

        public String pointId() {
            return UUID.nameUUIDFromBytes(chunkId.getBytes(StandardCharsets.UTF_8)).toString();
        }

        public int linkSec() {
            return Math.max(0, startSec - config.LINK_REWIND_SECONDS);
        }

        public String url() {
            return "https://www.youtube.com/watch?v=" + videoId + "&t=" + linkSec() + "s";
        }

        public String timestamp() {
            return formatTimestamp(linkSec());
        }

        public Map<String, Object> toPayload() {
            Map<String, Object> map = new HashMap<>();
            map.put("chunk_id", chunkId);
            map.put("video_id", videoId);
            map.put("video_title", videoTitle);
            map.put("start_sec", startSec);
            map.put("end_sec", endSec);
            map.put("text", text);
            return map;
        }

        public static Chunk fromPayload(Map<String, Object> payload) {
            return new Chunk(
                String.valueOf(payload.get("chunk_id")),
                String.valueOf(payload.get("video_id")),
                String.valueOf(payload.get("video_title")),
                ((Number) payload.get("start_sec")).intValue(),
                ((Number) payload.get("end_sec")).intValue(),
                String.valueOf(payload.get("text"))
            );
        }
    }
}
