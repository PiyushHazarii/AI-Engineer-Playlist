from typing import TypedDict
from langgraph.graph import END, StateGraph


# 1. Define the State
class State(TypedDict):
    number: int


# 2. Define the Double Node
def double(state: State) -> dict:
    boardnum = state["number"]

    newnum = boardnum * 2

    print("in double")
    print(newnum)

    return {"number": newnum}


# 3. Define the Finish Node
def finish(state: State) -> dict:
    boardnum = state["number"]

    print("in finish")
    print(boardnum)

    return {"number": boardnum}


# 4. Define the Conditional Decision Function
def decision(state: State) -> str:

    if state["number"] < 100:
        return "double"

    else:
        return "finish"


# 5. Create StateGraph
builder = StateGraph(State)


# 6. Add Nodes
builder.add_node("double", double)
builder.add_node("finish", finish)


# 7. Set Entry Point
builder.set_entry_point("double")


# 8. Add Conditional Edges
builder.add_conditional_edges(
    "double",
    decision,
    {
        "double": "double",
        "finish": "finish"
    }
)


# 9. Connect Finish Node to END
builder.add_edge("finish", END)


# 10. Compile the Graph
graph = builder.compile()


# 11. Execute the Graph
result = graph.invoke({"number": 2})


# 12. Print Final Result
print("Final Result:", result)
