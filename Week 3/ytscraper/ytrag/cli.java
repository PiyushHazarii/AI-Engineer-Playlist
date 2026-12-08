package ytrag;

/**
 * CLI entrypoint for ytrag.
 * Commands: langtest, ingest, ask, search, reindex, stats, eval, serve.
 */
public class cli {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: ytrag <command> [options]");
            System.out.println("Commands: langtest, ingest, ask, search, reindex, stats, eval, serve");
            return;
        }

        String command = args[0];
        try {
            switch (command) {
                case "stats":
                    System.out.println(index.stats());
                    break;
                case "search":
                    if (args.length > 1) {
                        System.out.println(answer.searchOnly(args[1], config.TOP_K));
                    }
                    break;
                case "ask":
                    if (args.length > 1) {
                        System.out.println(answer.answerQuestion(args[1], config.TOP_K));
                    }
                    break;
                case "eval":
                    evaluate.runEval(evaluate.DEFAULT_GOLDEN, config.TOP_K);
                    break;
                case "serve":
                    api.main.main(new String[]{});
                    break;
                default:
                    System.out.println("Command '" + command + "' invoked.");
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
