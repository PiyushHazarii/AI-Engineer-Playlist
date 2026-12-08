package ytrag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Segment[] -> Chunk[], merged into overlapping time windows.
 */
public class chunk {

    public static boolean isRepetitive(String text, double threshold) {
        String[] rawSentences = text.split("[.!?\\n]+");
        List<String> sentences = new ArrayList<>();
        for (String s : rawSentences) {
            String trimmed = s.trim().toLowerCase();
            if (!trimmed.isEmpty()) {
                sentences.add(trimmed);
            }
        }
        if (sentences.size() < 3) {
            return false;
        }
        Map<String, Integer> counts = new HashMap<>();
        int maxCount = 0;
        for (String s : sentences) {
            int c = counts.getOrDefault(s, 0) + 1;
            counts.put(s, c);
            if (c > maxCount) maxCount = c;
        }
        return ((double) maxCount / sentences.size()) >= threshold;
    }

    public static List<models.Chunk> chunkSegments(
        models.Video video,
        List<models.Segment> segments,
        int windowSeconds,
        int overlapSeconds,
        int minWords
    ) {
        List<models.Segment> nonEmpty = new ArrayList<>();
        for (models.Segment s : segments) {
            if (s.text != null && !s.text.trim().isEmpty()) {
                nonEmpty.add(s);
            }
        }
        if (nonEmpty.isEmpty()) {
            return List.of();
        }

        List<models.Chunk> chunks = new ArrayList<>();
        int i = 0;
        while (i < nonEmpty.size()) {
            double windowStart = nonEmpty.get(i).start;
            int j = i;
            while (j < nonEmpty.size() && nonEmpty.get(j).end - windowStart < windowSeconds) {
                j++;
            }
            int last = Math.min(j, nonEmpty.size() - 1);
            List<models.Segment> bodySegments = nonEmpty.subList(i, last + 1);

            StringBuilder bodyBuilder = new StringBuilder();
            for (models.Segment s : bodySegments) {
                if (bodyBuilder.length() > 0) bodyBuilder.append(" ");
                bodyBuilder.append(s.text.trim());
            }
            String body = bodyBuilder.toString().trim();
            int startSec = (int) bodySegments.get(0).start;
            int endSec = (int) bodySegments.get(bodySegments.size() - 1).end;

            boolean enoughWords = body.split("\\s+").length >= minWords;
            if (enoughWords && !isRepetitive(body, 0.6)) {
                chunks.add(new models.Chunk(
                    video.videoId + ":" + startSec,
                    video.videoId,
                    video.title,
                    startSec,
                    endSec,
                    video.title + "\n\n" + body
                ));
            }

            if (last >= nonEmpty.size() - 1) {
                break;
            }

            double overlapStart = nonEmpty.get(last).end - overlapSeconds;
            int nextI = last + 1;
            for (int k = i; k <= last; k++) {
                if (nonEmpty.get(k).start >= overlapStart) {
                    nextI = k;
                    break;
                }
            }
            i = Math.max(nextI, i + 1);
        }

        return chunks;
    }
}
