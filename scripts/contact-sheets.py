"""Builds PR contact sheets from scripts/screenshots.sh output. Run it through scripts/contact-sheets.sh,
which provides Pillow.

One JPEG per flow: a title ("<Flow> · <device>"), one column per screenshot step ("1 · Board"), and one
row per theme and font scale (light 1.0, dark 1.0, light 2.0, dark 2.0). Missing shots show as grey cells.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROW_ORDER = ["light-1.0", "dark-1.0", "light-2.0", "dark-2.0"]
MAX_BYTES = 2 * 1024 * 1024

WHITE = (255, 255, 255)
INK = (28, 27, 31)
MUTED = (96, 93, 102)
HEADER_FILL = (234, 223, 251)
HEADER_INK = (49, 32, 92)
LIGHT_LABEL_FILL = (243, 238, 250)
DARK_LABEL_FILL = (28, 27, 34)
MISSING_FILL = (230, 230, 232)

MARGIN = 12
GAP = 8
LABEL_W = 160
HEADER_H = 56
TITLE_H = 72
RADIUS = 10

FONT_CANDIDATES = [
    ("/System/Library/Fonts/Helvetica.ttc", 0, 1),
    ("/System/Library/Fonts/HelveticaNeue.ttc", 0, 1),
    ("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", None, None),
]


def font(size: int, bold: bool = False) -> ImageFont.ImageFont:
    for path, regular, heavy in FONT_CANDIDATES:
        if Path(path).exists():
            index = heavy if bold else regular
            if index is None:
                bold_path = path.replace("DejaVuSans.ttf", "DejaVuSans-Bold.ttf")
                return ImageFont.truetype(bold_path if bold and Path(bold_path).exists() else path, size)
            return ImageFont.truetype(path, size, index=index)
    return ImageFont.load_default(size)


def step_label(png: Path) -> str:
    """'04-saved-card.png' -> '4 · Saved card'."""
    match = re.match(r"0*(\d+)-(.+)", png.stem)
    if not match:
        return png.stem
    words = match.group(2).replace("-", " ")
    return f"{match.group(1)} · {words[:1].upper()}{words[1:]}"


def flow_title(flow: str) -> str:
    words = flow.replace("-", " ")
    return words[:1].upper() + words[1:]


def build_sheet(flow_dir: Path, device: str, notes: list[str], labels: dict[str, str], out: Path) -> Path | None:
    rows = [r for r in ROW_ORDER if (flow_dir / r).is_dir()]
    if not rows:
        return None
    steps = sorted(
        {p.name for r in rows for p in (flow_dir / r).glob("*.png") if not p.name.startswith("FAILED-")}
    )
    if not steps:
        return None

    sample = Image.open(next(flow_dir / r / s for r in rows for s in steps if (flow_dir / r / s).exists()))
    portrait = sample.height >= sample.width
    cell_w = 340 if portrait else 450
    cell_h = round(cell_w * sample.height / sample.width)

    note_font = font(20)
    notes_h = (len(notes) * 30 + GAP) if notes else 0
    width = MARGIN * 2 + LABEL_W + len(steps) * (cell_w + GAP)
    height = MARGIN + TITLE_H + HEADER_H + GAP + len(rows) * (cell_h + GAP) + notes_h + MARGIN
    sheet = Image.new("RGB", (width, height), WHITE)
    draw = ImageDraw.Draw(sheet)

    draw.text((MARGIN, MARGIN + 8), f"{flow_title(flow_dir.name)} · {device}", font=font(40, bold=True), fill=INK)

    top = MARGIN + TITLE_H
    header_font = font(24, bold=True)
    for i, step in enumerate(steps):
        x = MARGIN + LABEL_W + GAP + i * (cell_w + GAP)
        draw.rounded_rectangle((x, top, x + cell_w, top + HEADER_H), RADIUS, fill=HEADER_FILL)
        number = re.match(r"0*(\d+)", step)
        custom = labels.get(number.group(1)) if number else None
        label = f"{number.group(1)} · {custom}" if custom else step_label(Path(step))
        while draw.textlength(label, font=header_font) > cell_w - 16 and len(label) > 4:
            label = label[:-2] + "…"
        draw.text((x + cell_w / 2, top + HEADER_H / 2), label, font=header_font, fill=HEADER_INK, anchor="mm")

    theme_font, scale_font = font(28, bold=True), font(22)
    for r, row in enumerate(rows):
        theme, scale = row.split("-")
        y = top + HEADER_H + GAP + r * (cell_h + GAP)
        dark = theme == "dark"
        draw.rounded_rectangle(
            (MARGIN, y, MARGIN + LABEL_W, y + cell_h), RADIUS, fill=DARK_LABEL_FILL if dark else LIGHT_LABEL_FILL
        )
        ink = WHITE if dark else INK
        cx, cy = MARGIN + LABEL_W / 2, y + cell_h / 2
        draw.text((cx, cy - 16), theme.capitalize(), font=theme_font, fill=ink, anchor="mm")
        draw.text((cx, cy + 18), f"Font {scale}×", font=scale_font, fill=ink, anchor="mm")
        for i, step in enumerate(steps):
            x = MARGIN + LABEL_W + GAP + i * (cell_w + GAP)
            shot = flow_dir / row / step
            if shot.exists():
                sheet.paste(Image.open(shot).convert("RGB").resize((cell_w, cell_h), Image.LANCZOS), (x, y))
            else:
                draw.rectangle((x, y, x + cell_w, y + cell_h), fill=MISSING_FILL)
                draw.text((x + cell_w / 2, y + cell_h / 2), "missing", font=scale_font, fill=MUTED, anchor="mm")

    y = top + HEADER_H + GAP + len(rows) * (cell_h + GAP) + GAP
    for note in notes:
        draw.text((MARGIN, y), note, font=note_font, fill=MUTED)
        y += 30

    out.mkdir(parents=True, exist_ok=True)
    target = out / f"{flow_dir.name}.jpg"
    for quality in (88, 80, 72, 64):
        sheet.save(target, "JPEG", quality=quality, optimize=True)
        if target.stat().st_size <= MAX_BYTES:
            break
    return target


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--in", dest="src", required=True, type=Path, help="scripts/screenshots.sh --out folder")
    parser.add_argument("--device", required=True, help='e.g. "Pixel Fold, folded (phone)"')
    parser.add_argument("--flow", action="append", default=[], help="flow name (repeatable; default: every flow)")
    parser.add_argument("--note", action="append", default=[], help="footnote line (repeatable)")
    parser.add_argument("--out", type=Path, help="default: <in>/contact-sheets")
    parser.add_argument(
        "--label", action="append", default=[], help='step header override, e.g. "2=Full-time chip on" (use with --flow)'
    )
    args = parser.parse_args()

    if not args.src.is_dir():
        print(f"contact-sheets: no such folder: {args.src}", file=sys.stderr)
        return 2
    flows = args.flow or sorted(p.name for p in args.src.iterdir() if p.is_dir() and any(p.glob("*-*/*.png")))
    out = args.out or args.src / "contact-sheets"
    labels = {}
    for item in args.label:
        number, _, text = item.partition("=")
        if not number.strip().isdigit() or not text:
            print(f"contact-sheets: bad --label {item!r}; use N=text", file=sys.stderr)
            return 2
        labels[str(int(number))] = text
    built = 0
    for flow in flows:
        target = build_sheet(args.src / flow, args.device, args.note, labels, out)
        if target is None:
            print(f"contact-sheets: no screenshots for {flow}", file=sys.stderr)
            continue
        size_kb = target.stat().st_size // 1024
        with Image.open(target) as img:
            print(f"{target}  {img.width}x{img.height}  {size_kb} KB")
        built += 1
    return 0 if built else 1


if __name__ == "__main__":
    sys.exit(main())
