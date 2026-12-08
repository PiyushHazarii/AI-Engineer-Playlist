import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Tools module for Mini Coding Agent:
 * - search_files
 * - search_in_file
 * - replace_line
 */
public class tools {

    public static List<String> searchFiles(Path workspace, String keyword) throws IOException {
        List<String> matches = new ArrayList<>();
        try (var stream = Files.walk(workspace)) {
            for (Path p : stream.filter(Files::isRegularFile).toList()) {
                String name = p.getFileName().toString();
                if (name.contains(keyword) || Files.readString(p).contains(keyword)) {
                    matches.add(workspace.relativize(p).toString());
                }
            }
        }
        return matches;
    }

    public static String searchInFile(Path filePath, String keyword) throws IOException {
        List<String> lines = Files.readAllLines(filePath);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (keyword == null || keyword.isEmpty() || line.contains(keyword)) {
                sb.append(i + 1).append(": ").append(line).append("\n");
            }
        }
        return sb.toString();
    }

    public static String replaceLine(Path filePath, int lineNumber, String newLine) throws IOException {
        List<String> lines = new ArrayList<>(Files.readAllLines(filePath));
        if (lineNumber < 1 || lineNumber > lines.size()) {
            return "Invalid line number: " + lineNumber;
        }
        lines.set(lineNumber - 1, newLine);
        Files.write(filePath, lines);
        return "Replaced line " + lineNumber + " in " + filePath.getFileName();
    }
}
