#!/usr/bin/env python3
"""
ColorKids template generator — single source of truth for all line-art templates.

Writes app/src/main/assets/templates.json which the Android app loads at runtime.
Also renders preview contact sheets (one per category) so the art can be QA'd
visually before shipping.

Shape encoding (compact JSON arrays), all coordinates in a 1000x1000 space,
y pointing down, 0 deg = 3 o'clock, angles increase clockwise:
  ["c", cx, cy, r]                          circle
  ["e", cx, cy, rx, ry, rotDeg]               ellipse outline (rot about its center)
  ["a", cx, cy, rx, ry, startDeg, sweepDeg]  elliptical arc
  ["l", x1, y1, x2, y2]                       line
  ["pl", closed, x1,y1,x2,y2,...]             straight polyline / polygon
  ["cu", closed, x1,y1,x2,y2,...]             smooth curve through points
                                               (quadratic through midpoints)
"""
import json, math, os, sys
from PIL import Image, ImageDraw

# ---------- shape helpers ----------
def C(cx, cy, r):               return ["c", cx, cy, r]
def E(cx, cy, rx, ry, rot=0):   return ["e", cx, cy, rx, ry, rot]
def A(cx, cy, rx, ry, a0, sw):  return ["a", cx, cy, rx, ry, a0, sw]
def L(x1, y1, x2, y2):          return ["l", x1, y1, x2, y2]
def PL(closed, *pts):           return ["pl", 1 if closed else 0] + list(pts)
def CU(closed, *pts):           return ["cu", 1 if closed else 0] + list(pts)

def MX(shapes):
    """Mirror a list of shapes across the vertical axis x=500."""
    out = []
    for s in shapes:
        t = s[0]
        if t == "c":
            out.append(["c", 1000 - s[1], s[2], s[3]])
        elif t == "e":
            out.append(["e", 1000 - s[1], s[2], s[3], s[4], -s[5]])
        elif t == "a":
            out.append(["a", 1000 - s[1], s[2], s[3], 180 - s[5] - s[6], s[6]])
        elif t == "l":
            out.append(["l", 1000 - s[1], s[2], 1000 - s[3], s[4]])
        elif t in ("pl", "cu"):
            closed = s[1]
            xy = [(s[2 + 2 * i], s[3 + 2 * i]) for i in range((len(s) - 2) // 2)]
            mp = [(1000 - x, y) for x, y in reversed(xy)]
            out.append([t, closed] + [c for p in mp for c in p])
    return out

def BOTH(shapes):
    return list(shapes) + MX(list(shapes))

def ring_ellipses(cx, cy, radius, n, rx, ry, start=-90):
    """n ellipse 'petals' arranged around a point, each rotated to face outward"""
    out = []
    for k in range(n):
        a = start + k * 360.0 / n
        ar = math.radians(a)
        out.append(E(cx + radius * math.cos(ar), cy + radius * math.sin(ar), rx, ry, a))
    return out

def ring_polys(cx, cy, r_in, r_out, n, half_width_deg, start=-90):
    """n pointed petals (triangles) around a point"""
    out = []
    for k in range(n):
        a = start + k * 360.0 / n
        a1 = math.radians(a - half_width_deg)
        a2 = math.radians(a + half_width_deg)
        am = math.radians(a)
        out.append(PL(1,
                      cx + r_in * math.cos(a1), cy + r_in * math.sin(a1),
                      cx + r_out * math.cos(am), cy + r_out * math.sin(am),
                      cx + r_in * math.cos(a2), cy + r_in * math.sin(a2)))
    return out

def rays(cx, cy, r_in, r_out, n, start=0):
    return [L(cx + r_in * math.cos(math.radians(start + k * 360.0 / n)),
              cy + r_in * math.sin(math.radians(start + k * 360.0 / n)),
              cx + r_out * math.cos(math.radians(start + k * 360.0 / n)),
              cy + r_out * math.sin(math.radians(start + k * 360.0 / n)))
            for k in range(n)]

TEMPLATES = {}

def add(cat_id, tid, name, emoji, steps):
    TEMPLATES[tid] = {"id": tid, "name": name, "emoji": emoji,
                      "category": cat_id, "steps": steps}

# ================= ANIMALS =================
add("animals", "cat", "Cat", "🐱", [
    [C(500, 560, 270)],
    [PL(1, 310, 390, 355, 180, 475, 315), PL(1, 690, 390, 645, 180, 525, 315)],
    [C(400, 510, 26), C(600, 510, 26), PL(1, 468, 600, 532, 600, 500, 640)],
    [L(300, 570, 170, 545), L(300, 615, 170, 635),
     L(700, 570, 830, 545), L(700, 615, 830, 635),
     A(455, 650, 45, 35, 10, 160), A(545, 650, 45, 35, 10, 160)],
])
add("animals", "dog", "Dog", "🐶", [
    [C(500, 470, 250)],
    [E(255, 540, 75, 150, 10), E(745, 540, 75, 150, -10)],
    [E(500, 610, 135, 85), C(500, 560, 40)],
    [C(405, 440, 26), C(595, 440, 26), A(500, 660, 42, 55, 15, 150)],
])
add("animals", "rabbit", "Rabbit", "🐰", [
    [C(500, 580, 250)],
    [E(415, 230, 62, 175, -8), E(585, 230, 62, 175, 8)],
    [C(410, 540, 26), C(590, 540, 26), PL(1, 472, 610, 528, 610, 500, 648)],
    [L(500, 648, 500, 690), A(458, 690, 42, 32, 10, 160), A(542, 690, 42, 32, 10, 160),
     L(300, 590, 180, 570), L(300, 630, 180, 650),
     L(700, 590, 820, 570), L(700, 630, 820, 650)],
])
add("animals", "fish", "Fish", "🐟", [
    [E(430, 520, 270, 175)],
    [PL(1, 680, 520, 890, 380, 840, 520, 890, 660), A(200, 520, 50, 60, -70, 140)],
    [C(280, 470, 30), A(430, 350, 130, 90, 180, 180)],
    [A(355, 520, 42, 95, -55, 110), C(150, 300, 26), C(205, 205, 18), C(120, 180, 14)],
])
add("animals", "turtle", "Turtle", "🐢", [
    [E(500, 520, 290, 200)],                                    # shell
    [E(500, 520, 165, 100), L(345, 480, 405, 452), L(655, 480, 595, 452),
     L(345, 565, 405, 592), L(655, 565, 595, 592)],               # shell pattern
    [C(845, 462, 80), C(866, 438, 15)],                           # head + eye
    [A(330, 708, 52, 44, 0, 180), A(500, 716, 52, 44, 0, 180), A(670, 708, 52, 44, 0, 180),
     A(212, 540, 42, 58, 90, 180)],                                # leg bumps + tail
])
add("animals", "elephant", "Elephant", "🐘", [
    [C(500, 430, 215)],                                          # head
    [E(235, 455, 95, 165, -8), E(765, 455, 95, 165, 8)],          # big floppy ears
    [CU(0, 500, 600, 488, 700, 495, 790, 540, 852, 615, 850, 650, 800)],  # trunk curl
    [C(420, 390, 24), C(580, 390, 24), A(500, 465, 42, 30, 15, 150)],
])
add("animals", "bear", "Bear", "🐻", [
    [C(500, 530, 240)],
    [C(330, 330, 95), C(670, 330, 95)],
    [E(500, 620, 125, 82), C(500, 578, 38)],
    [C(405, 480, 25), C(595, 480, 25), L(500, 616, 500, 660),
     A(458, 662, 42, 32, 10, 160), A(542, 662, 42, 32, 10, 160)],
])
add("animals", "octopus", "Octopus", "🐙", [
    [CU(1, 260, 620, 265, 430, 500, 290, 740, 430, 740, 620)],
    [CU(0, 260, 620, 320, 730, 390, 640, 460, 740, 530, 630, 600, 730, 670, 640, 740, 730)],
    [C(420, 470, 30), C(580, 470, 30), A(500, 530, 52, 42, 15, 150)],
    [C(330, 690, 16), C(455, 700, 16), C(580, 690, 16), C(700, 700, 16)],
])

# ================= BIRDS =================
add("birds", "bird", "Bird", "🐦", [
    [E(450, 560, 230, 190), C(655, 380, 110)],
    [PL(1, 755, 360, 865, 395, 750, 425), L(235, 530, 115, 470),
     L(230, 585, 105, 570), L(245, 635, 130, 680)],
    [A(440, 570, 115, 85, 170, 200), C(685, 360, 20)],
    [L(420, 748, 415, 840), L(520, 742, 525, 840),
     L(390, 845, 445, 845), L(500, 845, 555, 845), A(600, 290, 60, 50, 200, 120)],
])
add("birds", "duck", "Duck", "🦆", [
    [E(450, 580, 240, 150), C(695, 400, 100)],
    [E(815, 415, 85, 42, 8), L(230, 555, 140, 505)],
    [C(715, 375, 18), A(430, 570, 125, 85, 5, 170)],
    [CU(0, 170, 740, 260, 715, 350, 740, 440, 715, 530, 740), L(300, 740, 360, 740)],
])
add("birds", "owl", "Owl", "🦉", [
    [E(500, 540, 250, 290)],
    [PL(1, 290, 320, 330, 205, 405, 300), PL(1, 710, 320, 670, 205, 595, 300),
     C(395, 430, 88), C(605, 430, 88)],
    [C(395, 430, 28), C(605, 430, 28), PL(1, 478, 480, 522, 480, 500, 555)],
    [A(410, 690, 52, 40, 10, 160), A(500, 700, 52, 40, 10, 160), A(590, 690, 52, 40, 10, 160),
     A(255, 580, 55, 150, 100, 160), A(745, 580, 55, 150, 280, 160),
     L(380, 880, 380, 830), L(620, 880, 620, 830), L(300, 890, 700, 890)],
])
add("birds", "penguin", "Penguin", "🐧", [
    [E(500, 520, 235, 300)],
    [E(500, 570, 150, 215), C(430, 380, 22), C(570, 380, 22)],
    [PL(1, 468, 430, 532, 430, 500, 495), A(270, 570, 52, 150, 100, 160), A(730, 570, 52, 150, 280, 160)],
    [PL(1, 420, 815, 380, 870, 470, 860), PL(1, 580, 815, 620, 870, 530, 860), L(240, 890, 760, 890)],
])
add("birds", "flamingo", "Flamingo", "🦩", [
    [E(540, 560, 215, 140, -6)],                                             # body
    [CU(0, 690, 470, 765, 385, 740, 290, 655, 240, 590, 255, 555, 340)],     # S-neck
    [C(555, 280, 58), PL(1, 512, 292, 395, 335, 505, 348), C(572, 262, 13)], # head, beak, eye
    [A(540, 560, 125, 85, 160, 220), L(555, 692, 555, 900), L(515, 900, 595, 900),
     CU(0, 630, 688, 695, 765, 640, 825)],                                     # wing, leg, bent leg
])
add("birds", "peacock", "Peacock", "🦚", [
    [E(500, 640, 95, 130), C(500, 415, 56), L(468, 545, 482, 462), L(532, 545, 518, 462)],  # body+head+neck
    [L(500, 362, 500, 305), L(462, 372, 432, 322), L(538, 372, 568, 322),
     C(500, 292, 13), C(428, 308, 13), C(572, 308, 13)],                            # crest
    [A(500, 620, 345, 345, 180, 180), A(500, 620, 255, 255, 180, 180)],              # fan arcs
    [C(500 + 345 * math.cos(math.radians(a)), 620 + 345 * math.sin(math.radians(a)), 40)
     for a in (192, 224, 256, 288, 320, 352)] +
    [C(500 + 345 * math.cos(math.radians(a)), 620 + 345 * math.sin(math.radians(a)), 15)
     for a in (192, 224, 256, 288, 320, 352)] +
    [PL(1, 460, 420, 412, 436, 460, 452), C(522, 402, 11),                          # beak + eye
     L(465, 762, 458, 830), L(535, 762, 542, 830), L(430, 830, 480, 830), L(520, 830, 570, 830)],  # legs
])
add("birds", "hen", "Hen", "🐔", [
    [E(470, 570, 235, 170)],
    [C(690, 405, 92), A(645, 305, 32, 32, 180, 180), A(695, 292, 34, 34, 180, 180), A(748, 310, 30, 30, 180, 180)],
    [PL(1, 775, 400, 855, 425, 770, 450), A(760, 480, 26, 34, 0, 180), C(705, 390, 16)],
    [A(450, 570, 115, 80, 5, 170), A(255, 520, 65, 110, 110, 140),
     L(420, 735, 415, 830), L(540, 730, 545, 830), L(385, 835, 450, 835), L(515, 835, 580, 835)],
])
add("birds", "swan", "Swan", "🦢", [
    [E(430, 620, 255, 135)],                                           # body
    [CU(0, 625, 545, 705, 455, 690, 350, 615, 285, 570, 300, 545, 385)],  # S-neck
    [C(545, 300, 50), PL(1, 505, 312, 405, 338, 505, 352), C(558, 285, 12)],  # head, beak, eye
    [A(420, 600, 150, 85, 175, 190),                                     # wing
     CU(0, 140, 775, 240, 752, 340, 775, 440, 752, 540, 775, 640, 752, 740, 775)],  # water
])

# ================= FURNITURE =================
add("furniture", "chair", "Chair", "🪑", [
    [L(340, 230, 340, 570), L(660, 230, 660, 570), A(500, 235, 160, 70, 180, 180)],
    [PL(1, 300, 570, 700, 570, 665, 655, 335, 655)],
    [L(345, 655, 320, 870), L(655, 655, 680, 870), L(330, 770, 670, 770)],
    [L(430, 255, 430, 545), L(500, 265, 500, 545), L(570, 255, 570, 545)],
])
add("furniture", "table", "Table", "🍽️", [
    [E(500, 420, 335, 70)],
    [L(235, 465, 265, 830), L(765, 465, 735, 830)],
    [L(280, 545, 720, 545), C(500, 545, 18)],
    [L(300, 700, 700, 700)],
])
add("furniture", "bed", "Bed", "🛏️", [
    [A(500, 400, 165, 165, 180, 180), L(335, 400, 335, 600), L(665, 400, 665, 600)],
    [PL(1, 255, 600, 745, 600, 745, 690, 255, 690)],
    [E(390, 565, 95, 48, -6), L(500, 600, 500, 690), L(560, 600, 610, 690)],
    [L(280, 690, 280, 775), L(720, 690, 720, 775), L(255, 645, 745, 645)],
])
add("furniture", "lamp", "Lamp", "💡", [
    [PL(1, 385, 235, 615, 235, 680, 425, 320, 425)],
    [L(500, 425, 500, 790), E(500, 805, 145, 42)],
    [L(300, 300, 240, 270), L(700, 300, 760, 270), L(280, 390, 215, 395), L(720, 390, 785, 395),
     C(560, 470, 14), L(560, 484, 560, 540)],
])
add("furniture", "sofa", "Sofa", "🛋️", [
    [A(500, 395, 240, 85, 180, 180), L(260, 395, 260, 565), L(740, 395, 740, 565)],
    [PL(1, 260, 565, 740, 565, 740, 675, 260, 675), L(500, 565, 500, 675)],
    [A(235, 585, 55, 115, 90, 180), A(765, 585, 55, 115, 270, 180),
     L(235, 585, 235, 675), L(765, 585, 765, 675)],
    [L(300, 675, 300, 745), L(700, 675, 700, 745), C(400, 470, 14), C(600, 470, 14)],
])
add("furniture", "bookshelf", "Bookshelf", "📚", [
    [PL(1, 300, 190, 700, 190, 700, 810, 300, 810)],
    [L(300, 400, 700, 400), L(300, 600, 700, 600), L(500, 600, 500, 810)],
    [PL(1, 330, 400, 330, 250, 375, 250, 375, 400), PL(1, 395, 400, 395, 270, 435, 270, 435, 400),
     PL(1, 455, 400, 455, 240, 500, 240, 500, 400)],
    [PL(1, 540, 810, 540, 660, 585, 660, 585, 810), PL(1, 605, 810, 605, 680, 650, 680, 650, 810),
     PL(1, 330, 600, 330, 470, 370, 470, 370, 600)],
])
add("furniture", "wardrobe", "Wardrobe", "🚪", [
    [PL(1, 300, 180, 700, 180, 700, 820, 300, 820)],
    [L(500, 180, 500, 820), L(275, 180, 725, 180), C(465, 500, 16), C(535, 500, 16)],
    [PL(1, 340, 240, 460, 240, 460, 560, 340, 560),
     PL(1, 540, 240, 660, 240, 660, 560, 540, 560),
     L(320, 820, 320, 860), L(680, 820, 680, 860)],
])
add("furniture", "clock", "Alarm Clock", "⏰", [
    [C(500, 530, 255)],
    [A(345, 290, 75, 75, 180, 180), A(655, 290, 75, 75, 180, 180),
     L(500, 275, 500, 240), L(470, 240, 530, 240)],
    [L(365, 760, 325, 845), L(635, 760, 675, 845)],
    [L(500, 300, 500, 340), L(500, 760, 500, 720), L(270, 530, 310, 530), L(730, 530, 690, 530),
     L(500, 530, 500, 390), L(500, 530, 610, 560), C(500, 530, 16)],
])

# ================= FLOWERS =================
add("flowers", "daisy", "Daisy", "🌼", [
    [C(500, 400, 92)],
    ring_ellipses(500, 400, 190, 8, 72, 46),
    [L(500, 592, 500, 880), E(412, 705, 66, 34, -35)],
    [E(588, 775, 66, 34, 35), L(340, 878, 440, 878), L(560, 878, 660, 878)],
])
add("flowers", "tulip", "Tulip", "🌷", [
    [CU(1, 405, 440, 405, 300, 455, 375, 500, 295, 545, 375, 595, 300, 595, 440, 500, 485)],
    [L(500, 485, 500, 870)],
    [E(412, 690, 66, 34, -35), E(588, 755, 66, 34, 35)],
    [L(340, 878, 440, 878), L(560, 878, 660, 878)],
])
add("flowers", "sunflower", "Sunflower", "🌻", [
    [C(500, 390, 105)],
    ring_polys(500, 390, 115, 255, 12, 13),
    [L(500, 645, 500, 880)],
    [E(412, 700, 66, 34, -35), E(588, 765, 66, 34, 35), C(500, 390, 55)],
])
add("flowers", "rose", "Rose", "🌹", [
    [C(500, 380, 100)],                                            # bud
    [A(500, 380, 62, 62, 200, 235), A(512, 392, 30, 30, 20, 210)],  # inner spiral
    [L(500, 480, 500, 870), E(412, 640, 66, 34, -35)],               # stem + leaf
    [E(588, 715, 66, 34, 35), L(340, 878, 440, 878), L(560, 878, 660, 878)],
])
add("flowers", "potted", "Potted Plant", "🪴", [
    [PL(1, 340, 585, 660, 585, 640, 650, 360, 650), PL(1, 365, 650, 635, 650, 595, 850, 405, 850)],
    [CU(1, 500, 585, 470, 430, 455, 300, 500, 240, 545, 300, 530, 430, 500, 585)],
    [CU(1, 480, 585, 380, 500, 300, 540, 380, 600, 470, 585, 480, 585),
     CU(1, 520, 585, 620, 500, 700, 540, 620, 600, 530, 585, 520, 585)],
    [L(390, 700, 610, 700), L(400, 760, 600, 760)],
])
add("flowers", "cactus", "Cactus", "🌵", [
    [CU(1, 430, 650, 430, 330, 455, 270, 500, 255, 545, 270, 570, 330, 570, 330, 570, 650)],
    [CU(1, 430, 480, 330, 480, 290, 440, 290, 380, 330, 340, 375, 340, 420, 430),
     CU(1, 570, 420, 670, 420, 710, 380, 710, 320, 670, 280, 625, 280, 580, 340, 570, 420)],
    [PL(1, 375, 650, 625, 650, 590, 850, 410, 850)],
    [C(500, 235, 28), L(360, 700, 640, 700)],
])
add("flowers", "bouquet", "Bouquet", "💐", [
    ring_ellipses(500, 235, 100, 6, 56, 38) + [C(500, 235, 44)],   # middle flower
    ring_ellipses(280, 365, 95, 5, 54, 36) + [C(280, 365, 40)],    # left flower
    ring_ellipses(720, 365, 95, 5, 54, 36) + [C(720, 365, 40)],    # right flower
    [L(280, 460, 420, 615), L(500, 335, 500, 615), L(720, 460, 580, 615)],  # stems
    [PL(1, 330, 590, 670, 590, 610, 880, 390, 880), L(362, 700, 638, 700)],  # wrap + ribbon
])
add("flowers", "butterfly", "Butterfly", "🦋", [
    # 1. head + body
    [C(500, 300, 62), E(500, 545, 46, 185)],
    # 2. big rounded upper wings
    BOTH([CU(1, 545, 415, 650, 235, 810, 170, 905, 300, 810, 445, 600, 530)]),
    # 3. rounded lower wings
    BOTH([CU(1, 545, 590, 690, 570, 840, 650, 800, 790, 640, 810, 545, 705)]),
    # 4. face, antennae with ball tips, and colorable wing spots
    [CU(0, 525, 250, 565, 175, 615, 115), CU(0, 475, 250, 435, 175, 385, 115),
     C(628, 98, 20), C(372, 98, 20),
     C(478, 288, 11), C(522, 288, 11), A(500, 305, 26, 20, 15, 150),
     C(755, 305, 40), C(245, 305, 40), C(705, 680, 24), C(295, 680, 24)],
])

# ================= OBJECTS =================
add("objects", "house", "House", "🏠", [
    [PL(1, 280, 480, 720, 480, 720, 820, 280, 820)],
    [PL(1, 240, 480, 500, 260, 760, 480)],
    [PL(1, 440, 820, 440, 620, 560, 620, 560, 820)],
    [PL(1, 320, 560, 400, 560, 400, 640, 320, 640), L(360, 560, 360, 640), L(320, 600, 400, 600),
     PL(1, 600, 560, 680, 560, 680, 640, 600, 640)],
])
add("objects", "car", "Car", "🚗", [
    [PL(1, 150, 700, 150, 565, 850, 565, 850, 700)],                    # boxy body
    [PL(1, 300, 565, 380, 440, 620, 440, 700, 565), L(500, 440, 500, 565)],  # cabin + window split
    [C(300, 700, 88), C(700, 700, 88), C(300, 700, 32), C(700, 700, 32)],    # wheels + hubs
    [C(822, 612, 16), L(540, 608, 588, 608), C(112, 645, 14)],             # headlight, handle, exhaust puff
])
add("objects", "boat", "Boat", "⛵", [
    [CU(1, 220, 620, 780, 620, 700, 760, 300, 760)],
    [L(500, 620, 500, 220)],
    [PL(1, 520, 240, 520, 560, 740, 560)],
    [PL(1, 480, 240, 480, 520, 300, 520), PL(1, 500, 220, 580, 250, 500, 280),
     CU(0, 150, 830, 250, 805, 350, 830, 450, 805, 550, 830, 650, 805, 750, 830)],
])
add("objects", "balloon", "Balloon", "🎈", [
    [CU(1, 500, 180, 640, 240, 680, 400, 640, 560, 500, 660, 360, 560, 320, 400, 360, 240, 500, 180)],
    [PL(1, 470, 660, 530, 660, 500, 710), CU(0, 500, 710, 470, 780, 530, 850, 490, 930)],
    [A(430, 330, 60, 90, 200, 80)],
])
add("objects", "star", "Star", "⭐", [
    # classic 5-pointed star: 10 vertices alternating outer/inner radius
    [PL(1, *[c for k in range(10) for c in (
        500 + (340 if k % 2 == 0 else 165) * math.cos(math.radians(k * 36 - 90)),
        505 + (340 if k % 2 == 0 else 165) * math.sin(math.radians(k * 36 - 90)))])],
    [C(450, 465, 24), C(550, 465, 24)],
    [A(500, 505, 60, 45, 15, 150)],
    rays(500, 505, 385, 455, 5, start=-90),
])
add("objects", "sun", "Sun", "🌞", [
    [C(500, 500, 230)],
    rays(500, 500, 290, 385, 12),
    [C(425, 455, 26), C(575, 455, 26)],
    [A(500, 520, 85, 65, 15, 150)],
])
add("objects", "tree", "Tree", "🌳", [
    [L(462, 855, 474, 585), L(538, 855, 526, 585)],                  # trunk
    [CU(1, *[c for k in range(10) for c in (
        500 + (315 if k % 2 == 0 else 180) * math.cos(math.radians(k * 36 - 90)),
        390 + (315 if k % 2 == 0 else 180) * math.sin(math.radians(k * 36 - 90)))])],  # scalloped canopy
    [C(420, 420, 28), C(580, 420, 28), C(500, 300, 28)],              # fruits
    [CU(0, 220, 868, 300, 845, 380, 868, 460, 845, 540, 868, 620, 845, 700, 868, 780, 845)],  # grass
])
add("objects", "kite", "Kite", "🪁", [
    [PL(1, 500, 180, 720, 430, 500, 760, 280, 430)],
    [L(500, 180, 500, 760), L(280, 430, 720, 430)],
    [CU(0, 500, 760, 460, 830, 520, 890, 470, 950)],
    [PL(1, 455, 815, 425, 845, 470, 860), PL(1, 505, 895, 475, 925, 520, 940)],
])

# ================= categories =================
CATS = [
    ("animals", "Animals", "🐾", "#FF8A65"),
    ("birds", "Birds", "🐦", "#4FC3F7"),
    ("furniture", "Furniture", "🪑", "#BA68C8"),
    ("flowers", "Flowers", "🌸", "#F06292"),
    ("objects", "Objects", "🎁", "#FFB74D"),
]

def main(out_json):
    data = {
        "categories": [{"id": c[0], "name": c[1], "emoji": c[2], "color": c[3]} for c in CATS],
        "templates": {c[0]: [TEMPLATES[k] for k in TEMPLATES if TEMPLATES[k]["category"] == c[0]]
                      for c in CATS},
    }
    os.makedirs(os.path.dirname(out_json), exist_ok=True)
    with open(out_json, "w") as f:
        json.dump(data, f, ensure_ascii=False)
    print("wrote", out_json)
    for c in CATS:
        print(c[0], [t["name"] for t in data["templates"][c[0]]])
    return data

# ---------------- preview rendering ----------------
LW = 13

def sample_cu(pts_xy, closed, per_seg=20):
    """Quadratic-through-midpoints smoothing; returns dense polyline points."""
    P = pts_xy
    n = len(P)
    out = []
    if n < 2:
        return out
    if closed:
        start = ((P[-1][0] + P[0][0]) / 2, (P[-1][1] + P[0][1]) / 2)
        out.append(start)
        for i in range(n):
            ctrl = P[i]
            end = ((P[i][0] + P[(i + 1) % n][0]) / 2, (P[i][1] + P[(i + 1) % n][1]) / 2)
            p0 = out[-1]
            for s in range(1, per_seg + 1):
                t = s / per_seg
                x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * ctrl[0] + t * t * end[0]
                y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * ctrl[1] + t * t * end[1]
                out.append((x, y))
    else:
        out.append(P[0])
        for i in range(1, n):
            if i < n - 1:
                ctrl = P[i]
                end = ((P[i][0] + P[i + 1][0]) / 2, (P[i][1] + P[i + 1][1]) / 2)
            else:
                ctrl = P[i]
                end = P[i]
            p0 = out[-1]
            for s in range(1, per_seg + 1):
                t = s / per_seg
                x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * ctrl[0] + t * t * end[0]
                y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * ctrl[1] + t * t * end[1]
                out.append((x, y))
    return out

def draw_shape(d, s, ox, oy, sc, col=(45, 35, 30), lw=None):
    t = s[0]
    if lw is None:
        lw = LW
    def P(x, y):
        return (ox + x * sc, oy + y * sc)
    if t == "c":
        _, cx, cy, r = s
        d.ellipse([ox + (cx - r) * sc, oy + (cy - r) * sc,
                   ox + (cx + r) * sc, oy + (cy + r) * sc], outline=col, width=lw)
    elif t == "e":
        _, cx, cy, rx, ry, rot = s
        cr, sr = math.cos(math.radians(rot)), math.sin(math.radians(rot))
        pts = []
        for k in range(72):
            a = 2 * math.pi * k / 72
            ex, ey = rx * math.cos(a), ry * math.sin(a)
            pts.append(P(cx + ex * cr - ey * sr, cy + ex * sr + ey * cr))
        d.line(pts + [pts[0]], fill=col, width=lw, joint="curve")
    elif t == "a":
        _, cx, cy, rx, ry, a0, sw = s
        n = max(8, int(abs(sw) / 3))
        pts = []
        for k in range(n + 1):
            a = math.radians(a0 + sw * k / n)
            pts.append(P(cx + rx * math.cos(a), cy + ry * math.sin(a)))
        d.line(pts, fill=col, width=lw, joint="curve")
    elif t == "l":
        _, x1, y1, x2, y2 = s
        d.line([P(x1, y1), P(x2, y2)], fill=col, width=lw)
    elif t in ("pl", "cu"):
        closed = s[1]
        xy = [(s[2 + 2 * i], s[3 + 2 * i]) for i in range((len(s) - 2) // 2)]
        if t == "pl":
            seq = [P(*p) for p in xy]
            if closed:
                seq = seq + [seq[0]]
            d.line(seq, fill=col, width=lw, joint="curve")
        else:
            sm = sample_cu(xy, bool(closed))
            seq = [P(*p) for p in sm]
            if closed:
                seq = seq + [seq[0]]
            d.line(seq, fill=col, width=lw, joint="curve")

def preview_sheet(category_id, templates, path, cell=200):
    rows = len(templates)
    maxsteps = max(len(t["steps"]) for t in templates)
    W = maxsteps * cell + 170
    H = rows * cell + 10
    sheet = Image.new("RGB", (W, H), (252, 247, 233))
    dd = ImageDraw.Draw(sheet)
    for r, tpl in enumerate(templates):
        y0 = r * cell + 5
        dd.text((10, y0 + cell // 2 - 8), tpl["name"], fill=(70, 50, 40))
        steps = tpl["steps"]
        for i, step in enumerate(steps):
            ox = 160 + i * cell + cell * 0.08
            oy = y0 + cell * 0.08
            sc = (cell * 0.84) / 1000.0
            lw = max(2, int(round(14 * sc * 3)))  # ~3x thicker than final so it reads at preview size
            for prev in steps[: i + 1]:  # cumulative: each cell shows the drawing so far
                for s in prev:
                    draw_shape(dd, s, ox, oy, sc, lw=lw)
            dd.text((160 + i * cell + 6, y0 + 4), str(i + 1), fill=(170, 160, 150))
    sheet.save(path)
    print("sheet:", path)

if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/outputs/templates.json"
    data = main(out)
    sheets_dir = os.path.join(os.path.dirname(out), "sheets")
    os.makedirs(sheets_dir, exist_ok=True)
    for c in CATS:
        preview_sheet(c[0], data["templates"][c[0]], os.path.join(sheets_dir, c[0] + ".png"))