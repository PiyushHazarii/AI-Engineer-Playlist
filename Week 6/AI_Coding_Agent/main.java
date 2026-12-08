/**
 * Mini Coding Agent -- simple bugs theek karta hai
 *
 * 3 tools:
 *   search_files    -> kaunsi files bug se related hain
 *   search_in_file  -> file mein kaunsi lines (line numbers ke saath)
 *   replace_line    -> ek line ko nayi line se badlo
 */
public class main {

    private static final String MODEL = "openai/gpt-oss-120b";
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_STEPS = 10;

    private static final String SYSTEM_PROMPT =
        "You are a coding agent that fixes small bugs in a C++ project.\n" +
        "You can only see and change the code through your tools:\n" +
        "- search_files(keyword): find which files are related to the bug.\n" +
        "- search_in_file(path, keyword): see matching lines with their line numbers.\n" +
        "  An empty keyword shows the whole file.\n" +
        "- replace_line(path, line_number, new_line): replace one whole line.\n\n" +
        "How to work:\n" +
        "1. Find the related file, then read the related code before changing anything.\n" +
        "2. Change as few lines as possible. Fix only the bug the user described.\n" +
        "3. Take line numbers from search_in_file. new_line must be one complete, compiling line of C++.\n" +
        "4. When you are done, reply WITHOUT a tool call: say which line you changed and why, in 1-3 sentences.";

    public static void header(String title) {
        System.out.println("\n============================================================");
        System.out.println(title);
        System.out.println("============================================================");
    }

    public static void main(String[] args) {
        header("Mini Coding Agent (Java)");
        System.out.println("Model: " + MODEL);
        System.out.println("Max attempts: " + MAX_ATTEMPTS + ", Max steps: " + MAX_STEPS);
    }
}
