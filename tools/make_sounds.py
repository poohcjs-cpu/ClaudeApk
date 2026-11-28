"""효과음·배경 음악을 코드로 합성해 res/raw/*.wav 로 만든다 (외부 음원 없이, 저작권 걱정 없이)."""
import numpy as np, wave, os, sys

SR = 22050
OUT = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/raw"

def t(sec): return np.arange(int(SR * sec)) / SR

def env(n, a=0.005, d=None, r=0.08):
    """간단한 ADSR (붙임 a, 감쇠는 지수)"""
    e = np.ones(n)
    na = max(1, int(SR * a)); e[:na] = np.linspace(0, 1, na)
    nr = max(1, int(SR * r)); e[-nr:] *= np.linspace(1, 0, nr)
    if d: e *= np.exp(-np.arange(n) / (SR * d))
    return e

def tone(f, sec, kind="sine", d=0.25, a=0.004, r=0.05, vib=0.0):
    x = t(sec)
    ph = 2 * np.pi * f * x + (vib * np.sin(2 * np.pi * 5.5 * x) if vib else 0)
    if kind == "sine": w = np.sin(ph)
    elif kind == "bell": w = np.sin(ph) + 0.35 * np.sin(2.76 * ph) * np.exp(-x * 9) + 0.2 * np.sin(5.4 * ph) * np.exp(-x * 14)
    elif kind == "tri": w = 2 / np.pi * np.arcsin(np.sin(ph))
    elif kind == "marimba": w = np.sin(ph) + 0.25 * np.sin(4 * ph) * np.exp(-x * 30)
    else: w = np.sin(ph)
    return w * env(len(x), a=a, d=d, r=r)

def mix(parts, total):
    out = np.zeros(int(SR * total))
    for start, sig in parts:
        i = int(SR * start); j = min(len(out), i + len(sig))
        out[i:j] += sig[: j - i]
    return out

def noise(sec, seed=1):
    return np.random.default_rng(seed).uniform(-1, 1, int(SR * sec))

def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR); y = np.zeros_like(x); s = 0.0
    for i, v in enumerate(x): s = (1 - a) * v + a * s; y[i] = s
    return y

def save(name, x, gain=0.8):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    data = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())

N = lambda m: 440 * 2 ** ((m - 69) / 12)   # MIDI → Hz

# 누름: 부드러운 '톡'
save("sfx_tap", mix([(0, tone(N(84), 0.07, "sine", d=0.02, r=0.02) * 0.8), (0, tone(N(96), 0.05, "sine", d=0.01, r=0.02) * 0.3)], 0.08), 0.55)
# 맞음: 딩동 (밝은 종소리 셋)
save("sfx_correct", mix([(0, tone(N(76), 0.5, "bell", d=0.18)), (0.09, tone(N(79), 0.5, "bell", d=0.18)), (0.18, tone(N(84), 0.7, "bell", d=0.3))], 0.9), 0.75)
# 아쉬움: 낮고 부드러운 두 음 (겁주지 않게)
save("sfx_oops", mix([(0, tone(N(64), 0.22, "sine", d=0.12)), (0.14, tone(N(60), 0.3, "sine", d=0.15))], 0.5), 0.5)
# 동전: 짤랑
save("sfx_coin", mix([(0, tone(N(88), 0.12, "bell", d=0.05)), (0.07, tone(N(95), 0.35, "bell", d=0.12))], 0.45), 0.6)
# 별: 반짝
save("sfx_star", mix([(i * 0.045, tone(N(84 + s), 0.25, "bell", d=0.07)) for i, s in enumerate([0, 4, 7, 12])], 0.5), 0.6)
# 퐁: 등장
x = t(0.14); save("sfx_pop", np.sin(2 * np.pi * (300 + 900 * x / 0.14) * x) * env(len(x), d=0.04, r=0.03), 0.6)
# 붓기: 주르륵
n = noise(0.6, 2); save("sfx_pour", lowpass(n, 900) * env(len(n), a=0.06, r=0.2) * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * t(0.6))), 0.5)
# 지글지글: 굽는 소리
n = noise(1.2, 3); crack = (np.random.default_rng(4).random(len(n)) > 0.996) * np.random.default_rng(5).uniform(-1, 1, len(n))
save("sfx_sizzle", (lowpass(n, 2600) * 0.35 + lowpass(crack, 5000) * 2.0) * env(len(n), a=0.1, r=0.3), 0.45)
# 휙: 뒤집기
x = t(0.3); n = noise(0.3, 6)
save("sfx_flip", lowpass(n, 1200) * np.sin(np.pi * x / 0.3) ** 2 + 0.3 * np.sin(2 * np.pi * (200 + 500 * x) * x) * np.sin(np.pi * x / 0.3), 0.55)
# 레벨 업: 팡파레
save("sfx_levelup", mix([(0, tone(N(72), 0.18, "tri", d=0.2)), (0.12, tone(N(76), 0.18, "tri", d=0.2)), (0.24, tone(N(79), 0.18, "tri", d=0.2)),
                         (0.36, tone(N(84), 0.6, "tri", d=0.5)), (0.36, tone(N(88), 0.6, "bell", d=0.4) * 0.5)], 1.1), 0.7)
# 딸랑: 손님 오는 문종
save("sfx_bell", mix([(0, tone(N(93), 0.6, "bell", d=0.25)), (0.12, tone(N(90), 0.6, "bell", d=0.25))], 0.8), 0.5)

# ── 배경 음악: 마림바 느낌의 포근한 겨울 노래 (16마디, 이음새 없이 반복) ──
bpm = 96; beat = 60 / bpm; bars = 16; total = bars * 4 * beat
melody = [  # (박 위치, MIDI, 길이(박))
    (0, 76, 1), (1, 79, 1), (2, 81, 1), (3, 79, 1), (4, 76, 2), (6, 72, 2),
    (8, 74, 1), (9, 76, 1), (10, 77, 1), (11, 76, 1), (12, 74, 3),
    (16, 76, 1), (17, 79, 1), (18, 81, 1), (19, 84, 1), (20, 83, 2), (22, 79, 2),
    (24, 81, 1), (25, 79, 1), (26, 77, 1), (27, 74, 1), (28, 72, 3),
    (32, 72, 1), (33, 74, 1), (34, 76, 2), (36, 79, 1), (37, 77, 1), (38, 76, 2),
    (40, 74, 1), (41, 76, 1), (42, 77, 2), (44, 76, 1), (45, 74, 1), (46, 72, 2),
    (48, 76, 1), (49, 79, 1), (50, 81, 1), (51, 79, 1), (52, 84, 2), (54, 83, 1), (55, 81, 1),
    (56, 79, 1), (57, 76, 1), (58, 74, 1), (59, 76, 1), (60, 72, 4),
]
chords = [(48, 52, 55), (53, 57, 60), (55, 59, 62), (48, 52, 55)] * 4   # C F G C
parts = []
for b, m, l in melody:
    parts.append((b * beat, tone(N(m), l * beat + 0.3, "marimba", d=0.35, r=0.1) * 0.55))
for i, ch in enumerate(chords):
    for k in range(4):   # 한 마디에 네 번, 부드럽게 퉁기는 반주
        for j, m in enumerate(ch):
            parts.append(((i * 4 + k) * beat + j * 0.012, tone(N(m), beat + 0.2, "sine", d=0.5, r=0.1) * (0.16 if k % 2 == 0 else 0.11)))
    parts.append((i * 4 * beat, tone(N(ch[0] - 12), 4 * beat, "sine", d=1.2, r=0.2) * 0.3))
# 방울 소리 (겨울 느낌) 두 박마다
for k in range(bars * 2):
    parts.append(((k * 2 + 1) * beat, tone(N(96 + (k % 2) * 3), 0.25, "bell", d=0.06) * 0.07))
music = mix(parts, total + 1.5)
tail = music[int(SR * total):]; music = music[: int(SR * total)]; music[: len(tail)] += tail   # 끝 여운을 앞에 겹쳐 이음새 없게
save("bgm_stall", music, 0.6)
print("done", sorted(os.listdir(OUT)))
