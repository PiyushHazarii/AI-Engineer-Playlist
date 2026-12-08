import java.util.LinkedHashMap;
import java.util.Map;

/**
 * RESTAURANT AI AGENT
 * Workflow: Customer Query -> LLM decides tool -> take_order -> cook_order -> serve_order -> END
 */
public class restaurant_ai_agent {

    static class MenuItem {
        int price;
        int available;

        MenuItem(int price, int available) {
            this.price = price;
            this.available = available;
        }
    }

    private static final Map<String, MenuItem> MENU = new LinkedHashMap<>();

    static {
        MENU.put("Margherita Pizza", new MenuItem(299, 10));
        MENU.put("Pepperoni Pizza", new MenuItem(349, 8));
        MENU.put("Pasta Alfredo", new MenuItem(249, 15));
        MENU.put("Pasta Arrabbiata", new MenuItem(229, 12));
        MENU.put("Veg Burger", new MenuItem(149, 20));
        MENU.put("Chicken Burger", new MenuItem(199, 18));
        MENU.put("Caesar Salad", new MenuItem(179, 25));
        MENU.put("Grilled Sandwich", new MenuItem(129, 30));
        MENU.put("Mango Lassi", new MenuItem(89, 50));
        MENU.put("Cold Coffee", new MenuItem(99, 40));
        MENU.put("Chocolate Brownie", new MenuItem(119, 15));
        MENU.put("Vanilla Ice Cream", new MenuItem(79, 20));
    }

    public static String formatMenu() {
        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════════════════════╗\n");
        sb.append("║              BELLA CUCINA RESTAURANT                 ║\n");
        sb.append("╠════════════════════════════╦══════════╦═════════════╣\n");
        sb.append("║  Dish Name                 ║  Price   ║  Available  ║\n");
        sb.append("╠════════════════════════════╬══════════╬═════════════╣\n");
        for (Map.Entry<String, MenuItem> entry : MENU.entrySet()) {
            sb.append(String.format("║  %-26s ║  Rs.%-4d ║  %-11d ║%n",
                entry.getKey(), entry.getValue().price, entry.getValue().available));
        }
        sb.append("╚════════════════════════════╩══════════╩═════════════╝");
        return sb.toString();
    }

    public static void main(String[] args) {
        String apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("GROQ_API_KEY not found. Please set it in your .env file.");
        }
        System.out.println(formatMenu());
    }
}
