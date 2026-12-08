import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Tools for Multi-Agent System: web_search and calculate.
 */
public class tools {

    public static final String MODEL = "openai/gpt-oss-120b";
    private static final HttpClient client = HttpClient.newHttpClient();

    public static String webSearch(String query) {
        try {
            String tavilyKey = System.getenv("TAVILY_API_KEY");
            String body = "{\"api_key\":\"" + tavilyKey + "\",\"query\":\"" + query.replace("\"", "\\\"") + "\",\"max_results\":2,\"search_depth\":\"basic\"}";
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.tavily.com/search"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.body();
        } catch (Exception e) {
            return "Search failed: " + e.getMessage();
        }
    }

    public static String calculate(String expression) {
        try {
            String expr = expression.replaceAll("\\s+", "");
            if (expr.contains("+")) {
                String[] p = expr.split("\\+");
                return String.valueOf(Double.parseDouble(p[0]) + Double.parseDouble(p[1]));
            } else if (expr.contains("-")) {
                String[] p = expr.split("-");
                return String.valueOf(Double.parseDouble(p[0]) - Double.parseDouble(p[1]));
            } else if (expr.contains("*")) {
                String[] p = expr.split("\\*");
                return String.valueOf(Double.parseDouble(p[0]) * Double.parseDouble(p[1]));
            } else if (expr.contains("/")) {
                String[] p = expr.split("/");
                return String.valueOf(Double.parseDouble(p[0]) / Double.parseDouble(p[1]));
            }
            return expr;
        } catch (Exception e) {
            return "Calculation failed: " + e.getMessage();
        }
    }
}
