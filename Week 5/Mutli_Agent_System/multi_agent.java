import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * MULTI AGENT (no LangGraph)
 *   manager LLM --decides--> ask_search_llm (web_search only)
 *                        \-> ask_maths_llm  (calculate only)
 */
public class multi_agent {

    private static final Path NOTES_FILE = Paths.get("notes.md");
    private static final int MAX_MANAGER_ROUNDS = 5;

    private static final String SEARCH_PROMPT =
        "You are a search specialist. You only have the web_search tool.\n" +
        "Search each fact ONCE and take the first reasonable number; do not re-verify.\n" +
        "Reply with just those facts,\n" +
        "their exact numbers, and the source URLs. Do not do any maths.";

    private static final String MATHS_PROMPT =
        "You are a maths specialist. You only have the calculate tool.\n" +
        "Use calculate for every step, never compute in your head.\n" +
        "Reply with each step's result and the final number.";

    private static final String MANAGER_PROMPT =
        "You are a manager. You do NOT search or calculate yourself.\n" +
        "Your only job is to decide which helper to send work to:\n" +
        "- ask_search_llm: finds facts on the web.\n" +
        "- ask_maths_llm: does calculations. It cannot search, so always\n" +
        "  put the actual numbers from your notes into its task.\n" +
        "You will be shown your notes file, which contains every helper answer so far.\n" +
        "Send clear, self-contained tasks. You only get 5 rounds, so send independent tasks in the same round.\n" +
        "When your notes contain everything needed, write the final answer to the user\n" +
        "with the numbers and source URLs, and do not call any helper.";

    public static String askSearchLlm(String task) throws Exception {
        return single_agent.askLlm(task, SEARCH_PROMPT, "search_llm");
    }

    public static String askMathsLlm(String task) throws Exception {
        return single_agent.askLlm(task, MATHS_PROMPT, "maths_llm");
    }

    public static void main(String[] args) {
        System.out.println("Multi-Agent System ready. Notes file: " + NOTES_FILE.toAbsolutePath());
        System.out.println("Max manager rounds: " + MAX_MANAGER_ROUNDS);
    }
}
