#!/usr/bin/env python3
"""
Generates Google Play Store publishable image artifacts for Word Unscramble:
  - App icon          512 x 512
  - Feature banner    1024 x 500
  - Phone screenshots 9:16  (1080 x 1920)
  - 7-inch tablet     1200 x 1920 (portrait)
  - 10-inch tablet    1600 x 2560 (portrait)

All output is PNG. Colors and copy mirror the in-app Compose UI (GameScreen.kt).
"""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.dirname(os.path.abspath(__file__))

# ---- Palette (from GameScreen.kt) -------------------------------------------
GRAD_TOP    = (11, 79, 138)     # 0xFF0B4F8A
GRAD_MID    = (31, 111, 184)    # 0xFF1F6FB8
GRAD_BOT    = (129, 196, 255)   # 0xFF81C4FF
YELLOW      = (255, 213, 79)    # 0xFFFFD54F
YELLOW_BRD  = (142, 107, 0)     # 0xFF8E6B00
TILE_TEXT   = (17, 53, 91)      # 0xFF11355B
GREEN       = (46, 204, 113)    # 0xFF2ECC71
PURPLE      = (126, 87, 194)    # 0xFF7E57C2
CARD_BLUE   = (23, 58, 119)     # 0xFF173A77
WHITE       = (255, 255, 255)
NEAR_WHITE  = (234, 244, 255)   # 0xFFEAF4FF

# ---- Fonts ------------------------------------------------------------------
ARIAL_BOLD = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"
ARIAL      = "/System/Library/Fonts/Supplemental/Arial.ttf"
ARIAL_BLK  = "/System/Library/Fonts/Supplemental/Arial Black.ttf"

def font(path, size):
    return ImageFont.truetype(path, size)

def fb(size):  return font(ARIAL_BOLD, size)
def fr(size):  return font(ARIAL, size)
def fblk(size): return font(ARIAL_BLK, size)

# ---- Helpers ----------------------------------------------------------------
def vgradient(w, h, top, mid, bot):
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.5:
            tt = t / 0.5
            c = tuple(int(top[i] + (mid[i] - top[i]) * tt) for i in range(3))
        else:
            tt = (t - 0.5) / 0.5
            c = tuple(int(mid[i] + (bot[i] - mid[i]) * tt) for i in range(3))
        for x in range(w):
            px[x, y] = c
    return img

def rounded(draw, box, radius, fill=None, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)

def center_text(draw, cx, y, text, fnt, fill, anchor="ma"):
    draw.text((cx, y), text, font=fnt, fill=fill, anchor=anchor)

def text_w(draw, text, fnt):
    return draw.textbbox((0, 0), text, font=fnt)[2]

def tile(draw, x, y, size, ch, fnt, used=False):
    r = max(8, size // 4)
    fill = (183, 183, 183) if used else YELLOW
    # subtle shadow
    draw.rounded_rectangle([x + 3, y + 5, x + size + 3, y + size + 5], radius=r,
                           fill=(0, 0, 0, 0) if False else (8, 30, 55))
    draw.rounded_rectangle([x, y, x + size, y + size], radius=r, fill=fill,
                           outline=YELLOW_BRD, width=2)
    bbox = draw.textbbox((0, 0), ch, font=fnt)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    draw.text((x + size / 2 - tw / 2 - bbox[0], y + size / 2 - th / 2 - bbox[1]),
              ch, font=fnt, fill=TILE_TEXT)

def pill_button(draw, box, fill, text, fnt, text_fill):
    rounded(draw, box, radius=(box[3]-box[1])//2 if (box[3]-box[1]) < 80 else 18, fill=fill)
    cx = (box[0] + box[2]) / 2
    cy = (box[1] + box[3]) / 2
    bbox = draw.textbbox((0, 0), text, font=fnt)
    tw, th = bbox[2]-bbox[0], bbox[3]-bbox[1]
    draw.text((cx - tw/2 - bbox[0], cy - th/2 - bbox[1]), text, font=fnt, fill=text_fill)


# =============================================================================
# APP ICON 512 x 512
# =============================================================================
def app_icon():
    S = 512
    img = vgradient(S, S, GRAD_TOP, GRAD_MID, GRAD_BOT).convert("RGBA")
    d = ImageDraw.Draw(img)
    # three jaunty letter tiles spelling W U ?  -> use "WUG" rotated for playfulness
    tiles = ["W", "O", "R"]
    tsize = 150
    gap = 24
    total = tsize * 3 + gap * 2
    start_x = (S - total) // 2
    y = (S - tsize) // 2 - 10
    f = fblk(86)
    angles = [-10, 4, -6]
    for i, ch in enumerate(tiles):
        layer = Image.new("RGBA", (tsize + 40, tsize + 40), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        tile(ld, 20, 20, tsize, ch, f)
        layer = layer.rotate(angles[i], resample=Image.BICUBIC, expand=False)
        img.alpha_composite(layer, (start_x + i * (tsize + gap) - 20, y - 20))
    d = ImageDraw.Draw(img)
    center_text(d, S/2, y + tsize + 40, "UNSCRAMBLE", fblk(40), WHITE)
    img.convert("RGB").save(os.path.join(OUT, "app_icon_512.png"))
    print("app_icon_512.png")


# =============================================================================
# FEATURE BANNER 1024 x 500
# =============================================================================
def feature_banner():
    W, H = 1024, 500
    img = vgradient(W, H, GRAD_TOP, GRAD_MID, GRAD_BOT).convert("RGBA")
    d = ImageDraw.Draw(img)
    # left: title text
    d.text((60, 150), "Word", font=fblk(96), fill=WHITE)
    d.text((60, 250), "Unscramble", font=fblk(96), fill=YELLOW)
    d.text((64, 370), "Unscramble the letters. Beat the clock.",
           font=fb(30), fill=NEAR_WHITE)
    # right: scattered tiles spelling PLAY
    tiles = list("PLAY")
    tsize = 88
    gap = 16
    bx = 590
    by = 150
    f = fblk(52)
    angles = [-8, 6, -5, 9]
    for i, ch in enumerate(tiles):
        layer = Image.new("RGBA", (tsize + 30, tsize + 30), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        tile(ld, 15, 15, tsize, ch, f)
        layer = layer.rotate(angles[i], resample=Image.BICUBIC, expand=False)
        img.alpha_composite(layer, (bx + i * (tsize + gap) - 15, by - 15 + (i % 2) * 18))
    img.convert("RGB").save(os.path.join(OUT, "feature_graphic_1024x500.png"))
    print("feature_graphic_1024x500.png")


# =============================================================================
# GAME SCREENSHOT RENDERER (scales to any width/height)
# =============================================================================
def render_gameplay(W, H, scramble="PLANET", input_word="PLAN", score=120,
                    words_found=4, timer=42, high=260, wrong=False, used=4):
    img = vgradient(W, H, GRAD_TOP, GRAD_MID, GRAD_BOT).convert("RGBA")
    d = ImageDraw.Draw(img)
    s = W / 1080.0          # scale factor relative to 1080 design width
    pad = int(40 * s)

    # top row: words found / score
    d.text((pad, int(60*s)), f"Words found: {words_found}", font=fb(int(40*s)), fill=WHITE)
    sc = f"SCORE: {score}"
    d.text((W - pad - text_w(d, sc, fb(int(40*s))), int(60*s)), sc, font=fb(int(40*s)), fill=WHITE)
    # timer
    center_text(d, W/2, int(130*s), f"Timer: {timer}s", fb(int(42*s)), WHITE)

    # instruction
    center_text(d, W/2, int(220*s), "Find the hidden word using all letters",
                fr(int(34*s)), WHITE)

    # letter tiles row
    n = len(scramble)
    tsize = int(96 * s)
    gap = int(22 * s)
    total = n * tsize + (n - 1) * gap
    # wrap if too wide
    max_w = W - 2 * pad
    per_row = n
    if total > max_w:
        per_row = max(1, int((max_w + gap) // (tsize + gap)))
    tf = fblk(int(46*s))
    ty = int(300 * s)
    row_total = min(per_row, n) * tsize + (min(per_row, n) - 1) * gap
    tx0 = (W - row_total) // 2
    for i, ch in enumerate(scramble):
        col = i % per_row
        row = i // per_row
        if col == 0:
            cnt = min(per_row, n - row * per_row)
            row_total = cnt * tsize + (cnt - 1) * gap
            tx0 = (W - row_total) // 2
        x = tx0 + col * (tsize + gap)
        y = ty + row * (tsize + gap + int(10*s))
        tile(d, x, y, tsize, ch, tf, used=(i < used))
    rows = (n + per_row - 1) // per_row
    after_tiles = ty + rows * (tsize + gap + int(10*s))

    # input field
    fy = after_tiles + int(30*s)
    fh = int(110 * s)
    border = (220, 38, 38) if wrong else WHITE
    rounded(d, [pad, fy, W - pad, fy + fh], radius=int(14*s), outline=border, width=int(4*s))
    d.text((pad + int(30*s), fy + fh/2 - int(28*s)),
           input_word if input_word else "Enter your word",
           font=fb(int(44*s)), fill=WHITE if input_word else (200, 220, 240))

    # on-screen keyboard
    ky = fy + fh + int(40*s)
    d.text((pad, ky), "On-screen keyboard", font=fb(int(34*s)), fill=WHITE)
    ky += int(55*s)
    rows_k = ["QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"]
    kf = fb(int(34*s))
    kgap = int(12 * s)
    kh = int(86 * s)
    for ri, rowk in enumerate(rows_k):
        cnt = len(rowk)
        kw = (W - 2*pad - (cnt - 1) * kgap) / cnt
        # center shorter rows
        rw = cnt * kw + (cnt - 1) * kgap
        x0 = (W - rw) / 2
        for ci, ch in enumerate(rowk):
            x = x0 + ci * (kw + kgap)
            rounded(d, [x, ky, x + kw, ky + kh], radius=int(14*s), fill=PURPLE)
            bbox = d.textbbox((0, 0), ch, font=kf)
            tw, th = bbox[2]-bbox[0], bbox[3]-bbox[1]
            d.text((x + kw/2 - tw/2 - bbox[0], ky + kh/2 - th/2 - bbox[1]), ch, font=kf, fill=WHITE)
        ky += kh + int(12*s)
    # delete / enter
    dw = (W - 2*pad - kgap)
    del_w = dw * 0.4
    ent_w = dw * 0.6
    pill_button(d, [pad, ky, pad + del_w, ky + kh], PURPLE, "DELETE", kf, WHITE)
    pill_button(d, [pad + del_w + kgap, ky, W - pad, ky + kh], PURPLE, "ENTER", kf, WHITE)
    ky += kh + int(30*s)

    # action buttons row: SUBMIT / HINT / DELETE
    bh = int(96 * s)
    bgap = int(16 * s)
    bw = (W - 2*pad - 2*bgap)
    sub_w = bw * 0.4
    hint_w = bw * 0.32
    del_w2 = bw * 0.28
    pill_button(d, [pad, ky, pad+sub_w, ky+bh], GREEN, "SUBMIT", fb(int(36*s)), WHITE)
    pill_button(d, [pad+sub_w+bgap, ky, pad+sub_w+bgap+hint_w, ky+bh], WHITE, "HINT", fb(int(36*s)), (31,111,184))
    pill_button(d, [pad+sub_w+bgap+hint_w+bgap, ky, W-pad, ky+bh], PURPLE, "DELETE", fb(int(34*s)), WHITE)
    ky += bh + int(20*s)

    # new round
    pill_button(d, [pad, ky, W - pad, ky + bh], CARD_BLUE, "New Round", fb(int(36*s)), WHITE)
    ky += bh + int(20*s)

    # high score card
    if ky + bh < H - pad:
        rounded(d, [pad, ky, W - pad, ky + bh], radius=int(18*s), fill=CARD_BLUE)
        d.text((pad + int(30*s), ky + bh/2 - int(26*s)), f"High score: {high}",
               font=fb(int(36*s)), fill=WHITE)
    return img


def render_menu(W, H):
    img = vgradient(W, H, GRAD_TOP, GRAD_MID, GRAD_BOT).convert("RGBA")
    d = ImageDraw.Draw(img)
    s = W / 1080.0
    center_text(d, W/2, int(H*0.18), "Word Unscramble", fblk(int(72*s)), WHITE)
    center_text(d, W/2, int(H*0.18)+int(110*s),
                "Unscramble the letters and find", fr(int(38*s)), NEAR_WHITE)
    center_text(d, W/2, int(H*0.18)+int(160*s),
                "as many words as you can.", fr(int(38*s)), NEAR_WHITE)
    # decorative tiles
    tiles = list("WORD")
    tsize = int(150*s); gap = int(22*s)
    total = len(tiles)*tsize + (len(tiles)-1)*gap
    x0 = (W-total)//2; ty = int(H*0.34)
    tf = fblk(int(72*s))
    for i, ch in enumerate(tiles):
        tile(d, x0+i*(tsize+gap), ty, tsize, ch, tf)
    # play button
    bw = int(W*0.75); bh = int(120*s); bx = (W-bw)//2; by = int(H*0.56)
    pill_button(d, [bx, by, bx+bw, by+bh], GREEN, "PLAY", fb(int(48*s)), WHITE)
    # how to play card
    cy = by + bh + int(60*s)
    cw = int(W*0.86); cx = (W-cw)//2
    ch_h = int(280*s)
    rounded(d, [cx, cy, cx+cw, cy+ch_h], radius=int(20*s), fill=(255,255,255))
    lines = ["Tap the letter tiles to build a word,",
             "enter it in the field, then press Submit.",
             "Each correct word scores points and the",
             "full word gives a bonus."]
    for i, ln in enumerate(lines):
        d.text((cx+int(36*s), cy+int(36*s)+i*int(50*s)), ln, font=fr(int(34*s)), fill=(18,51,90))
    return img


def render_gameover(W, H, score=180, high=260):
    img = vgradient(W, H, GRAD_TOP, GRAD_MID, GRAD_BOT).convert("RGBA")
    d = ImageDraw.Draw(img)
    s = W/1080.0
    center_text(d, W/2, int(H*0.28), "Game Over", fblk(int(80*s)), WHITE)
    center_text(d, W/2, int(H*0.28)+int(140*s), f"Final Score: {score}", fb(int(48*s)), WHITE)
    center_text(d, W/2, int(H*0.28)+int(210*s), f"High Score: {high}", fr(int(40*s)), NEAR_WHITE)
    bw=int(W*0.6); bh=int(120*s); bx=(W-bw)//2; by=int(H*0.6)
    pill_button(d, [bx,by,bx+bw,by+bh], GREEN, "Play Again", fb(int(46*s)), WHITE)
    return img


def save(img, name):
    img.convert("RGB").save(os.path.join(OUT, name))
    print(name)


# =============================================================================
def main():
    app_icon()
    feature_banner()

    # ---- Phone screenshots 9:16 (1080 x 1920) ----
    save(render_gameplay(1080, 1920, scramble="PLANET", input_word="PLAN",
                         score=120, words_found=4, timer=42, used=4),
         "phone_01_gameplay.png")
    save(render_gameplay(1080, 1920, scramble="GARDEN", input_word="GRADE",
                         score=80, words_found=3, timer=51, wrong=True, used=5),
         "phone_02_wrong_answer.png")
    save(render_menu(1080, 1920), "phone_03_menu.png")
    save(render_gameover(1080, 1920, score=180, high=260), "phone_04_gameover.png")

    # ---- 7-inch tablet (1200 x 1920 portrait) ----
    save(render_gameplay(1200, 1920, scramble="HARVEST", input_word="HEART",
                         score=210, words_found=6, timer=38, used=5),
         "tablet7_01_gameplay.png")
    save(render_menu(1200, 1920), "tablet7_02_menu.png")

    # ---- 10-inch tablet (1600 x 2560 portrait) ----
    save(render_gameplay(1600, 2560, scramble="MOUNTAIN", input_word="AMOUNT",
                         score=340, words_found=9, timer=27, used=6),
         "tablet10_01_gameplay.png")
    save(render_menu(1600, 2560), "tablet10_02_menu.png")


if __name__ == "__main__":
    main()
