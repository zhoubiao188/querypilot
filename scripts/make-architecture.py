#!/usr/bin/env python3
"""生成 README / 文章用的架构图（不依赖外部绘图库，只用 Pillow）。"""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "docs" / "architecture.png"

BOLD_PATH = "/System/Library/Fonts/Hiragino Sans GB.ttc"
REG_PATH = "/System/Library/Fonts/Hiragino Sans GB.ttc"

W, H = 1600, 900
BG = "#F6F8FC"
INK = "#0F172A"
MUTED = "#64748B"
ARROW = "#94A3B8"


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(BOLD_PATH, size, index=2 if bold else 0)


def rounded(draw, box, fill, outline, radius=18, width=2):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def arrow(draw, start, end, color=ARROW, width=3, dashed=False):
    x1, y1 = start
    x2, y2 = end
    dx, dy = x2 - x1, y2 - y1
    length = (dx * dx + dy * dy) ** 0.5
    if length == 0:
        return

    if dashed:
        step = 16
        covered = 0.0
        while covered < length - 14:
            a = covered / length
            b = min((covered + 9) / length, 1.0)
            draw.line(
                [(x1 + dx * a, y1 + dy * a), (x1 + dx * b, y1 + dy * b)],
                fill=color,
                width=width,
            )
            covered += step
    else:
        draw.line([start, end], fill=color, width=width)

    ux, uy = dx / length, dy / length
    px, py = -uy, ux
    tip = (x2, y2)
    left = (x2 - ux * 15 + px * 7, y2 - uy * 15 + py * 7)
    right = (x2 - ux * 15 - px * 7, y2 - uy * 15 - py * 7)
    draw.polygon([tip, left, right], fill=color)


def main():
    image = Image.new("RGB", (W, H), BG)
    draw = ImageDraw.Draw(image)

    f_title = font(44, True)
    f_sub = font(20)
    f_box_title = font(26, True)
    f_box_sub = font(16)
    f_row = font(17)
    f_small = font(14)
    f_strip = font(20, True)
    f_footer = font(13)

    draw.text((70, 46), "QueryPilot 架构", font=f_title, fill=INK)
    draw.text(
        (72, 104),
        "中文问题 → 生成 SQL → AST 门禁 → 只读执行 → 结果解读",
        font=f_sub,
        fill=MUTED,
    )

    # React
    rounded(draw, (70, 170, 400, 360), "#EEF2FF", "#C7D2FE")
    draw.text((100, 200), "React 18 UI", font=f_box_title, fill="#3730A3")
    draw.text((100, 244), "提问 / SSE 时间线", font=f_box_sub, fill="#4F46E5")
    draw.text((100, 272), "SQL / 表格 / 审计", font=f_box_sub, fill="#4F46E5")
    draw.text((100, 318), ":5173", font=f_small, fill="#818CF8")

    arrow(draw, (410, 265), (490, 265))

    # Gateway
    rounded(draw, (500, 170, 830, 360), "#ECFEFF", "#A5F3FC")
    draw.text((530, 200), "Spring Cloud Gateway", font=font(23, True), fill="#155E75")
    draw.text((530, 244), "CORS · SSE 透传", font=f_box_sub, fill="#0E7490")
    draw.text((530, 272), "请求日志 · 统一入口", font=f_box_sub, fill="#0E7490")
    draw.text((530, 318), ":8080", font=f_small, fill="#22D3EE")

    arrow(draw, (840, 265), (920, 265))

    # Agent
    rounded(draw, (930, 140, 1530, 500), "#F5F3FF", "#C4B5FD")
    draw.text((965, 170), "Agent Service", font=font(28, True), fill="#4C1D95")
    draw.text((1180, 180), ":8081", font=f_small, fill="#8B5CF6")
    draw.text((965, 210), "显式 Agent Loop · 每一步可审计", font=f_box_sub, fill="#7C3AED")

    rows = [
        "① SchemaService · 只暴露 5 张白名单表",
        "② SqlGenerator · Spring AI / Demo 脚本",
        "③ SqlGuard · AST 门禁 + LIMIT 收紧",
        "④ QueryExecutor · reader 只读 + 3s 超时",
        "⑤ InsightWriter · 基于真实结果解读",
    ]
    for index, row in enumerate(rows):
        y = 242 + index * 48
        rounded(draw, (965, y, 1495, y + 40), "#FFFFFF", "#EDE9FE", radius=10, width=1)
        draw.text((985, y + 20), row, font=f_row, fill="#4C1D95", anchor="lm")

    # LLM
    rounded(draw, (500, 560, 830, 750), "#FFF7ED", "#FED7AA")
    draw.text((530, 590), "OpenAI 兼容模型（可选）", font=font(20, True), fill="#9A3412")
    draw.text((530, 634), "DashScope / DeepSeek / OpenAI", font=f_small, fill="#C2410C")
    draw.text((530, 664), "DEMO_MODE=false 时启用", font=f_small, fill="#C2410C")
    draw.text((530, 706), "无 Key 也能跑 Demo", font=f_small, fill="#EA580C")

    arrow(draw, (925, 430), (835, 640), color="#FB923C", width=2, dashed=True)
    draw.text((852, 520), "调用", font=f_small, fill="#EA580C")

    # Audit
    rounded(draw, (70, 560, 400, 750), "#FFFFFF", "#E2E8F0")
    draw.text((100, 590), "审计与回放", font=font(20, True), fill="#334155")
    draw.text((100, 632), "query_audit 记录：", font=f_small, fill=MUTED)
    draw.text((100, 660), "问题 / SQL / 是否放行", font=f_small, fill=MUTED)
    draw.text((100, 688), "尝试次数 / 行数 / 耗时", font=f_small, fill=MUTED)
    draw.text((100, 716), "脱敏单元格数", font=f_small, fill=MUTED)

    # DB
    rounded(draw, (930, 560, 1530, 750), "#ECFDF5", "#A7F3D0")
    draw.text((965, 588), "H2 内存库（只读演示）", font=font(22, True), fill="#065F46")

    rounded(draw, (960, 630, 1200, 722), "#FFFFFF", "#A7F3D0", radius=12, width=2)
    draw.text((980, 648), "reader 账号", font=font(17, True), fill="#047857")
    draw.text((980, 678), "仅 SELECT 权限", font=f_small, fill="#059669")
    draw.text((980, 700), "业务 5 表", font=f_small, fill="#059669")

    rounded(draw, (1230, 630, 1495, 722), "#FFFFFF", "#E2E8F0", radius=12, width=2)
    draw.text((1250, 648), "admin 账号", font=font(17, True), fill="#475569")
    draw.text((1250, 678), "初始化 / 审计写入", font=f_small, fill=MUTED)
    draw.text((1250, 700), "不对模型开放", font=f_small, fill=MUTED)

    arrow(draw, (1230, 500), (1230, 558), color="#10B981")

    # Security strip
    rounded(draw, (70, 790, 1530, 860), "#ECFDF5", "#A7F3D0", radius=16, width=2)
    draw.text(
        (800, 825),
        "五道门禁：SELECT-only AST · 表/系统 schema 白名单 · LIMIT 200 + 3s 超时 · reader 只读账号 · PII 脱敏",
        font=f_strip,
        fill="#047857",
        anchor="mm",
    )

    draw.text(
        (1530, 880),
        "github.com/zhoubiao188/querypilot",
        font=f_footer,
        fill="#94A3B8",
        anchor="ra",
    )

    OUT.parent.mkdir(parents=True, exist_ok=True)
    image.save(OUT, "PNG", optimize=True)
    print(f"saved {OUT} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
