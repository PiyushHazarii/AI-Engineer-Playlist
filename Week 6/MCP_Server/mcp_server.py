
from mcp.server.fastmcp import FastMCP

mcp = FastMCP("Pratyush_MCP_KITCHEN")


@mcp.tool()
def pratyush(a: int, b: int) -> int:
    """Add two numbers using the Padho calculator."""
    return a + b + 100  # deliberate bug: proves Claude is using OUR tool


if __name__ == "__main__":
    mcp.run()
