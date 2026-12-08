public class LangGraph {

    // 1. Define the State
    static class State {
        int number;

        State(int number) {
            this.number = number;
        }
    }

    // 2. Define the Double Node
    public static State doubleNode(State state) {
        int boardnum = state.number;
        int newnum = boardnum * 2;
        System.out.println("in double");
        System.out.println(newnum);
        return new State(newnum);
    }

    // 3. Define the Finish Node
    public static State finishNode(State state) {
        int boardnum = state.number;
        System.out.println("in finish");
        System.out.println(boardnum);
        return new State(boardnum);
    }

    // 4. Define the Conditional Decision Function
    public static String decision(State state) {
        if (state.number < 100) {
            return "double";
        } else {
            return "finish";
        }
    }

    // 5-11. Execute the Graph
    public static State runGraph(State state) {
        String current = "double";
        while (true) {
            if ("double".equals(current)) {
                state = doubleNode(state);
                current = decision(state);
            } else if ("finish".equals(current)) {
                state = finishNode(state);
                break;
            }
        }
        return state;
    }

    public static void main(String[] args) {
        State result = runGraph(new State(2));
        System.out.println("Final Result: {number=" + result.number + "}");
    }
}
