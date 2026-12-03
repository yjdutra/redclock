#!/usr/bin/env python3
"""Gera a arte do relogio (SVG) -> renderizada para PNG por render.sh."""
import math, os, pathlib

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE / "svg"
OUT.mkdir(exist_ok=True)

S = 512          # canvas quadrado do relogio
C = S / 2        # centro

# raios
R_AO      = 254  # sombra de contato (ambient occlusion) em volta do aro
R_BEZEL   = 240  # aro vermelho externo
R_CHROME  = 176  # anel metalico externo
R_DIAL    = 172  # mostrador

def pol(r, ang_deg, cx=C, cy=C):
    """ang 0 = 12h, sentido horario."""
    a = math.radians(ang_deg - 90)
    return cx + r * math.cos(a), cy + r * math.sin(a)

def f(v):
    return f"{v:.2f}".rstrip("0").rstrip(".")


# ---------------------------------------------------------------- mostrador
def ticks():
    out = []
    for i in range(60):
        ang = i * 6
        if i % 5 == 0:
            r0, r1, w, col, op = R_DIAL - 8, R_DIAL - 36, 6.5, "#20242b", 1.0
        else:
            r0, r1, w, col, op = R_DIAL - 10, R_DIAL - 22, 2.6, "#5c6270", 0.75
        x0, y0 = pol(r0, ang)
        x1, y1 = pol(r1, ang)
        out.append(
            f'<line x1="{f(x0)}" y1="{f(y0)}" x2="{f(x1)}" y2="{f(y1)}" '
            f'stroke="{col}" stroke-opacity="{op}" stroke-width="{w}" stroke-linecap="round"/>'
        )
    return "\n    ".join(out)


DIAL = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {S} {S}" width="{S}" height="{S}">
  <defs>
    <radialGradient id="bezel" cx="33%" cy="24%" r="86%">
      <stop offset="0"    stop-color="#ff9b91"/>
      <stop offset="0.18" stop-color="#f06a61"/>
      <stop offset="0.40" stop-color="#dc403e"/>
      <stop offset="0.66" stop-color="#bd2528"/>
      <stop offset="0.86" stop-color="#9a181b"/>
      <stop offset="1"    stop-color="#6e0f12"/>
    </radialGradient>
    <linearGradient id="rimLight" x1="0.18" y1="0" x2="0.82" y2="1">
      <stop offset="0"    stop-color="#ffd8d2" stop-opacity="0.80"/>
      <stop offset="0.30" stop-color="#ffb0a6" stop-opacity="0.30"/>
      <stop offset="0.55" stop-color="#ffffff" stop-opacity="0"/>
      <stop offset="1"    stop-color="#ffffff" stop-opacity="0"/>
    </linearGradient>
    <radialGradient id="gloss" cx="50%" cy="50%" r="50%">
      <stop offset="0"    stop-color="#ffffff" stop-opacity="0.80"/>
      <stop offset="0.48" stop-color="#ffffff" stop-opacity="0.22"/>
      <stop offset="1"    stop-color="#ffffff" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="chrome" x1="0.14" y1="0.02" x2="0.86" y2="0.98">
      <stop offset="0"    stop-color="#ffffff"/>
      <stop offset="0.14" stop-color="#e8ebee"/>
      <stop offset="0.34" stop-color="#9aa0a8"/>
      <stop offset="0.50" stop-color="#7b818a"/>
      <stop offset="0.66" stop-color="#c3c9d0"/>
      <stop offset="0.84" stop-color="#fbfcfd"/>
      <stop offset="1"    stop-color="#8d939b"/>
    </linearGradient>
    <radialGradient id="face" cx="40%" cy="32%" r="80%">
      <stop offset="0"    stop-color="#ffffff"/>
      <stop offset="0.50" stop-color="#f8f6f2"/>
      <stop offset="0.84" stop-color="#eae7e1"/>
      <stop offset="1"    stop-color="#d4d0c8"/>
    </radialGradient>
    <radialGradient id="faceShade" cx="50%" cy="50%" r="50%">
      <stop offset="0.70" stop-color="#2b2016" stop-opacity="0"/>
      <stop offset="0.93" stop-color="#2b2016" stop-opacity="0.13"/>
      <stop offset="1"    stop-color="#2b2016" stop-opacity="0.30"/>
    </radialGradient>
    <linearGradient id="faceTop" x1="0.3" y1="0" x2="0.7" y2="1">
      <stop offset="0"    stop-color="#17100a" stop-opacity="0.20"/>
      <stop offset="0.40" stop-color="#17100a" stop-opacity="0"/>
    </linearGradient>
    <clipPath id="clipFace"><circle cx="{C}" cy="{C}" r="{R_DIAL}"/></clipPath>
    <filter id="dropClock" x="-25%" y="-25%" width="150%" height="150%">
      <feDropShadow dx="2" dy="7" stdDeviation="9" flood-color="#2e0204" flood-opacity="0.42"/>
    </filter>
    <filter id="b4"  x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="4"/></filter>
    <filter id="b10" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="10"/></filter>
  </defs>

  <!-- corpo do aro, com sombra projetada sobre o widget -->
  <g filter="url(#dropClock)">
    <circle cx="{C}" cy="{C}" r="{R_BEZEL}" fill="url(#bezel)"/>
  </g>
  <!-- fio de luz continuo na borda externa -->
  <circle cx="{C}" cy="{C}" r="{R_BEZEL - 1.6}" fill="none" stroke="url(#rimLight)" stroke-width="3.2"/>
  <!-- especular principal -->
  <ellipse cx="{f(C - 58)}" cy="{f(C - 158)}" rx="98" ry="40" fill="url(#gloss)" filter="url(#b10)"
           transform="rotate(-26 {f(C - 58)} {f(C - 158)})"/>
  <ellipse cx="{f(C + 104)}" cy="{f(C + 152)}" rx="54" ry="20" fill="url(#gloss)" opacity="0.26"
           filter="url(#b10)" transform="rotate(-30 {f(C + 104)} {f(C + 152)})"/>
  <!-- parede interna do aro: sombra que assenta o mostrador -->
  <circle cx="{C}" cy="{C}" r="{R_CHROME + 4}" fill="none" stroke="#4a060a" stroke-opacity="0.52"
          stroke-width="12" filter="url(#b4)"/>
  <!-- anel metalico -->
  <circle cx="{C}" cy="{C}" r="{R_CHROME + 5}" fill="url(#chrome)"/>
  <circle cx="{C}" cy="{C}" r="{R_CHROME + 5}" fill="none" stroke="#2a2d33" stroke-opacity="0.35" stroke-width="1.4"/>
  <circle cx="{C}" cy="{C}" r="{R_DIAL}" fill="url(#face)"/>

  <g clip-path="url(#clipFace)">
    <circle cx="{C}" cy="{C}" r="{R_DIAL}" fill="url(#faceShade)"/>
    <rect x="0" y="{f(C - R_DIAL)}" width="{S}" height="{f(R_DIAL * 1.2)}" fill="url(#faceTop)"/>
    <circle cx="{C}" cy="{C}" r="{R_DIAL - 48}" fill="none" stroke="#1e2430" stroke-opacity="0.06" stroke-width="1.6"/>
    <circle cx="{C}" cy="{C}" r="{R_DIAL - 3}" fill="none" stroke="#1e2430" stroke-opacity="0.12" stroke-width="2.4"/>
    {ticks()}
  </g>
</svg>
'''


# ------------------------------------------------------------------ ponteiros
SHADOW = '''<filter id="hs" x="-60%" y="-60%" width="220%" height="220%">
      <feDropShadow dx="2.5" dy="5" stdDeviation="5" flood-color="#241a12" flood-opacity="0.38"/>
    </filter>'''

HAND_GRAD = '''<linearGradient id="steel" x1="0.1" y1="0" x2="0.9" y2="1">
      <stop offset="0"    stop-color="#4a505c"/>
      <stop offset="0.35" stop-color="#232832"/>
      <stop offset="0.62" stop-color="#14171d"/>
      <stop offset="1"    stop-color="#2b313c"/>
    </linearGradient>'''


def baton(length, tail, w_base, w_tip, fill="url(#steel)"):
    """Ponteiro apontando para cima, centrado em C."""
    yt = C - length
    yb = C + tail
    return (
        f'<path d="M {f(C - w_base/2)} {f(yb)} '
        f'L {f(C - w_tip/2)} {f(yt)} '
        f'L {f(C + w_tip/2)} {f(yt)} '
        f'L {f(C + w_base/2)} {f(yb)} Z" '
        f'fill="{fill}" stroke="{fill}" stroke-width="5" stroke-linejoin="round"/>'
    )


HOUR = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {S} {S}" width="{S}" height="{S}">
  <defs>{HAND_GRAD}{SHADOW}</defs>
  <g filter="url(#hs)">
    {baton(104, 28, 18, 7)}
    <path d="M {f(C-7)} {f(C-96)} L {f(C-2.9)} {f(C-104)} L {f(C+2.9)} {f(C-104)} L {f(C+7)} {f(C-96)} Z"
          fill="#555c69" opacity="0.55"/>
  </g>
</svg>
'''

MINUTE = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {S} {S}" width="{S}" height="{S}">
  <defs>{HAND_GRAD}{SHADOW}
    <radialGradient id="capRing" cx="36%" cy="30%" r="76%">
      <stop offset="0" stop-color="#6b727f"/>
      <stop offset="0.55" stop-color="#262b34"/>
      <stop offset="1" stop-color="#0d0f13"/>
    </radialGradient>
    <radialGradient id="capRed" cx="36%" cy="28%" r="78%">
      <stop offset="0" stop-color="#ff7d74"/>
      <stop offset="0.6" stop-color="#e03b36"/>
      <stop offset="1" stop-color="#9c1416"/>
    </radialGradient>
  </defs>
  <g filter="url(#hs)">
    {baton(152, 31, 14.5, 4.8)}
    <circle cx="{C}" cy="{C}" r="17" fill="url(#capRing)"/>
    <circle cx="{C}" cy="{C}" r="9.5" fill="url(#capRed)"/>
  </g>
</svg>
'''

SECOND = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {S} {S}" width="{S}" height="{S}">
  <defs>
    <filter id="ss" x="-60%" y="-60%" width="220%" height="220%">
      <feDropShadow dx="2" dy="4" stdDeviation="4" flood-color="#2a1210" flood-opacity="0.34"/>
    </filter>
    <linearGradient id="red" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff5a52"/>
      <stop offset="1" stop-color="#c81f22"/>
    </linearGradient>
  </defs>
  <g filter="url(#ss)">
    <rect x="{f(C - 2.5)}" y="{f(C - 156)}" width="5.0" height="{f(156 + 46)}" rx="2.5" fill="url(#red)"/>
    <circle cx="{C}" cy="{f(C + 54)}" r="14" fill="url(#red)"/>
    <circle cx="{C}" cy="{C}" r="5.2" fill="#d8302d"/>
    <circle cx="{f(C - 1.4)}" cy="{f(C - 1.4)}" r="2.1" fill="#ffffff" opacity="0.5"/>
  </g>
</svg>
'''

for name, body in [("dial", DIAL), ("hand_hour", HOUR), ("hand_minute", MINUTE), ("hand_second", SECOND)]:
    (OUT / f"{name}.svg").write_text(body)
    print("wrote", OUT / f"{name}.svg")
