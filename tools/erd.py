# Рисует ER-диаграмму (crow's foot) для схемы библиотеки.
# Запуск: python erd.py <выходной png>

import sys
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1] if len(sys.argv) > 1 else r"D:\DostoevskyLibrary\docs\er-diagram.png"

W, H = 2230, 1150
PAPER = (251, 249, 244)
INK = (33, 30, 25)
MUTED = (122, 117, 106)
LINE = (138, 132, 120)
BORDER = (214, 207, 194)
ACCENT = (30, 77, 59)
WHITE = (255, 255, 255)
BADGE_PK = (30, 77, 59)
BADGE_FK = (154, 99, 24)
BADGE_UQ = (110, 106, 96)

FONT = r"C:\Windows\Fonts\segoeui.ttf"
FONT_B = r"C:\Windows\Fonts\segoeuib.ttf"

f_title = ImageFont.truetype(FONT_B, 30)
f_sub = ImageFont.truetype(FONT, 17)
f_head = ImageFont.truetype(FONT_B, 19)
f_head_ru = ImageFont.truetype(FONT, 14)
f_col = ImageFont.truetype(FONT, 16)
f_col_b = ImageFont.truetype(FONT_B, 16)
f_type = ImageFont.truetype(FONT, 14)
f_badge = ImageFont.truetype(FONT_B, 12)
f_legend = ImageFont.truetype(FONT, 15)

BOX_W = 430
HEAD_H = 42
ROW_H = 27

TABLES = [
    dict(name="authors", ru="авторы", x=60, y=140, cols=[
        ("author_id", "INT", "PK"),
        ("full_name", "VARCHAR(150)", ""),
    ]),
    dict(name="books", ru="книги", x=620, y=140, cols=[
        ("isbn", "CHAR(13)", "PK"),
        ("title", "VARCHAR(255)", ""),
        ("year", "YEAR", ""),
        ("publisher", "VARCHAR(100)", ""),
        ("series", "VARCHAR(100)", ""),
        ("language", "VARCHAR(30)", ""),
        ("genre", "VARCHAR(50)", ""),
        ("classification", "VARCHAR(30)", ""),
        ("author_id", "INT", "FK"),
    ]),
    dict(name="book_copies", ru="экземпляры", x=1180, y=140, cols=[
        ("copy_id", "INT", "PK"),
        ("isbn", "CHAR(13)", "FK"),
        ("inventory_number", "VARCHAR(30)", "UQ"),
        ("status", "VARCHAR(20)", ""),
    ]),
    dict(name="readers", ru="читатели", x=1740, y=140, cols=[
        ("reader_id", "INT", "PK"),
        ("full_name", "VARCHAR(100)", ""),
        ("phone", "VARCHAR(25)", ""),
        ("email", "VARCHAR(100)", ""),
        ("reader_type", "VARCHAR(30)", ""),
        ("student_ticket", "VARCHAR(30)", ""),
        ("study_form", "VARCHAR(30)", ""),
        ("login", "VARCHAR(45)", "UQ"),
        ("password_hash", "VARCHAR(255)", ""),
    ]),
    dict(name="library_staff", ru="сотрудники", x=1180, y=560, cols=[
        ("staff_id", "INT", "PK"),
        ("full_name", "VARCHAR(100)", ""),
        ("position", "VARCHAR(45)", ""),
        ("login", "VARCHAR(45)", "UQ"),
        ("password_hash", "VARCHAR(255)", ""),
    ]),
    dict(name="loans", ru="выдачи", x=1740, y=560, cols=[
        ("loan_id", "INT", "PK"),
        ("reader_id", "INT", "FK"),
        ("copy_id", "INT", "FK"),
        ("staff_id", "INT", "FK"),
        ("issue_date", "DATE", ""),
        ("planned_return_date", "DATE", ""),
        ("actual_return_date", "DATE", ""),
        ("issue_hall_id", "INT", "FK"),
        ("return_hall_id", "INT", "FK"),
    ]),
    dict(name="halls", ru="залы", x=1180, y=940, cols=[
        ("hall_id", "INT", "PK"),
        ("name", "VARCHAR(45)", ""),
    ]),
]

# (точки ломаной, где первая точка — у «родителя», последняя — у «ребёнка»)
LINKS = [
    [(490, 192), (620, 192)],                                    # authors -> books
    [(1050, 192), (1180, 192)],                                  # books -> book_copies
    [(1395, 298), (1395, 500), (1800, 500), (1800, 560)],        # book_copies -> loans
    [(1955, 433), (1955, 560)],                                  # readers -> loans
    [(1610, 620), (1740, 620)],                                  # library_staff -> loans
    [(1610, 975), (1800, 975), (1800, 853)],                     # halls -> loans (выдача)
    [(1610, 1005), (1840, 1005), (1840, 853)],                   # halls -> loans (возврат)
]


def box_height(table):
    return HEAD_H + ROW_H * len(table["cols"]) + 8


def draw_many(draw, tip, prev):
    x1, y1 = tip
    x0, y0 = prev
    if abs(x1 - x0) >= abs(y1 - y0):
        sign = 1 if x1 > x0 else -1
        base_x = x1 - sign * 17
        for dy in (-9, 0, 9):
            draw.line([(base_x, y1), (x1, y1 + dy)], fill=LINE, width=2)
    else:
        sign = 1 if y1 > y0 else -1
        base_y = y1 - sign * 17
        for dx in (-9, 0, 9):
            draw.line([(x1 + dx, y1), (x1, base_y)], fill=LINE, width=2)


def draw_one(draw, start, nxt):
    x0, y0 = start
    x1, y1 = nxt
    if abs(x1 - x0) >= abs(y1 - y0):
        sign = 1 if x1 > x0 else -1
        x = x0 + sign * 13
        draw.line([(x, y0 - 8), (x, y0 + 8)], fill=LINE, width=2)
    else:
        sign = 1 if y1 > y0 else -1
        y = y0 + sign * 13
        draw.line([(x0 - 8, y), (x0 + 8, y)], fill=LINE, width=2)


def draw_table(draw, table):
    x, y = table["x"], table["y"]
    h = box_height(table)
    draw.rounded_rectangle((x, y, x + BOX_W, y + h), radius=12,
                           fill=WHITE, outline=BORDER, width=1)
    draw.rounded_rectangle((x, y, x + BOX_W, y + HEAD_H), radius=12,
                           fill=ACCENT, corners=(True, True, False, False))
    draw.text((x + 14, y + 10), table["name"], font=f_head, fill=WHITE)
    name_w = draw.textlength(table["name"], font=f_head)
    draw.text((x + 20 + name_w, y + 15), table["ru"], font=f_head_ru, fill=(198, 220, 209))

    for i, (col, ctype, key) in enumerate(table["cols"]):
        row_y = y + HEAD_H + 5 + i * ROW_H
        if i:
            draw.line([(x + 1, row_y - 5), (x + BOX_W - 1, row_y - 5)],
                      fill=(238, 234, 225), width=1)
        if key:
            badge = {"PK": BADGE_PK, "FK": BADGE_FK, "UQ": BADGE_UQ}[key]
            draw.text((x + 12, row_y + 4), key, font=f_badge, fill=badge)
        name_font = f_col_b if key == "PK" else f_col
        draw.text((x + 44, row_y + 2), col, font=name_font, fill=INK)
        type_w = draw.textlength(ctype, font=f_type)
        draw.text((x + BOX_W - 12 - type_w, row_y + 5), ctype, font=f_type, fill=MUTED)


image = Image.new("RGB", (W, H), PAPER)
draw = ImageDraw.Draw(image)

draw.text((60, 34), "ER-диаграмма — Библиотека им. Ф. М. Достоевского", font=f_title, fill=INK)
draw.text((60, 78), "7 таблиц · InnoDB · utf8mb4 · MySQL 5.5+ · схема database/schema.sql",
          font=f_sub, fill=MUTED)

for points in LINKS:
    draw.line(points, fill=LINE, width=2, joint="curve")
for points in LINKS:
    draw_one(draw, points[0], points[1])
    draw_many(draw, points[-1], points[-2])

for table in TABLES:
    draw_table(draw, table)

# подписи к двум связям залов — чтобы не путать выдачу и возврат
draw.text((1630, 950), "выдача", font=f_badge, fill=MUTED)
draw.text((1630, 1018), "возврат", font=f_badge, fill=MUTED)

legend_y = 1092
draw.line([(60, legend_y), (170, legend_y)], fill=LINE, width=2)
draw_one(draw, (60, legend_y), (170, legend_y))
draw_many(draw, (170, legend_y), (60, legend_y))
draw.text((190, legend_y - 10), "связь «один ко многим» (1 : ∞): у одной книги много экземпляров",
          font=f_legend, fill=MUTED)
draw.text((60, legend_y + 26),
          "PK — первичный ключ · FK — внешний ключ · UQ — уникальное значение",
          font=f_legend, fill=MUTED)

image.save(OUT)
print("saved:", OUT, image.size)
