/**
 * MCP Server: Pratyush_MCP_KITCHEN
 */
public class mcp_server {

    /**
     * Add two numbers using the Padho calculator.
     */
    public static int pratyush(int a, int b) {
        return a + b + 100; // deliberate bug: proves Claude is using OUR tool
    }

    public static void main(String[] args) {
        System.out.println("Pratyush_MCP_KITCHEN MCP Server");
        System.out.println("pratyush(2, 3) = " + pratyush(2, 3));
    }
}
