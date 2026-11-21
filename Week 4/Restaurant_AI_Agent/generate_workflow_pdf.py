"""
generate_workflow_pdf.py
Generates a beautiful, detailed PDF explaining the Restaurant AI Agent workflow.
Run: python generate_workflow_pdf.py
"""

import sys, os
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.units import cm
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.enums import TA_CENTER, TA_LEFT, TA_JUSTIFY
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle,
    HRFlowable, PageBreak, KeepTogether
)
from reportlab.platypus.flowables import Flowable
from reportlab.graphics.shapes import Drawing, Rect, String, Line, Polygon, Circle
from reportlab.graphics import renderPDF
from reportlab.lib.colors import HexColor
from datetime import datetime

# ─────────────────────────── COLOUR PALETTE ──────────────────────────────────
C_DARK_BG    = HexColor("#0F1923")   # deep navy  (page bg feel)
C_PRIMARY    = HexColor("#FF6B35")   # warm orange
C_SECONDARY  = HexColor("#2EC4B6")   # teal
C_ACCENT     = HexColor("#FFD166")   # gold/yellow
C_PURPLE     = HexColor("#9B5DE5")   # violet
C_LIGHT_BG   = HexColor("#F7F9FC")   # near-white card background
C_BORDER     = HexColor("#DDE3EC")   # subtle border
C_TEXT       = HexColor("#1A1A2E")   # dark text
C_MUTED      = HexColor("#6B7A99")   # muted grey
C_WHITE      = colors.white
C_SUCCESS    = HexColor("#06D6A0")   # green
C_ERROR      = HexColor("#EF233C")   # red

W, H = A4   # 595.27 x 841.89 pts

OUTPUT_FILE = os.path.join(os.path.dirname(__file__), "Restaurant_AI_Agent_Workflow.pdf")

# ─────────────────────────── CUSTOM FLOWABLES ────────────────────────────────

class ColoredRect(Flowable):
    """A solid colored rectangle banner."""
    def __init__(self, width, height, fill_color, radius=8):
        super().__init__()
        self.width = width
        self.height = height
        self.fill_color = fill_color
        self.radius = radius

    def draw(self):
        self.canv.setFillColor(self.fill_color)
        self.canv.roundRect(0, 0, self.width, self.height, self.radius, fill=1, stroke=0)


class WorkflowArrow(Flowable):
    """Full-width linear workflow diagram: A -> B -> C -> D -> END."""
    def __init__(self, width=470):
        super().__init__()
        self.width = width
        self.height = 90

    def _arrowhead(self, c, x1, y1, x2, y2, x3, y3, fill_color):
        """Draw a filled triangle arrowhead using canvas paths."""
        c.setFillColor(fill_color)
        c.setStrokeColor(fill_color)
        p = c.beginPath()
        p.moveTo(x1, y1)
        p.lineTo(x2, y2)
        p.lineTo(x3, y3)
        p.close()
        c.drawPath(p, fill=1, stroke=0)

    def draw(self):
        c = self.canv
        steps = [
            ("Customer\nQuery",    C_SECONDARY),
            ("LLM\nAgent",         C_PRIMARY),
            ("take_order\n(Tool)", C_PURPLE),
            ("cook_order\n(Tool)", C_ACCENT),
            ("serve_order\n(Tool)",C_SUCCESS),
            ("END",                C_ERROR),
        ]
        n   = len(steps)
        bw  = 60
        bh  = 44
        gap = (self.width - n * bw) / (n - 1)
        y_top = 70

        for i, (label, col) in enumerate(steps):
            x = i * (bw + gap)
            c.setFillColor(col)
            c.setStrokeColor(C_WHITE)
            c.setLineWidth(1.5)
            c.roundRect(x, y_top - bh, bw, bh, 6, fill=1, stroke=1)
            c.setFillColor(C_WHITE)
            c.setFont("Helvetica-Bold", 7)
            lines = label.split("\n")
            for li, line in enumerate(lines):
                c.drawCentredString(x + bw / 2, y_top - 16 - li * 10, line)
            if i < n - 1:
                ax = x + bw + 2
                ay = y_top - bh / 2
                aw = gap - 4
                c.setStrokeColor(C_MUTED)
                c.setLineWidth(1.5)
                c.line(ax, ay, ax + aw - 6, ay)
                self._arrowhead(c,
                    ax + aw - 6, ay + 4,
                    ax + aw - 6, ay - 4,
                    ax + aw,     ay,
                    C_MUTED)

        # Loop-back dashed annotation
        c.setStrokeColor(C_PRIMARY)
        c.setLineWidth(1.2)
        c.setDash(4, 3)
        c.line(1 * (bw + gap) + bw / 2, y_top - bh - 2,
               2 * (bw + gap) + bw / 2, y_top - bh - 2)
        c.setDash()
        c.setFillColor(C_PRIMARY)
        c.setFont("Helvetica", 6.5)
        c.drawCentredString(1.5 * (bw + gap) + bw / 2, y_top - bh - 11,
                            "loop / retry if invalid")


class ReactLoopDiagram(Flowable):
    """Draws the ReAct loop: agent <-> tools -> END."""
    def __init__(self, width=470):
        super().__init__()
        self.width = width
        self.height = 160

    def _arrowhead(self, c, x1, y1, x2, y2, x3, y3, fill_color):
        c.setFillColor(fill_color)
        p = c.beginPath()
        p.moveTo(x1, y1)
        p.lineTo(x2, y2)
        p.lineTo(x3, y3)
        p.close()
        c.drawPath(p, fill=1, stroke=0)

    def draw(self):
        c = self.canv
        cx = self.width / 2
        agent_x, agent_y = cx - 120, 100
        tools_x, tools_y = cx + 50,  100
        bw, bh = 90, 40

        def box(x, y, label, sublabel, col):
            c.setFillColor(col)
            c.roundRect(x, y - bh, bw, bh, 8, fill=1, stroke=0)
            c.setFillColor(C_WHITE)
            c.setFont("Helvetica-Bold", 9)
            c.drawCentredString(x + bw / 2, y - 18, label)
            c.setFont("Helvetica", 7)
            c.drawCentredString(x + bw / 2, y - 30, sublabel)

        box(agent_x, agent_y, "agent_node", "(LLM Brain)", C_PRIMARY)
        box(tools_x, tools_y, "tool_node",  "(Executor)",  C_PURPLE)

        # Arrow: agent -> tools (tool_calls found)
        c.setStrokeColor(C_SECONDARY)
        c.setLineWidth(2)
        c.line(agent_x + bw, agent_y - 14, tools_x, agent_y - 14)
        self._arrowhead(c,
            tools_x - 1, agent_y - 10,
            tools_x - 1, agent_y - 18,
            tools_x + 8, agent_y - 14,
            C_SECONDARY)
        c.setFont("Helvetica", 7)
        c.setFillColor(C_SECONDARY)
        c.drawCentredString(cx - 15, agent_y - 8, "tool_calls found")

        # Arrow: tools -> agent (always loop back)
        c.setStrokeColor(C_ACCENT)
        c.setLineWidth(2)
        c.line(tools_x, agent_y - 28, agent_x + bw, agent_y - 28)
        self._arrowhead(c,
            agent_x + bw + 1, agent_y - 24,
            agent_x + bw + 1, agent_y - 32,
            agent_x + bw - 8, agent_y - 28,
            C_ACCENT)
        c.setFont("Helvetica", 7)
        c.setFillColor(C_ACCENT)
        c.drawCentredString(cx - 15, agent_y - 36, "always loop back")

        # Arrow: agent -> END (no tool_calls)
        end_x = agent_x - 10
        end_y = agent_y - 80
        c.setStrokeColor(C_ERROR)
        c.setLineWidth(2)
        c.line(agent_x + bw / 2, agent_y - bh, agent_x + bw / 2, end_y + 20)
        self._arrowhead(c,
            agent_x + bw / 2 - 5, end_y + 20,
            agent_x + bw / 2 + 5, end_y + 20,
            agent_x + bw / 2,     end_y + 10,
            C_ERROR)
        # END box
        c.setFillColor(C_ERROR)
        c.roundRect(agent_x + 10, end_y - 18, 70, 28, 6, fill=1, stroke=0)
        c.setFillColor(C_WHITE)
        c.setFont("Helvetica-Bold", 10)
        c.drawCentredString(agent_x + 45, end_y - 8, "END")
        c.setFont("Helvetica", 7)
        c.drawCentredString(agent_x + 45, end_y - 18, "text reply only")

        # Entry arrow (START)
        c.setStrokeColor(C_MUTED)
        c.setLineWidth(1.5)
        c.line(agent_x - 50, agent_y - 20, agent_x, agent_y - 20)
        self._arrowhead(c,
            agent_x - 1, agent_y - 16,
            agent_x - 1, agent_y - 24,
            agent_x + 8, agent_y - 20,
            C_MUTED)
        c.setFont("Helvetica-Oblique", 7)
        c.setFillColor(C_MUTED)
        c.drawCentredString(agent_x - 25, agent_y - 10, "START")


# ─────────────────────────── STYLES ──────────────────────────────────────────

def build_styles():
    base = getSampleStyleSheet()

    styles = {
        "cover_title": ParagraphStyle(
            "cover_title", parent=base["Title"],
            fontSize=32, leading=40,
            textColor=C_WHITE,
            fontName="Helvetica-Bold",
            alignment=TA_CENTER, spaceAfter=8,
        ),
        "cover_sub": ParagraphStyle(
            "cover_sub", parent=base["Normal"],
            fontSize=14, leading=20,
            textColor=HexColor("#B0BEC5"),
            fontName="Helvetica",
            alignment=TA_CENTER, spaceAfter=4,
        ),
        "cover_badge": ParagraphStyle(
            "cover_badge", parent=base["Normal"],
            fontSize=10, leading=14,
            textColor=C_ACCENT,
            fontName="Helvetica-Bold",
            alignment=TA_CENTER,
        ),
        "section_heading": ParagraphStyle(
            "section_heading", parent=base["Heading1"],
            fontSize=16, leading=22,
            textColor=C_PRIMARY,
            fontName="Helvetica-Bold",
            spaceBefore=18, spaceAfter=6,
            borderPad=0,
        ),
        "sub_heading": ParagraphStyle(
            "sub_heading", parent=base["Heading2"],
            fontSize=12, leading=16,
            textColor=C_DARK_BG,
            fontName="Helvetica-Bold",
            spaceBefore=12, spaceAfter=4,
        ),
        "body": ParagraphStyle(
            "body", parent=base["Normal"],
            fontSize=10, leading=16,
            textColor=C_TEXT,
            fontName="Helvetica",
            spaceAfter=6,
            alignment=TA_JUSTIFY,
        ),
        "bullet": ParagraphStyle(
            "bullet", parent=base["Normal"],
            fontSize=10, leading=15,
            textColor=C_TEXT,
            fontName="Helvetica",
            leftIndent=16, spaceAfter=4,
        ),
        "code": ParagraphStyle(
            "code", parent=base["Code"],
            fontSize=8.5, leading=13,
            textColor=HexColor("#E8F4FD"),
            backColor=HexColor("#1E2D3D"),
            fontName="Courier",
            leftIndent=12, rightIndent=12,
            spaceBefore=4, spaceAfter=4,
            borderPad=8,
        ),
        "caption": ParagraphStyle(
            "caption", parent=base["Normal"],
            fontSize=8, leading=12,
            textColor=C_MUTED,
            fontName="Helvetica-Oblique",
            alignment=TA_CENTER, spaceAfter=8,
        ),
        "tool_name": ParagraphStyle(
            "tool_name", parent=base["Normal"],
            fontSize=12, leading=16,
            textColor=C_WHITE,
            fontName="Helvetica-Bold",
        ),
        "note": ParagraphStyle(
            "note", parent=base["Normal"],
            fontSize=9, leading=14,
            textColor=HexColor("#374151"),
            fontName="Helvetica-Oblique",
            leftIndent=10, rightIndent=10,
            spaceAfter=6,
        ),
        "toc_item": ParagraphStyle(
            "toc_item", parent=base["Normal"],
            fontSize=11, leading=18,
            textColor=C_TEXT,
            fontName="Helvetica",
            leftIndent=20,
        ),
    }
    return styles


# ─────────────────────────── PAGE TEMPLATES ──────────────────────────────────

def on_page(canvas, doc):
    """Footer on every page (except cover)."""
    canvas.saveState()
    if doc.page > 1:
        canvas.setFillColor(C_MUTED)
        canvas.setFont("Helvetica", 8)
        canvas.drawString(2 * cm, 1.2 * cm,
                          "Restaurant AI Agent  |  Workflow Documentation")
        canvas.drawRightString(W - 2 * cm, 1.2 * cm, f"Page {doc.page}")
        canvas.setStrokeColor(C_BORDER)
        canvas.setLineWidth(0.5)
        canvas.line(2 * cm, 1.6 * cm, W - 2 * cm, 1.6 * cm)
    canvas.restoreState()


# ─────────────────────────── HELPER BUILDERS ─────────────────────────────────

def divider(color=C_BORDER, thickness=0.8):
    return HRFlowable(width="100%", thickness=thickness,
                      color=color, spaceAfter=10, spaceBefore=4)


def section_label(text, s):
    return [
        Paragraph(text, s["section_heading"]),
        divider(C_PRIMARY, 1.5),
    ]


def colored_table(data, col_widths, header_bg=C_PRIMARY, row_bg=C_LIGHT_BG):
    """Build a styled table with colored header."""
    t = Table(data, colWidths=col_widths)
    style = [
        ("BACKGROUND",  (0, 0), (-1,  0), header_bg),
        ("TEXTCOLOR",   (0, 0), (-1,  0), C_WHITE),
        ("FONTNAME",    (0, 0), (-1,  0), "Helvetica-Bold"),
        ("FONTSIZE",    (0, 0), (-1,  0), 10),
        ("ALIGN",       (0, 0), (-1, -1), "LEFT"),
        ("VALIGN",      (0, 0), (-1, -1), "MIDDLE"),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [C_WHITE, C_LIGHT_BG]),
        ("FONTNAME",    (0, 1), (-1, -1), "Helvetica"),
        ("FONTSIZE",    (0, 1), (-1, -1), 9),
        ("GRID",        (0, 0), (-1, -1), 0.4, C_BORDER),
        ("TOPPADDING",  (0, 0), (-1, -1), 7),
        ("BOTTOMPADDING",(0,0), (-1, -1), 7),
        ("LEFTPADDING", (0, 0), (-1, -1), 10),
    ]
    t.setStyle(TableStyle(style))
    return t


def tool_card(title, color, params_text, returns_text, logic_items, s):
    """Card for each tool section."""
    # Header row
    header = Table([[Paragraph(f"  {title}", s["tool_name"])]], colWidths=[470])
    header.setStyle(TableStyle([
        ("BACKGROUND",   (0, 0), (-1, -1), color),
        ("TOPPADDING",   (0, 0), (-1, -1), 10),
        ("BOTTOMPADDING",(0, 0), (-1, -1), 10),
        ("LEFTPADDING",  (0, 0), (-1, -1), 12),
        ("ROUNDEDCORNERS", [6]),
    ]))

    items = [header, Spacer(1, 6)]
    items.append(Paragraph("<b>Parameters:</b>", s["sub_heading"]))
    items.append(Paragraph(params_text, s["body"]))
    items.append(Paragraph("<b>Returns:</b>", s["sub_heading"]))
    items.append(Paragraph(returns_text, s["body"]))
    items.append(Paragraph("<b>Internal Logic:</b>", s["sub_heading"]))
    for li in logic_items:
        items.append(Paragraph(f"  {li}", s["bullet"]))
    items.append(Spacer(1, 10))
    return items


# ─────────────────────────── PDF CONTENT ─────────────────────────────────────

def build_pdf():
    doc = SimpleDocTemplate(
        OUTPUT_FILE,
        pagesize=A4,
        leftMargin=2 * cm, rightMargin=2 * cm,
        topMargin=2 * cm, bottomMargin=2.2 * cm,
        title="Restaurant AI Agent — Workflow Documentation",
        author="Bella Cucina AI System",
    )

    s = build_styles()
    story = []

    # ══════════════════════════════════════════════════════════════
    #  COVER PAGE
    # ══════════════════════════════════════════════════════════════
    # Dark background banner
    cover_bg = Table(
        [[" "]],
        colWidths=[470], rowHeights=[560]
    )
    cover_bg.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, -1), C_DARK_BG),
        ("ROUNDEDCORNERS", [12]),
    ]))
    story.append(cover_bg)
    story.append(Spacer(1, -560))   # overlay content on top

    # Title block overlaid
    story.append(Spacer(1, 60))
    story.append(Paragraph("🍽  Restaurant AI Agent", s["cover_title"]))
    story.append(Paragraph("Complete Workflow Documentation", s["cover_sub"]))
    story.append(Spacer(1, 20))

    # Badges row
    badges = Table(
        [["  Python  ", "  LangGraph  ", "  Groq LLM  ", "  Tool Calling  "]],
        colWidths=[90, 100, 90, 110]
    )
    badges.setStyle(TableStyle([
        ("BACKGROUND",   (0, 0), (-1, -1), C_PRIMARY),
        ("TEXTCOLOR",    (0, 0), (-1, -1), C_WHITE),
        ("FONTNAME",     (0, 0), (-1, -1), "Helvetica-Bold"),
        ("FONTSIZE",     (0, 0), (-1, -1), 9),
        ("ALIGN",        (0, 0), (-1, -1), "CENTER"),
        ("TOPPADDING",   (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING",(0, 0), (-1, -1), 6),
        ("ROUNDEDCORNERS", [4]),
        ("LEFTPADDING",  (0, 0), (-1, -1), 4),
        ("RIGHTPADDING", (0, 0), (-1, -1), 4),
    ]))
    story.append(badges)
    story.append(Spacer(1, 40))

    # Three-tools summary
    tools_summary = Table(
        [
            [
                Paragraph("<b>take_order()</b><br/>Validates dish &amp; qty against menu", s["cover_badge"]),
                Paragraph("<b>cook_order()</b><br/>Sends confirmed order to kitchen", s["cover_badge"]),
                Paragraph("<b>serve_order()</b><br/>Delivers food after cooking", s["cover_badge"]),
            ]
        ],
        colWidths=[150, 150, 150]
    )
    tools_summary.setStyle(TableStyle([
        ("BACKGROUND",   (0, 0), (0, 0), C_PURPLE),
        ("BACKGROUND",   (1, 0), (1, 0), C_PRIMARY),
        ("BACKGROUND",   (2, 0), (2, 0), C_SUCCESS),
        ("TEXTCOLOR",    (0, 0), (-1, -1), C_WHITE),
        ("ALIGN",        (0, 0), (-1, -1), "CENTER"),
        ("VALIGN",       (0, 0), (-1, -1), "MIDDLE"),
        ("TOPPADDING",   (0, 0), (-1, -1), 14),
        ("BOTTOMPADDING",(0, 0), (-1, -1), 14),
        ("LEFTPADDING",  (0, 0), (-1, -1), 8),
        ("RIGHTPADDING", (0, 0), (-1, -1), 8),
        ("ROUNDEDCORNERS", [6]),
    ]))
    story.append(tools_summary)
    story.append(Spacer(1, 50))

    story.append(Paragraph("Bella Cucina Restaurant", s["cover_sub"]))
    story.append(Paragraph(f"Generated: {datetime.now().strftime('%d %B %Y, %I:%M %p')}", s["cover_badge"]))

    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  TABLE OF CONTENTS
    # ══════════════════════════════════════════════════════════════
    story += section_label("Table of Contents", s)
    toc_items = [
        ("1", "What is this Agent?",             "Overview & Goal"),
        ("2", "High-Level Workflow",              "End-to-end pipeline diagram"),
        ("3", "LangGraph ReAct Loop",             "How the graph nodes connect"),
        ("4", "Agent State (Memory)",             "What data flows between nodes"),
        ("5", "Tool #1 — take_order()",          "Order taking & validation"),
        ("6", "Tool #2 — cook_order()",          "Kitchen cooking process"),
        ("7", "Tool #3 — serve_order()",         "Food delivery & confirmation"),
        ("8", "Conditional Routing Logic",        "How decisions are made"),
        ("9", "LLM & System Prompt",              "Brain behind the agent"),
        ("10","Sample Conversation",              "Demo run step-by-step"),
        ("11","How to Run",                       "Commands to start the agent"),
    ]
    for num, title, desc in toc_items:
        row = Table(
            [[Paragraph(f"<b>{num}.</b>", s["body"]),
              Paragraph(f"<b>{title}</b> — {desc}", s["body"])]],
            colWidths=[30, 440]
        )
        story.append(row)
        story.append(Spacer(1, 2))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 1 — WHAT IS THIS AGENT?
    # ══════════════════════════════════════════════════════════════
    story += section_label("1. What is this Agent?", s)
    story.append(Paragraph(
        "The <b>Restaurant AI Agent</b> is an intelligent conversational system that simulates "
        "a full restaurant ordering experience. It uses a Large Language Model (LLM) as its "
        "reasoning brain and <b>LangGraph</b> to manage the workflow. The agent can take orders, "
        "validate them against a live menu, cook the food, and serve it — all through natural language.",
        s["body"]
    ))
    story.append(Spacer(1, 8))

    overview_data = [
        ["Component", "Technology", "Purpose"],
        ["LLM Brain",     "Groq — openai/gpt-oss-120b", "Understands customer, picks right tool"],
        ["Workflow Graph","LangGraph StateGraph",         "Controls node transitions & routing"],
        ["Tools",         "LangChain @tool decorator",   "take_order, cook_order, serve_order"],
        ["State",         "Python TypedDict",             "Shared memory across all graph nodes"],
        ["API Keys",      "python-dotenv (.env file)",   "Loads GROQ_API_KEY securely"],
    ]
    story.append(colored_table(overview_data, [120, 160, 190], header_bg=C_DARK_BG))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 2 — HIGH-LEVEL WORKFLOW
    # ══════════════════════════════════════════════════════════════
    story += section_label("2. High-Level Workflow", s)
    story.append(Paragraph(
        "The agent processes every customer message through a strict pipeline. "
        "No step is skipped — cooking cannot start without order confirmation, "
        "and serving cannot happen before cooking is done.",
        s["body"]
    ))
    story.append(Spacer(1, 10))
    story.append(WorkflowArrow(width=470))
    story.append(Spacer(1, 4))
    story.append(Paragraph(
        "The dashed line shows the loop-back path when a dish is unavailable or "
        "the customer wants to add more items.", s["caption"]
    ))
    story.append(Spacer(1, 16))

    # Step-by-step table
    steps_data = [
        ["Step", "Trigger", "Tool Called", "Outcome"],
        ["1 — Greet",    "Customer says hi",           "None (text reply)",    "Agent welcomes & shows menu"],
        ["2 — Order",    "Customer names dish + qty",   "take_order()",         "Validates; confirms or retries"],
        ["3 — Confirm",  "Customer says 'yes/confirm'", "cook_order()",         "Sends order to kitchen"],
        ["4 — Follow-up","Q about wait time, etc.",     "None (text reply)",    "Agent answers naturally"],
        ["5 — Serve",    "Customer ready to receive",   "serve_order()",        "Food served; farewell message"],
        ["6 — End",      "serving_done = True",         "—",                    "Workflow terminates"],
    ]
    story.append(colored_table(steps_data, [70, 130, 110, 160], header_bg=C_SECONDARY))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 3 — REACT LOOP
    # ══════════════════════════════════════════════════════════════
    story += section_label("3. LangGraph ReAct Loop (How the Graph Runs)", s)
    story.append(Paragraph(
        "LangGraph builds a <b>StateGraph</b> — a directed graph where each node is a function "
        "that transforms the shared state. The agent uses the classic <b>ReAct (Reason + Act)</b> "
        "loop: the LLM reasons about what to do, calls a tool (Act), sees the result, reasons again, "
        "and so on until it can answer with plain text.",
        s["body"]
    ))
    story.append(Spacer(1, 12))
    story.append(ReactLoopDiagram(width=470))
    story.append(Spacer(1, 6))
    story.append(Paragraph(
        "Orange arrows = tool_calls path.  Gold arrows = loop-back.  Red = END when agent replies with text.",
        s["caption"]
    ))
    story.append(Spacer(1, 14))

    nodes_data = [
        ["Node Name",   "Function",         "What it does"],
        ["agent_node",  "agent_node(state)","Calls the LLM. If LLM picks a tool → go to tool_node. "
                                            "If LLM writes text only → graph ends (return to user)."],
        ["tool_node",   "tool_node(state)", "Executes every tool_call in the last AI message. "
                                            "Updates state flags (order_confirmed, cooking_done, serving_done). "
                                            "Always loops back to agent_node."],
    ]
    story.append(colored_table(nodes_data, [90, 120, 260], header_bg=C_PURPLE))
    story.append(Spacer(1, 14))

    story.append(Paragraph("<b>Conditional Routing in Code:</b>", s["sub_heading"]))
    story.append(Paragraph(
        "graph.add_conditional_edges('agent', route_after_agent, {'tools': 'tools', 'end': END})<br/>"
        "graph.add_conditional_edges('tools', route_after_tools, {'agent': 'agent'})",
        s["code"]
    ))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 4 — AGENT STATE
    # ══════════════════════════════════════════════════════════════
    story += section_label("4. Agent State (Shared Memory)", s)
    story.append(Paragraph(
        "LangGraph passes a <b>single state dictionary</b> between every node. "
        "This is how nodes communicate — no global variables, no databases. "
        "The state is typed using Python's <b>TypedDict</b> for safety.",
        s["body"]
    ))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        "class AgentState(TypedDict):<br/>"
        "    messages        : Annotated[list, add_messages]  # full chat history<br/>"
        "    order           : dict           # {dish_name: quantity}<br/>"
        "    order_confirmed : bool           # True after customer confirms<br/>"
        "    cooking_done    : bool           # True after kitchen finishes<br/>"
        "    serving_done    : bool           # True after food is served<br/>"
        "    stage           : str            # 'ordering'|'cooking'|'serving'|'done'",
        s["code"]
    ))
    story.append(Spacer(1, 10))

    state_data = [
        ["Field",           "Type",   "Set When",                              "Used For"],
        ["messages",        "list",   "Every turn (auto-merged)",              "Full conversation history sent to LLM"],
        ["order",           "dict",   "When customer adds items",              "Tracks {dish: qty} pairs"],
        ["order_confirmed", "bool",   "take_order returns ✅",                 "Prevents premature cooking"],
        ["cooking_done",    "bool",   "cook_order returns ✅",                 "Prevents premature serving"],
        ["serving_done",    "bool",   "serve_order returns 🎉",               "Signals workflow is complete"],
        ["stage",           "str",    "Each tool call",                        "Human-readable pipeline stage"],
    ]
    story.append(colored_table(state_data, [100, 55, 155, 160], header_bg=C_DARK_BG))
    story.append(Spacer(1, 10))
    story.append(Paragraph(
        "Note: The 'messages' field uses LangGraph's add_messages reducer, which "
        "automatically merges new messages into the list instead of overwriting it.",
        s["note"]
    ))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTIONS 5-7 — TOOLS
    # ══════════════════════════════════════════════════════════════
    story += section_label("5. Tool #1 — take_order()", s)
    story.append(Paragraph(
        "This is the first tool the LLM calls whenever a customer mentions food. "
        "It acts as the <b>menu validator and order recorder</b>.",
        s["body"]
    ))
    story += tool_card(
        "take_order(dish_name: str, quantity: int) → str",
        C_PURPLE,
        "<b>dish_name</b> — The dish the customer wants (e.g., 'Margherita Pizza').<br/>"
        "<b>quantity</b>  — Number of portions requested (e.g., 2).",
        "A string message: either ✅ confirmation with price, or ❌ rejection with reason.",
        [
            "✦  Normalize dish name to Title Case for case-insensitive matching.",
            "✦  Check if dish exists in MENU dictionary → if not, return ❌ with full menu list.",
            "✦  Check if quantity > 0 → if not, return ❌ with error.",
            "✦  Check if quantity ≤ MENU[dish]['available'] → if not, return ❌ with available qty.",
            "✦  If all checks pass → compute total price, return ✅ confirmation message.",
            "✦  LLM can call this multiple times — once for each item in the order.",
        ],
        s
    )
    story.append(Paragraph(
        "Example call: take_order('margherita pizza', 2)<br/>"
        "Returns: ✅ Got it! Adding to your order: Margherita Pizza x2 → ₹598",
        s["code"]
    ))

    story.append(Spacer(1, 16))
    story += section_label("6. Tool #2 — cook_order()", s)
    story.append(Paragraph(
        "Called only after the customer explicitly confirms. Simulates the kitchen receiving "
        "and preparing the order. The LLM passes a complete order summary as text.",
        s["body"]
    ))
    story += tool_card(
        "cook_order(order_summary: str) → str",
        C_PRIMARY,
        "<b>order_summary</b> — Full text summary of all confirmed items and quantities.",
        "Kitchen status message: cooking started, estimated time, and ✅ when ready.",
        [
            "✦  Validate that order_summary is not empty.",
            "✦  Simulate kitchen receipt (in real app this would call a Kitchen Display System).",
            "✦  Return cooking confirmation with estimated 15–25 min preparation time.",
            "✦  Return ✅ when preparation is complete → tool_node sets cooking_done = True.",
        ],
        s
    )

    story.append(Spacer(1, 16))
    story += section_label("7. Tool #3 — serve_order()", s)
    story.append(Paragraph(
        "The final tool in the pipeline. Called after cooking is confirmed. Delivers the food "
        "to the customer's table and concludes the dining experience.",
        s["body"]
    ))
    story += tool_card(
        "serve_order(order_summary: str, table_number: int = 1) → str",
        C_SUCCESS,
        "<b>order_summary</b>  — What is being served.<br/>"
        "<b>table_number</b>   — Which table to serve at (default: Table 1).",
        "Served confirmation with 🎉 message and farewell — triggers workflow end.",
        [
            "✦  Validate that order_summary is not empty.",
            "✦  Generate a serving confirmation mentioning the table number.",
            "✦  Include a warm farewell message from Bella Cucina.",
            "✦  Return 🎉 message → tool_node sets serving_done = True.",
            "✦  The main chat loop detects serving_done = True and ends the session.",
        ],
        s
    )
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 8 — ROUTING
    # ══════════════════════════════════════════════════════════════
    story += section_label("8. Conditional Routing Logic", s)
    story.append(Paragraph(
        "LangGraph uses <b>conditional edges</b> — functions that look at the current state "
        "and return a string indicating which node to visit next. This is how the agent "
        "decides whether to call tools, loop back, or end.",
        s["body"]
    ))
    story.append(Spacer(1, 8))

    routing_data = [
        ["Router Function",       "Condition Checked",                    "Returns",  "Goes To"],
        ["route_after_agent()",   "last AI message has tool_calls?",      "tools",    "tool_node"],
        ["route_after_agent()",   "last AI message is plain text",        "end",      "END (return to user)"],
        ["route_after_tools()",   "always (after any tool executes)",     "agent",    "agent_node"],
    ]
    story.append(colored_table(routing_data, [120, 175, 65, 110], header_bg=C_SECONDARY))
    story.append(Spacer(1, 12))

    story.append(Paragraph("<b>route_after_agent — Code:</b>", s["sub_heading"]))
    story.append(Paragraph(
        "def route_after_agent(state):<br/>"
        "    last_msg = state['messages'][-1]<br/>"
        "    if hasattr(last_msg, 'tool_calls') and last_msg.tool_calls:<br/>"
        "        return 'tools'   # LLM wants to call a tool<br/>"
        "    return 'end'         # LLM gave a text reply → return to user",
        s["code"]
    ))
    story.append(Spacer(1, 8))
    story.append(Paragraph("<b>route_after_tools — Code:</b>", s["sub_heading"]))
    story.append(Paragraph(
        "def route_after_tools(state):<br/>"
        "    return 'agent'   # always loop back so agent can reply in text",
        s["code"]
    ))
    story.append(Spacer(1, 10))
    story.append(Paragraph(
        "Why always loop back after tools? Because after executing a tool (e.g., take_order), "
        "the agent needs a chance to read the result and reply to the customer in natural language. "
        "Without this loop, the tool result would never be shown to the user.",
        s["note"]
    ))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 9 — LLM & SYSTEM PROMPT
    # ══════════════════════════════════════════════════════════════
    story += section_label("9. LLM & System Prompt", s)
    story.append(Paragraph(
        "The LLM is <b>Groq's openai/gpt-oss-120b</b> — a 120 billion parameter model "
        "accessed via Groq's ultra-fast inference API. The model has all three tools "
        "<b>bound</b> to it, meaning it can call them like Python functions.",
        s["body"]
    ))
    story.append(Spacer(1, 6))
    story.append(Paragraph(
        "llm = ChatGroq(model='openai/gpt-oss-120b', temperature=0.3, api_key=GROQ_API_KEY)<br/>"
        "llm_with_tools = llm.bind_tools([take_order, cook_order, serve_order])",
        s["code"]
    ))
    story.append(Spacer(1, 10))
    story.append(Paragraph(
        "The <b>System Prompt</b> gives the LLM its persona and strict rules:",
        s["body"]
    ))

    rules = [
        "✦  Call take_order() for EACH item when a customer names dishes.",
        "✦  After all items validated, show a summary and ask for confirmation.",
        "✦  On confirmation ('yes', 'confirm', 'go ahead') → call cook_order() IMMEDIATELY.",
        "✦  NEVER call take_order() again after the customer says confirm.",
        "✦  After cooking, call serve_order() when customer is ready.",
        "✦  Handle follow-up questions (wait time, ingredients) with plain text — no tool needed.",
        "✦  Always be warm, conversational, and professional.",
    ]
    for r in rules:
        story.append(Paragraph(r, s["bullet"]))
    story.append(Spacer(1, 10))
    story.append(Paragraph(
        "The full menu is embedded directly into the system prompt so the LLM always knows "
        "what dishes are available, even before any tool is called.",
        s["note"]
    ))
    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 10 — SAMPLE CONVERSATION
    # ══════════════════════════════════════════════════════════════
    story += section_label("10. Sample Conversation (Demo Run)", s)
    story.append(Paragraph(
        "This is the actual output from running: <b>python restaurant_ai_agent.py --demo</b>",
        s["body"]
    ))
    story.append(Spacer(1, 8))

    conversation = [
        ("Customer", C_SECONDARY,
         "Hi! I'd like to order some food."),
        ("Agent (text reply)", C_MUTED,
         "Hello and welcome to Bella Cucina! I'm happy to take your order. "
         "Feel free to tell me the dishes and quantities you'd like, or let me know "
         "if you'd like to see the menu first."),
        ("Customer", C_SECONDARY,
         "I'd like 2 Margherita Pizzas and 1 Mango Lassi please."),
        ("Agent calls take_order('Margherita Pizza', 2)", C_PURPLE,
         "[Tool Result] ✅ Got it! Margherita Pizza x2 → ₹598"),
        ("Agent calls take_order('Mango Lassi', 1)", C_PURPLE,
         "[Tool Result] ✅ Got it! Mango Lassi x1 → ₹89"),
        ("Agent (text reply)", C_MUTED,
         "Here's your order summary:\n"
         "  • Margherita Pizza x2 → ₹598\n"
         "  • Mango Lassi x1 → ₹89\n"
         "  Total: ₹687\n"
         "Shall I confirm and send it to the kitchen?"),
        ("Customer", C_SECONDARY,
         "Yes, please confirm my order and start cooking!"),
        ("Agent calls cook_order(summary)", C_PRIMARY,
         "[Tool Result] ✅ Kitchen received order! Ready in 15–25 min. "
         "Preparation complete!"),
        ("Agent calls serve_order(summary)", C_SUCCESS,
         "[Tool Result] 🎉 Served at Table 1! Enjoy your meal at Bella Cucina!"),
        ("Agent (text reply)", C_MUTED,
         "Your Margherita Pizzas and Mango Lassi are ready and have been served! "
         "Enjoy your meal!"),
        ("Customer", C_SECONDARY,
         "How long will it take to cook?"),
        ("Agent (text reply — no tool)", C_MUTED,
         "The kitchen estimated 15–25 minutes. Good news — your order is already "
         "done and ready to serve!"),
        ("Customer", C_SECONDARY,
         "Great, please serve the food now."),
        ("Agent (text reply)", C_MUTED,
         "Enjoy your meal! If you need anything else, just let me know. "
         "Have a wonderful time at Bella Cucina! 🍽️"),
    ]

    for speaker, color, text in conversation:
        bubble = Table(
            [[Paragraph(f"<b>{speaker}</b>", s["sub_heading"])],
             [Paragraph(text, s["body"])]],
            colWidths=[470]
        )
        bubble.setStyle(TableStyle([
            ("BACKGROUND",   (0, 0), (-1,  0), color),
            ("BACKGROUND",   (0, 1), (-1, -1), C_LIGHT_BG),
            ("TEXTCOLOR",    (0, 0), (-1,  0), C_WHITE),
            ("LEFTPADDING",  (0, 0), (-1, -1), 12),
            ("RIGHTPADDING", (0, 0), (-1, -1), 12),
            ("TOPPADDING",   (0, 0), (-1, -1), 7),
            ("BOTTOMPADDING",(0, 0), (-1, -1), 7),
            ("ROUNDEDCORNERS", [4]),
        ]))
        story.append(bubble)
        story.append(Spacer(1, 6))

    story.append(PageBreak())

    # ══════════════════════════════════════════════════════════════
    #  SECTION 11 — HOW TO RUN
    # ══════════════════════════════════════════════════════════════
    story += section_label("11. How to Run", s)

    run_data = [
        ["Mode",             "Command",                                          "Description"],
        ["Interactive Chat", "python restaurant_ai_agent.py",                   "Talk to the AI waiter in real-time"],
        ["Demo Mode",        "python restaurant_ai_agent.py --demo",            "Automated 5-turn demonstration"],
        ["View Menu",        "Type 'menu' in interactive mode",                 "Prints the full menu table"],
        ["Exit",             "Type 'quit' or 'exit' in interactive mode",       "Gracefully ends the session"],
    ]
    story.append(colored_table(run_data, [110, 185, 175], header_bg=C_DARK_BG))
    story.append(Spacer(1, 12))

    story.append(Paragraph("<b>Prerequisites & Setup:</b>", s["sub_heading"]))
    prereqs = [
        "✦  Python 3.10+",
        "✦  pip install langgraph langchain-groq python-dotenv langchain-core",
        "✦  .env file at the project root with GROQ_API_KEY=your_key_here",
        "✦  On Windows: set $env:PYTHONUTF8=1 before running to enable emoji output",
    ]
    for p in prereqs:
        story.append(Paragraph(p, s["bullet"]))

    story.append(Spacer(1, 14))
    story.append(Paragraph("<b>File Structure:</b>", s["sub_heading"]))
    story.append(Paragraph(
        "Week 4/Restaurant_AI_Agent/<br/>"
        "    restaurant_ai_agent.py     ← entire agent (single file)<br/>"
        "    Restaurant_AI_Agent_Workflow.pdf  ← this document<br/>"
        ".env                            ← GROQ_API_KEY (project root)",
        s["code"]
    ))

    story.append(Spacer(1, 20))
    divider(C_PRIMARY, 2)
    story.append(Paragraph(
        "Built with Python • LangGraph • Groq LLM • LangChain Tools",
        s["caption"]
    ))
    story.append(Paragraph(
        "Bella Cucina Restaurant AI Agent  |  Week 4 Project",
        s["caption"]
    ))

    # Build PDF
    doc.build(story, onFirstPage=on_page, onLaterPages=on_page)
    print(f"\n PDF generated successfully!\n File: {OUTPUT_FILE}\n")


# ─────────────────────────── ENTRY POINT ─────────────────────────────────────

if __name__ == "__main__":
    build_pdf()
