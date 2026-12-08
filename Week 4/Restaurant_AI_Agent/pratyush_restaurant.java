import java.util.Map;

/**
 * Restaurant order management agent.
 * Flow: user_input -> llm -> order_confirm -> llm -> cook -> llm -> serve -> llm -> END
 */
public class pratyush_restaurant {

    private static final String MODEL = "openai/gpt-oss-120b";

    // MENU (dish -> quantity in stock)
    private static final Map<String, Integer> MENU = Map.of(
        "pizza", 5,
        "burger", 3,
        "biryani", 10,
        "dosa", 2,
        "pasta", 0 // on the menu but sold out
    );

    private static final int ORDER_RETRIES = 3;
    private static final int COOK_RETRIES = 2;
    private static final int SERVE_RETRIES = 2;
    private static final double COOK_SUCCESS_PROB = 0.6;
    private static final double SERVE_SUCCESS_PROB = 0.6;

    public static String findMenuItem(String name) {
        if (name == null) return null;
        String lower = name.trim().toLowerCase();
        if (MENU.containsKey(lower)) {
            return lower;
        }
        for (String key : MENU.keySet()) {
            if (key.contains(lower) || lower.contains(key)) {
                return key;
            }
        }
        return null;
    }

    public static void main(String[] args) {
        System.out.println("Pratyush Restaurant Agent initialized with model: " + MODEL);
        System.out.println("Menu items: " + MENU.keySet());
    }
}
