import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Reasoning_Action {

    private static final String MODEL = "openai/gpt-oss-120b";
    private static String apiKey;
    private static final HttpClient client = HttpClient.newHttpClient();

    // This is a simple function that returns the price of a product
    public static int getProductPrice(String product) {
        if ("iPhone 17".equals(product)) {
            return 1000;
        } else if ("iPhone 15".equals(product)) {
            return 500;
        } else {
            return 0;
        }
    }

    // This is a simple calculator function that evaluates a mathematical expression
    public static String calculator(String expression) {
        try {
            // Simple evaluation for basic +, -, *, /
            String expr = expression.replaceAll("\\s+", "");
            if (expr.contains("-")) {
                String[] parts = expr.split("-");
                return String.valueOf(Double.parseDouble(parts[0]) - Double.parseDouble(parts[1]));
            } else if (expr.contains("+")) {
                String[] parts = expr.split("\\+");
                return String.valueOf(Double.parseDouble(parts[0]) + Double.parseDouble(parts[1]));
            } else if (expr.contains("*")) {
                String[] parts = expr.split("\\*");
                return String.valueOf(Double.parseDouble(parts[0]) * Double.parseDouble(parts[1]));
            } else if (expr.contains("/")) {
                String[] parts = expr.split("/");
                return String.valueOf(Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]));
            }
            return expr;
        } catch (Exception e) {
            return "calc error!";
        }
    }

    private static final Map<String, Function<String, String>> TOOLS = Map.of(
        "get_product_price", product -> String.valueOf(getProductPrice(product)),
        "calculator", Reasoning_Action::calculator
    );

    private static final String SYSTEM_PROMPT = """
        You are a shopping assistant.

        You have these tools:

        get_product_price(product)
        calculator(expression)
        IMPORTANT:
        Call tools exactly like these examples:

        Action: get_product_price("iPhone 17")
        Action: calculator("5000 - 1000")

        Never write:
        get_product_price(product="iPhone 17")

        Never write:
        calculator(expression="5000 - 1000")
        Follow these rules:

        1. Decide what you need to do next.
        2. Call ONLY ONE tool at a time.
        3. After writing an Action, STOP immediately.
        4. Never guess or invent a tool result.
        5. Wait until you receive an Observation.
        6. Then decide your next action.
        7. When the task is complete, give the Final Answer.

        Format of your response:

        Thought: what you need to do
        Action: tool_name(argument)

        When finished:

        Final Answer: your answer
        """;

    public static void runAgent(String question) throws Exception {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        messages.add(Map.of("role", "user", "content", question));

        Pattern actionPattern = Pattern.compile("Action:\\s*(\\w+)\\((.*?)\\)");

        for (int step = 0; step < 5; step++) {
            System.out.println("\n------------------");
            System.out.println("STEP " + (step + 1));
            System.out.println("------------------");

            String answer = callGroq(messages);
            System.out.println(answer);

            // Agent has finished
            if (answer.contains("Final Answer:")) {
                break;
            }

            // Find the Action
            Matcher match = actionPattern.matcher(answer);
            if (match.find()) {
                String toolName = match.group(1);
                System.out.println("Tool name1: " + toolName);

                String toolInput = match.group(2);
                System.out.println("Tool input1: " + toolInput);

                toolInput = toolInput.trim();
                System.out.println("Tool input2: " + toolInput);

                if (toolInput.startsWith("\"") && toolInput.endsWith("\"") && toolInput.length() >= 2) {
                    toolInput = toolInput.substring(1, toolInput.length() - 1);
                }
                System.out.println("Tool input3: " + toolInput);

                // Run the tool
                String observation;
                if (TOOLS.containsKey(toolName)) {
                    observation = TOOLS.get(toolName).apply(toolInput);
                } else {
                    observation = "Tool not found";
                }

                System.out.println("Observation: " + observation);

                // Add LLM response to memory
                messages.add(Map.of("role", "assistant", "content", answer));

                // Give tool result back to LLM
                messages.add(Map.of("role", "user", "content", "Observation: " + observation));

                Thread.sleep(5000);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key kaha hai bhai");
        }

        String prompt = """
            I have 5000 rupees. What is the price of an iphone 15?
            and how much money will I have left?
            """;
        runAgent(prompt);
    }

    private static String callGroq(List<Map<String, String>> messages) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(escapeJson(MODEL))
          .append("\",\"temperature\":0,\"messages\":[");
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
