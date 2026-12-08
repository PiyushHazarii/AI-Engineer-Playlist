import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class resume_parser {

    // This is the schema for the job description. We will use this to extract structured
    // information from the job description.
    static class JobD {
        String role;
        List<String> requiredSkills = new ArrayList<>();
        List<String> preferredSkills = new ArrayList<>();
        Double minimumExperience;
        List<String> educationRequirements = new ArrayList<>();
        List<String> responsibilities = new ArrayList<>();
        String rawJson;
    }

    static class MatchResult {
        double score;
        String details;
    }

    // Here we define the schema for the resume. This schema will be used to extract structured information from resumes.
    static class Experience {
        String company;
        String role;
        String duration;
        String description;
        List<String> skillsUsed = new ArrayList<>();
    }

    static class Resume {
        String name;
        String email;
        String phone;
        Double totalExperienceYears;
        List<String> skills = new ArrayList<>();
        List<Experience> experiences = new ArrayList<>();
        List<String> education = new ArrayList<>();
        List<String> projects = new ArrayList<>();
        List<String> certifications = new ArrayList<>();
        String rawJson;
    }

    static class CandidateResult {
        String name;
        double score;
        String details;

        CandidateResult(String name, double score, String details) {
            this.name = name;
            this.score = score;
            this.details = details;
        }
    }

    private static final String MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String jobDescription = """
            Description
            Do you want to solve real customer problems through innovative technology? Do you enjoy working on scalable services in a collaborative team environment? Do you want to see your code directly impact millions of customers worldwide?

            At Amazon, we hire the best minds in technology to innovate and build on behalf of our customers. Customer obsession is part of our company DNA, which has made us one of the world's most beloved brands.

            Our Software Development Engineers (SDEs) use modern technology to solve complex problems while seeing their work's impact first-hand. The challenges SDEs solve at Amazon are meaningful and influence millions of customers, sellers, and products globally. We seek individuals passionate about creating new products, features, and services while managing ambiguity in an environment where development cycles are measured in weeks, not years.

            At Amazon, we believe in ownership at every level. As an SDE-I, you'll own the entire lifecycle of your code - from design through deployment and ongoing operations. This ownership mindset, combined with our commitment to operational excellence, ensures we deliver the highest quality solutions for our customers.

            We're looking for curious minds who think big and want to define tomorrow's technology. At Amazon, you'll grow into the high-impact engineer you know you can be, supported by a culture of learning and mentorship. Every day brings exciting new challenges and opportunities for personal growth.
            Key job responsibilities
            • Collaborate and communicate effectively with experienced cross-disciplinary Amazonians to design, build, and operate innovative products and services that delight our customers, while participating in technical discussions to drive solutions forward.
            • Design and develop scalable solutions using cloud-native architectures and microservices in a large distributed computing environment.
            • Participate in code reviews and contribute to technical documentation.
            • Build and maintain resilient distributed systems that are scalable, fault-tolerant, and cost-effective.
            • Leverage and contribute to the development of GenAI and AI-powered tools to enhance development productivity while staying current with emerging technologies.
            • Write clean, maintainable code following best practices and design patterns.
            • Work in an agile environment practicing CI/CD principles while participating in operational responsibilities including on-call duties.
            • Demonstrate operational excellence through monitoring, troubleshooting, and resolving production issues.
            Basic Qualifications
            - Experience with at least one general-purpose programming language such as Java, Python, C++, C#, Go, Rust, or TypeScript
            - Experience with data structure implementation, basic algorithm development, and/or object-oriented design principles
            - Currently has, or is in the process of obtaining a bachelor’s degree in Computer Science, Computer Engineering, Data Science, Information Systems, or related STEM fields
            - Must be 18 years of age of older
            Preferred Qualifications
            - Experience from previous technical internship(s) or demonstrated project experience
            - Experience with one or more of the following: AI tools for development productivity, Cloud platforms (preferably AWS), Database systems (SQL and NoSQL), Contributing to open-source projects, Version control systems, Debugging and troubleshooting complex systems
            - Demonstrated ability to learn and adapt to new technologies quickly
            - Basic understanding of software development lifecycle (SDLC)
            - Strong problem-solving and analytical skills
            - Excellent written and verbal communication skills
            """;

        String jobdSchema = "{\"type\":\"object\",\"properties\":{\"role\":{\"type\":\"string\"},\"required_skills\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"preferred_skills\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"minimum_experience\":{\"type\":[\"number\",\"null\"]},\"education_requirements\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"responsibilities\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}}}";

        String systemPrompt =
            "You are an expert HR assistant.\n\n" +
            "Your job is to analyze job descriptions and extract\n" +
            "structured information from them.\n\n" +
            "Return ONLY valid JSON matching this schema:\n\n" +
            jobdSchema + "\n" +
            "IMPORTANT:\n" +
            "Do NOT return the schema itself.\n" +
            "Do NOT return fields like \"properties\", \"title\" or \"type\".\n" +
            "Fill the schema with actual information extracted from the job description.\n\n" +
            "If minimum experience is not mentioned, return null.\n" +
            "If information for a list is missing, return an empty list.\n" +
            "Do not invent information.\n";

        String userPrompt = "Analyze the following job description:\n\n" + jobDescription;

        String rawJobJson = callGroqJson(List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)
        ));

        JobD job = new JobD();
        job.rawJson = rawJobJson;
        System.out.println("Job JSON: " + rawJobJson);

        // lets do it now
        Path resumeFolder = Paths.get("resumes");
        List<CandidateResult> allResults = new ArrayList<>();

        if (Files.exists(resumeFolder) && Files.isDirectory(resumeFolder)) {
            try (var stream = Files.list(resumeFolder)) {
                for (Path filePath : stream.toList()) {
                    String fileName = filePath.getFileName().toString().toLowerCase();
                    if (!fileName.endsWith(".pdf") && !fileName.endsWith(".docx")) {
                        continue;
                    }
                    System.out.println("\nProcessing: " + filePath.getFileName());
                    String resumeText = readResume(filePath);
                    Resume parsedResume = parseResume(resumeText); // llm call1
                    Thread.sleep(5000);
                    MatchResult result = finalScore(job, parsedResume); // llm call2
                    Thread.sleep(5000);
                    System.out.println("Score: " + result.score);
                    allResults.add(new CandidateResult(parsedResume.name, result.score, result.details));
                }
            }
        }

        allResults.sort(Comparator.comparingDouble((CandidateResult c) -> c.score).reversed());
        List<CandidateResult> top2 = allResults.subList(0, Math.min(2, allResults.size()));
        List<CandidateResult> worst2 = allResults.subList(Math.max(0, allResults.size() - 2), allResults.size());

        System.out.println("TOP 2 CANDIDATES");
        for (CandidateResult candidate : top2) {
            System.out.println(candidate.name + " - " + candidate.score + " %");
            System.out.println(candidate.details);
        }

        System.out.println("LOWEST 2 CANDIDATES");
        for (CandidateResult candidate : worst2) {
            System.out.println(candidate.name + " - " + candidate.score + " %");
            System.out.println(candidate.details);
        }
    }

    private static MatchResult finalScore(JobD job, Resume resume) throws Exception {
        String matchSchema = "{\"type\":\"object\",\"properties\":{\"score\":{\"type\":\"number\"},\"details\":{\"type\":\"object\"}}}";
        String prompt =
            "You are an HR recruiter.\n\n" +
            "Compare the candidate's resume with the job description.\n\n" +
            "JOB DESCRIPTION:\n" + job.rawJson + "\n\n" +
            "CANDIDATE RESUME:\n" + resume.rawJson + "\n\n" +
            "Return JSON matching this schema:\n" + matchSchema + "\n\n" +
            "Give me:\n" +
            "1. Candidate name\n" +
            "2. Matching skills\n" +
            "3. Missing important skills\n" +
            "4. Whether experience requirement is met\n" +
            "5. Overall match percentage from 0 to 100\n" +
            "6. A short final verdict\n\n" +
            "Keep the response concise and easy to read.";

        String raw = callGroqJson(List.of(Map.of("role", "user", "content", prompt)));
        MatchResult res = new MatchResult();
        res.details = raw;
        res.score = extractNumber(raw, "\"score\":");
        return res;
    }

    private static Resume parseResume(String resumeText) throws Exception {
        String resumeSchema = "{\"type\":\"object\",\"properties\":{\"name\":{\"type\":[\"string\",\"null\"]},\"email\":{\"type\":[\"string\",\"null\"]},\"phone\":{\"type\":[\"string\",\"null\"]},\"total_experience_years\":{\"type\":[\"number\",\"null\"]},\"skills\":{\"type\":\"array\"},\"experiences\":{\"type\":\"array\"},\"education\":{\"type\":\"array\"},\"projects\":{\"type\":\"array\"},\"certifications\":{\"type\":\"array\"}}}";
        String systemPrompt =
            "You are an expert resume parser.\n\n" +
            "Extract information from the resume based on its meaning, not only based on exact section headings.\n\n" +
            "Return ONLY valid JSON matching this schema:\n\n" + resumeSchema + "\n\n" +
            "Important rules:\n" +
            "1. Do not invent information.\n" +
            "2. If a value is not available, return null.\n" +
            "3. If a list has no information, return an empty list.\n" +
            "4. Include internships inside experiences.\n" +
            "5. Extract skills mentioned across the entire resume.\n";

        String userPrompt = "Parse the following resume:\n\n" + resumeText;
        String rawOutput = callGroqJson(List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)
        ));

        Resume resume = new Resume();
        resume.rawJson = rawOutput;
        resume.name = extractJsonString(rawOutput, "\"name\":\"");
        return resume;
    }

    private static String readResume(Path filePath) throws IOException {
        // In Java, reading PDF/DOCX requires external libraries like Apache PDFBox / Apache POI.
        // Fallback to reading raw text if plain text, or plug in PDFBox/POI here.
        return Files.readString(filePath);
    }

    private static String callGroqJson(List<Map<String, String>> messages) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(MODEL))
          .append("\",\"response_format\":{\"type\":\"json_object\"}")
          .append(",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, String> m = messages.get(i);
            sb.append("{\"role\":\"").append(escapeJson(m.get("role")))
              .append("\",\"content\":\"").append(escapeJson(m.get("content"))).append("\"}");
        }
        sb.append("]}");

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(sb.toString()))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return extractJsonString(response.body(), "\"content\":\"");
    }

    private static double extractNumber(String json, String marker) {
        int idx = json.indexOf(marker);
        if (idx == -1) return 0.0;
        int start = idx + marker.length();
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.')) end++;
        try {
            return Double.parseDouble(json.substring(start, end));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static String extractJsonString(String json, String marker) {
        int idx = json.indexOf(marker);
        if (idx == -1) return "";
        int start = idx + marker.length();
        StringBuilder sb = new StringBuilder();
        boolean escaped = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') sb.append('\n');
                else if (c == 't') sb.append('\t');
                else if (c == 'r') sb.append('\r');
                else sb.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
