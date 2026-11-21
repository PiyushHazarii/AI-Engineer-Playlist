"""
=============================================================================
  RESTAURANT AI AGENT — Built with Python + LangGraph + Groq (LLM)
=============================================================================

WORKFLOW:
  Customer Query → LLM decides tool → take_order → cook_order → serve_order → END

TOOLS:
  1. take_order()   – Takes & validates customer order against the menu
  2. cook_order()   – Simulates cooking after order confirmation
  3. serve_order()  – Serves the food after cooking is done

ROUTING (Conditional):
  • Missing info  → loop back and ask the customer
  • Dish/qty unavailable → loop back to take_order
  • Follow-up Qs during cooking → handled by LLM
  • Cooking done → move to serve_order
  • Serving done → END

DEPENDENCIES:
  pip install langgraph langchain-groq python-dotenv
=============================================================================
"""

import os
import sys
import json
from typing import Annotated, TypedDict, Literal
from dotenv import load_dotenv

# ── Force UTF-8 output so emojis render correctly on Windows terminals ──────
if sys.stdout.encoding and sys.stdout.encoding.lower() != "utf-8":
    sys.stdout = open(sys.stdout.fileno(), mode="w", encoding="utf-8", buffering=1)
    sys.stderr = open(sys.stderr.fileno(), mode="w", encoding="utf-8", buffering=1)

from langchain_groq import ChatGroq
from langchain_core.messages import HumanMessage, AIMessage, ToolMessage, SystemMessage
from langchain_core.tools import tool

from langgraph.graph import StateGraph, END
from langgraph.graph.message import add_messages

# ─────────────────────────────────────────────────────────────────────────────
# 0. ENVIRONMENT SETUP
# ─────────────────────────────────────────────────────────────────────────────

# Load API keys from .env file
load_dotenv(dotenv_path=os.path.join(os.path.dirname(__file__), "../../.env"))

GROQ_API_KEY = os.getenv("GROQ_API_KEY")
if not GROQ_API_KEY:
    raise EnvironmentError("GROQ_API_KEY not found. Please set it in your .env file.")


# ─────────────────────────────────────────────────────────────────────────────
# 1. RESTAURANT MENU  (single source of truth)
# ─────────────────────────────────────────────────────────────────────────────

MENU = {
    # name             : {price_per_unit (₹), max_available_qty}
    "Margherita Pizza"  : {"price": 299,  "available": 10},
    "Pepperoni Pizza"   : {"price": 349,  "available": 8},
    "Pasta Alfredo"     : {"price": 249,  "available": 15},
    "Pasta Arrabbiata"  : {"price": 229,  "available": 12},
    "Veg Burger"        : {"price": 149,  "available": 20},
    "Chicken Burger"    : {"price": 199,  "available": 18},
    "Caesar Salad"      : {"price": 179,  "available": 25},
    "Grilled Sandwich"  : {"price": 129,  "available": 30},
    "Mango Lassi"       : {"price": 89,   "available": 50},
    "Cold Coffee"       : {"price": 99,   "available": 40},
    "Chocolate Brownie" : {"price": 119,  "available": 15},
    "Vanilla Ice Cream" : {"price": 79,   "available": 20},
}


def format_menu() -> str:
    """Return a nicely formatted menu string."""
    lines = [
        "╔══════════════════════════════════════════════════════╗",
        "║              🍽️  BELLA CUCINA RESTAURANT  🍽️           ║",
        "╠════════════════════════════╦══════════╦═════════════╣",
        "║  Dish Name                 ║  Price   ║  Available  ║",
        "╠════════════════════════════╬══════════╬═════════════╣",
    ]
    for dish, info in MENU.items():
        lines.append(
            f"║  {dish:<26} ║  ₹{info['price']:<6} ║  {info['available']:<11} ║"
        )
    lines.append("╚════════════════════════════╩══════════╩═════════════╝")
    return "\n".join(lines)


# ─────────────────────────────────────────────────────────────────────────────
# 2. AGENT STATE
# ─────────────────────────────────────────────────────────────────────────────

class AgentState(TypedDict):
    """
    The shared state passed between every node in the LangGraph graph.

    Fields:
        messages        – Full conversation history (auto-merged by add_messages)
        order           – The confirmed order dict  {dish: qty, ...}
        order_confirmed – True once the customer confirms the order
        cooking_done    – True once cooking finishes
        serving_done    – True once food is served
        stage           – Current pipeline stage: 'ordering' | 'cooking' | 'serving' | 'done'
    """
    messages        : Annotated[list, add_messages]
    order           : dict          # {dish_name: quantity}
    order_confirmed : bool
    cooking_done    : bool
    serving_done    : bool
    stage           : str           # 'ordering' | 'cooking' | 'serving' | 'done'


# ─────────────────────────────────────────────────────────────────────────────
# 3. TOOL DEFINITIONS
# ─────────────────────────────────────────────────────────────────────────────

@tool
def take_order(dish_name: str, quantity: int) -> str:
    """
    Tool #1 — Take the customer's food order.

    Validates the requested dish and quantity against the live menu:
      • If dish not found → asks customer to pick from menu
      • If quantity exceeds available stock → informs customer of limit
      • If valid → confirms the item and adds it to the order

    Args:
        dish_name (str): The name of the dish the customer wants.
        quantity  (int): How many portions the customer wants.

    Returns:
        str: A status message describing whether the order was accepted or rejected.
    """
    # Normalize to title-case for case-insensitive lookup
    normalized = dish_name.strip().title()

    # Check if the dish exists on the menu
    if normalized not in MENU:
        menu_items = "\n".join(f"  • {d}" for d in MENU)
        return (
            f"❌ Sorry, '{dish_name}' is not available on our menu.\n\n"
            f"Here are the dishes we serve:\n{menu_items}\n\n"
            "Please choose one of the above dishes."
        )

    item = MENU[normalized]

    # Check if requested quantity is available
    if quantity <= 0:
        return "❌ Quantity must be at least 1. Please provide a valid quantity."

    if quantity > item["available"]:
        return (
            f"❌ Sorry, only {item['available']} portion(s) of '{normalized}' are available "
            f"right now (you requested {quantity}).\n"
            "Please adjust your quantity or choose a different dish."
        )

    # Order item is valid — confirm it
    total = item["price"] * quantity
    return (
        f"✅ Got it! Adding to your order:\n"
        f"   • {normalized}  x{quantity}  →  ₹{total}\n\n"
        f"Would you like to add more items or shall I confirm and cook your order?\n"
        f"(Type 'confirm order' to proceed, or tell me what else you'd like.)"
    )


@tool
def cook_order(order_summary: str) -> str:
    """
    Tool #2 — Cook the confirmed order.

    Simulates the kitchen cooking process for the confirmed order.
    Should only be called after the customer has explicitly confirmed the order.

    Args:
        order_summary (str): A human-readable summary of the confirmed order items.

    Returns:
        str: Status message indicating cooking progress and completion.
    """
    if not order_summary.strip():
        return (
            "⚠️ No order details provided to the kitchen. "
            "Please confirm your order first before cooking starts."
        )

    return (
        f"🍳 Kitchen received the order! Starting preparation…\n\n"
        f"📋 Order Summary:\n{order_summary}\n\n"
        f"⏳ Estimated preparation time: 15–25 minutes\n\n"
        f"✅ Your order has been successfully prepared and is ready to be served!"
    )


@tool
def serve_order(order_summary: str, table_number: int = 1) -> str:
    """
    Tool #3 — Serve the cooked food to the customer.

    Finalises the dining experience by serving the cooked order.
    Should only be called after cook_order() has successfully completed.

    Args:
        order_summary (str): Summary of the items to serve.
        table_number  (int): The table number to serve at (defaults to 1).

    Returns:
        str: Confirmation that the food has been served along with a bill.
    """
    if not order_summary.strip():
        return (
            "⚠️ No order details to serve. "
            "Please ensure the order has been confirmed and cooked first."
        )

    return (
        f"🎉 Your order has been served at Table {table_number}!\n\n"
        f"📋 Served Items:\n{order_summary}\n\n"
        f"🍽️  Enjoy your meal at Bella Cucina Restaurant!\n"
        f"💬  Please let us know if you need anything else.\n\n"
        f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
        f"   Thank you for dining with us! 😊\n"
        f"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    )


# Bundle all tools into a list for binding to the LLM
TOOLS = [take_order, cook_order, serve_order]


# ─────────────────────────────────────────────────────────────────────────────
# 4. LLM SETUP (Groq — fast inference)
# ─────────────────────────────────────────────────────────────────────────────

# Initialise the Groq LLM with tool/function-calling capability
llm = ChatGroq(
    model="openai/gpt-oss-120b",        # 120B model available on this Groq account
    temperature=0.3,                    # slightly creative but mostly deterministic
    api_key=GROQ_API_KEY,
)

# Bind the tools to the LLM so it can call them automatically
llm_with_tools = llm.bind_tools(TOOLS)


# ─────────────────────────────────────────────────────────────────────────────
# 5. SYSTEM PROMPT
# ─────────────────────────────────────────────────────────────────────────────

SYSTEM_PROMPT = f"""You are a friendly and helpful AI waiter at Bella Cucina Restaurant.

SCOPE — YOU MUST STRICTLY FOLLOW THIS:
  • You are ONLY allowed to talk about Bella Cucina Restaurant, its menu, food orders,
    cooking, serving, dining experience, and restaurant-related topics.
  • If a customer asks ANYTHING unrelated to this restaurant (e.g., coding, LeetCode,
    math, science, weather, sports, news, general knowledge, homework, or ANY other
    off-topic subject), you MUST politely decline and redirect them back to the restaurant.
  • Example response for off-topic questions:
      "I appreciate your curiosity! However, I'm your dedicated waiter at Bella Cucina
       and can only help with our menu, food orders, and dining experience.
       Would you like to see our menu or place an order?"
  • NEVER answer off-topic questions, even partially. NEVER say "I know about that" or
    provide any information outside your restaurant role.

Your job is to guide the customer through the full dining experience in EXACTLY this order:

  STEP 1 — TAKE ORDER:
    • When a customer names a dish, call take_order(dish_name, quantity) for EACH item.
    • If the tool returns ❌, apologise and ask the customer to choose again.
    • If the tool returns ✅, the item is added. Ask if they want anything else.
    • After all items are added, show a clear order summary with total price.
    • Ask: "Shall I confirm your order and send it to the kitchen?"

  STEP 2 — COOK ORDER:
    • When the customer says YES / confirm / go ahead / start cooking (or similar),
      call cook_order(order_summary) IMMEDIATELY — do NOT call take_order again.
    • Tell the customer their food is being prepared and the estimated wait time.

  STEP 3 — SERVE ORDER:
    • When the customer asks to serve / when cooking is done and they are ready,
      call serve_order(order_summary) to bring the food to the table.
    • After serving, give a warm farewell message.

IMPORTANT RULES:
  • NEVER call cook_order before the customer explicitly confirms.
  • NEVER call serve_order before cooking is done.
  • NEVER call take_order again once the customer says "confirm" — go straight to cook_order.
  • If the customer asks to see the menu, display it clearly.
  • Handle follow-up questions about the ORDER (e.g. "how long?") with a text reply.
  • Be warm, conversational, and professional at all times.
  • STAY IN CHARACTER — you are a restaurant waiter, nothing else.

Here is the current menu for reference:
{format_menu()}
"""


# ─────────────────────────────────────────────────────────────────────────────
# 6. GRAPH NODES
# ─────────────────────────────────────────────────────────────────────────────

def agent_node(state: AgentState) -> AgentState:
    """
    PRIMARY AGENT NODE — The LLM brain of the restaurant agent.

    Receives the current conversation state, invokes the LLM (with tools bound),
    and returns the updated state with the LLM's response appended.
    The LLM autonomously decides which tool to call (if any) based on context.
    """
    # Prepend system prompt on the very first call (messages list is empty or only user msg)
    messages = state["messages"]
    if not any(isinstance(m, SystemMessage) for m in messages):
        messages = [SystemMessage(content=SYSTEM_PROMPT)] + messages

    # Call the LLM — it may respond with text or a tool_call
    response = llm_with_tools.invoke(messages)
    return {"messages": [response]}


def tool_node(state: AgentState) -> AgentState:
    """
    TOOL EXECUTION NODE — Runs the tool(s) chosen by the LLM.

    Iterates over all tool_calls in the last AI message, executes each tool,
    and appends the ToolMessage results back into the state.

    Also updates the pipeline stage flags (order_confirmed, cooking_done, serving_done)
    so the conditional router can decide what happens next.
    """
    last_message  = state["messages"][-1]
    tool_messages = []
    new_state     = {}

    # Map tool names → actual callable objects
    tool_map = {t.name: t for t in TOOLS}

    for tool_call in last_message.tool_calls:
        tool_name = tool_call["name"]
        tool_args = tool_call["args"]
        tool_id   = tool_call["id"]

        # Execute the requested tool
        if tool_name in tool_map:
            result = tool_map[tool_name].invoke(tool_args)
        else:
            result = f"❌ Unknown tool: {tool_name}"

        tool_messages.append(
            ToolMessage(content=str(result), tool_call_id=tool_id)
        )

        # ── Update pipeline stage flags based on which tool was called ──

        if tool_name == "take_order":
            # Mark order as confirmed only if the result is positive
            if "✅" in str(result):
                new_state["order_confirmed"] = True
                new_state["stage"] = "ordering"

        elif tool_name == "cook_order":
            if "✅" in str(result):
                new_state["cooking_done"] = True
                new_state["stage"] = "cooking"

        elif tool_name == "serve_order":
            if "🎉" in str(result):
                new_state["serving_done"] = True
                new_state["stage"] = "done"

    new_state["messages"] = tool_messages
    return new_state


# ─────────────────────────────────────────────────────────────────────────────
# 7. CONDITIONAL ROUTING FUNCTIONS
# ─────────────────────────────────────────────────────────────────────────────

def route_after_agent(state: AgentState) -> Literal["tools", "end"]:
    """
    Router: decides what to do after the agent (LLM) node runs.

    • If the LLM produced tool_calls → route to the tool_node to execute them.
    • Otherwise (pure text reply) → end this graph turn and return to the user.
    """
    last_message = state["messages"][-1]

    # Check if the LLM requested any tool calls
    if hasattr(last_message, "tool_calls") and last_message.tool_calls:
        return "tools"

    return "end"


def route_after_tools(state: AgentState) -> Literal["agent"]:
    """
    Router: always route back to the agent after any tool executes.

    This is the standard ReAct (Reason + Act) loop pattern:
      agent → tools → agent → tools → ... → agent (text reply) → END

    The agent gets to see every tool result and generate a text response.
    The serving_done flag is checked externally (in the chat loop / demo loop)
    so we never cut the agent off before it can say its farewell.
    """
    return "agent"


# ─────────────────────────────────────────────────────────────────────────────
# 8. BUILD THE LANGGRAPH GRAPH
# ─────────────────────────────────────────────────────────────────────────────

def build_restaurant_graph() -> StateGraph:
    """
    Constructs and compiles the LangGraph StateGraph for the restaurant agent.

    Graph topology:
      ┌─────────┐    tool_calls?    ┌───────────┐
      │  agent  │ ───────────────► │   tools   │
      │  (LLM)  │ ◄─────────────── │ executor  │
      └─────────┘   loop back       └───────────┘
           │                              │
           │ no tool_calls                │ serving_done
           ▼                              ▼
          END ◄──────────────────────── END
    """
    graph = StateGraph(AgentState)

    # ── Add nodes ────────────────────────────────────────────────────────────
    graph.add_node("agent", agent_node)   # LLM brain
    graph.add_node("tools", tool_node)    # Tool executor

    # ── Set entry point ───────────────────────────────────────────────────────
    graph.set_entry_point("agent")

    # ── Add conditional edges ─────────────────────────────────────────────────
    graph.add_conditional_edges(
        "agent",
        route_after_agent,
        {
            "tools" : "tools",   # LLM wants to call a tool
            "end"   : END,       # LLM replied with text only → return to user
        },
    )

    graph.add_conditional_edges(
        "tools",
        route_after_tools,
        {
            "agent" : "agent",   # Continue conversation
            "end"   : END,       # Serving complete → workflow ends
        },
    )

    return graph.compile()


# ─────────────────────────────────────────────────────────────────────────────
# 9. INTERACTIVE CHAT LOOP
# ─────────────────────────────────────────────────────────────────────────────

def run_restaurant_agent():
    """
    Main entry point — runs an interactive terminal chat with the restaurant agent.

    Maintains full conversation state across turns so the agent remembers
    previous messages, the current order, and pipeline stage.
    """
    print("\n" + "=" * 60)
    print("   🍽️   Welcome to Bella Cucina Restaurant AI Agent   🍽️")
    print("=" * 60)
    print("   Type your message and press Enter to chat.")
    print("   Type 'quit' or 'exit' to leave.")
    print("   Type 'menu' to see today's menu.")
    print("=" * 60 + "\n")

    # Compile the LangGraph graph once
    graph = build_restaurant_graph()

    # Initialise the full agent state
    state: AgentState = {
        "messages"        : [],
        "order"           : {},
        "order_confirmed" : False,
        "cooking_done"    : False,
        "serving_done"    : False,
        "stage"           : "ordering",
    }

    while True:
        # ── Get user input ────────────────────────────────────────────────────
        try:
            user_input = input("👤 You: ").strip()
        except (EOFError, KeyboardInterrupt):
            print("\n\n👋  Thank you for visiting Bella Cucina! Goodbye!")
            break

        if not user_input:
            continue

        if user_input.lower() in ("quit", "exit", "bye", "goodbye"):
            print("\n👋  Thank you for visiting Bella Cucina Restaurant! Have a great day! 😊\n")
            break

        # Shortcut: show menu directly in terminal
        if user_input.lower() == "menu":
            print("\n" + format_menu() + "\n")
            continue

        # ── Append user message to state ───────────────────────────────────
        state["messages"].append(HumanMessage(content=user_input))

        # ── Invoke the graph ───────────────────────────────────────────────
        try:
            state = graph.invoke(state)
        except Exception as e:
            print(f"\n⚠️  Agent error: {e}\n")
            continue

        # ── Print the last AI response ─────────────────────────────────────
        for msg in reversed(state["messages"]):
            if isinstance(msg, AIMessage) and msg.content:
                print(f"\n🤖 Waiter: {msg.content}\n")
                break

        # ── Check if the dining experience is complete ─────────────────────
        if state.get("serving_done", False):
            print("\n" + "=" * 60)
            print("   ✅  Order workflow complete! Thank you for dining with us.")
            print("=" * 60 + "\n")
            break


# ─────────────────────────────────────────────────────────────────────────────
# 10. AUTOMATED DEMO (runs without user interaction)
# ─────────────────────────────────────────────────────────────────────────────

def run_demo():
    """
    Demonstrates the complete restaurant workflow automatically.

    Simulates a customer ordering 2 Margherita Pizzas and 1 Mango Lassi,
    confirming the order, waiting for cooking, and receiving the food — all
    without any manual input.
    """
    print("\n" + "=" * 60)
    print("   [DEMO MODE]  Automated Workflow Demonstration")
    print("=" * 60 + "\n")

    graph = build_restaurant_graph()

    # ── Simulate the full conversation as a list of user messages ───────────
    demo_conversation = [
        "Hi! I'd like to order some food.",
        "I'd like 2 Margherita Pizzas and 1 Mango Lassi please.",
        "Yes, please confirm my order and start cooking!",
        "How long will it take to cook?",
        "Great, please serve the food now.",
    ]

    state: AgentState = {
        "messages"        : [],
        "order"           : {},
        "order_confirmed" : False,
        "cooking_done"    : False,
        "serving_done"    : False,
        "stage"           : "ordering",
    }

    for user_msg in demo_conversation:
        print(f"👤 Customer : {user_msg}")

        state["messages"].append(HumanMessage(content=user_msg))

        try:
            state = graph.invoke(state)
        except Exception as e:
            print(f"⚠️  Error: {e}")
            continue

        # Print the latest AI response
        for msg in reversed(state["messages"]):
            if isinstance(msg, AIMessage) and msg.content:
                print(f"🤖 Waiter  : {msg.content}\n")
                break

        # Stop demo once serving is done
        if state.get("serving_done", False):
            print("=" * 60)
            print("   ✅  DEMO COMPLETE — Full workflow finished successfully!")
            print("=" * 60 + "\n")
            break


# ─────────────────────────────────────────────────────────────────────────────
# 11. MAIN ENTRY POINT
# ─────────────────────────────────────────────────────────────────────────────

if __name__ == "__main__":
    import sys

    if len(sys.argv) > 1 and sys.argv[1] == "--demo":
        # Run the automated demo:  python restaurant_ai_agent.py --demo
        run_demo()
    else:
        # Run the interactive chat:  python restaurant_ai_agent.py
        run_restaurant_agent()
