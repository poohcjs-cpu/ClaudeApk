"""
배경 음악 세 곡을 코드로 작곡·합성한다 (스테레오, 잔향, 반복 이음새 없음).
  home  : 포근한 겨울 가게 노래 (가게·꾸미기·결과)
  play  : 차분한 집중 음악 (기억·생각하는 놀이)
  rush  : 신나는 음악 (포장하기)
사용: python3 tools/make_music.py <출력 폴더>  → bgm_*.wav (그 뒤 ffmpeg로 ogg 변환)
"""
import numpy as np, wave, os, sys

SR = 32000
OUT = sys.argv[1] if len(sys.argv) > 1 else "."
rng = np.random.default_rng(42)

def N(m): return 440.0 * 2 ** ((m - 69) / 12)

def env(n, a, d, s=0.0, r=0.05):
    """붙임(a) → 지수 감쇠(d) → 유지(s) → 끝(r)"""
    t = np.arange(n) / SR
    e = np.where(t < a, t / max(a, 1e-4), s + (1 - s) * np.exp(-(t - a) / max(d, 1e-4)))
    nr = min(n, int(SR * r))
    if nr > 0: e[-nr:] *= np.linspace(1, 0, nr)
    return e

def osc(f, n, harmonics):
    t = np.arange(n) / SR
    return sum(a * np.sin(2 * np.pi * f * k * t + ph) for k, a, ph in harmonics)

# ── 악기 ──
def marimba(f, dur):
    n = int(SR * (dur + 0.6)); t = np.arange(n) / SR
    body = np.sin(2 * np.pi * f * t) * np.exp(-t * 6) + 0.35 * np.sin(2 * np.pi * f * 4 * t) * np.exp(-t * 28) + 0.12 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-t * 60)
    return body * env(n, 0.002, 10, r=0.05)

def celesta(f, dur):
    n = int(SR * (dur + 1.2)); t = np.arange(n) / SR
    b = np.sin(2 * np.pi * f * t) + 0.45 * np.sin(2 * np.pi * f * 2 * t) * np.exp(-t * 5) + 0.2 * np.sin(2 * np.pi * f * 3.01 * t) * np.exp(-t * 9) + 0.1 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-t * 14)
    return b * np.exp(-t * 2.4) * env(n, 0.003, 100, r=0.08)

def musicbox(f, dur):
    n = int(SR * 1.6); t = np.arange(n) / SR
    b = np.sin(2 * np.pi * f * t) + 0.3 * np.sin(2 * np.pi * f * 3.0 * t) * np.exp(-t * 6) + 0.12 * np.sin(2 * np.pi * f * 6.1 * t) * np.exp(-t * 12)
    return b * np.exp(-t * 3.2) * env(n, 0.002, 100, r=0.1)

def pluck(f, dur):
    """카플러스-스트롱: 기타 줄 퉁기는 소리"""
    n = int(SR * (dur + 0.8)); L = max(2, int(SR / f))
    buf = rng.uniform(-1, 1, L) * 0.6
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % L]
        buf[i % L] = 0.5 * (buf[i % L] + buf[(i + 1) % L]) * 0.996
    return out * env(n, 0.001, 100, r=0.1)

def pad(freqs, dur):
    n = int(SR * dur); t = np.arange(n) / SR
    s = np.zeros(n)
    for f in freqs:
        for det in (-0.12, 0.0, 0.11):
            ff = f * 2 ** (det / 12)
            s += sum((1 / k) * np.sin(2 * np.pi * ff * k * t + k) for k in range(1, 6)) / 3
    s /= max(1, len(freqs))
    a = min(0.6, dur * 0.3)
    return s * env(n, a, 100, r=min(0.8, dur * 0.4)) * (0.9 + 0.1 * np.sin(2 * np.pi * 0.25 * t))

def bass(f, dur):
    n = int(SR * (dur + 0.2)); t = np.arange(n) / SR
    return (np.sin(2 * np.pi * f * t) + 0.25 * np.sin(2 * np.pi * f * 2 * t) + 0.08 * np.sin(2 * np.pi * f * 3 * t)) * env(n, 0.005, dur * 1.2, r=0.08)

def noise(n): return rng.uniform(-1, 1, n)

def hp(x, k=0.9):
    y = np.empty_like(x); prev = 0.0; py = 0.0
    for i, v in enumerate(x): py = k * (py + v - prev); prev = v; y[i] = py
    return y

def kick():
    n = int(SR * 0.35); t = np.arange(n) / SR
    f = 50 + 90 * np.exp(-t * 30)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 9)

_shaker = None
def shaker():
    global _shaker
    if _shaker is None:
        n = int(SR * 0.07); _shaker = hp(noise(n), 0.97) * env(n, 0.004, 0.02, r=0.02)
    return _shaker

def clap():
    n = int(SR * 0.2); x = hp(noise(n), 0.85)
    e = np.zeros(n)
    for o in (0, 0.012, 0.024):
        i = int(SR * o); e[i:] += np.exp(-np.arange(n - i) / SR * 40)
    return x * e * 0.5

def woodblock():
    n = int(SR * 0.12); t = np.arange(n) / SR
    return (np.sin(2 * np.pi * 820 * t) + 0.5 * np.sin(2 * np.pi * 1640 * t)) * np.exp(-t * 45)

def sleigh():
    n = int(SR * 0.35); t = np.arange(n) / SR
    s = sum(np.sin(2 * np.pi * f * t) * np.exp(-t * d) for f, d in ((4200, 18), (5300, 22), (6100, 25), (7400, 30)))
    return (s * 0.25 + hp(noise(n), 0.95) * np.exp(-t * 20) * 0.4)

# ── 섞기 ──
class Mix:
    def __init__(self, seconds):
        self.L = np.zeros(int(SR * seconds) + SR * 4); self.R = np.zeros_like(self.L)
    def add(self, at, sig, vol=1.0, pan=0.0):
        i = int(SR * at); j = min(len(self.L), i + len(sig))
        l = vol * np.sqrt((1 - pan) / 2); r = vol * np.sqrt((1 + pan) / 2)
        self.L[i:j] += sig[: j - i] * l; self.R[i:j] += sig[: j - i] * r

def reverb(x, seconds=2.2, seed=1):
    n = int(SR * seconds); t = np.arange(n) / SR
    ir = np.random.default_rng(seed).normal(0, 1, n) * np.exp(-t * 3.2)
    ir[: int(SR * 0.012)] = 0
    m = 1
    while m < len(x) + n: m *= 2
    y = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m)[: len(x)]
    return y / (np.max(np.abs(y)) + 1e-9)

def finish(mix, total, name, wet=0.22, gain=0.8):
    L = mix.L + reverb(mix.L, seed=1) * wet * np.max(np.abs(mix.L))
    R = mix.R + reverb(mix.R, seed=2) * wet * np.max(np.abs(mix.R))
    n = int(SR * total)
    # 끝 여운을 앞에 겹쳐 반복 이음새를 없앤다
    for ch in (L, R):
        tail = ch[n:].copy(); ch[: len(tail)] += tail
    L = L[:n]; R = R[:n]
    peak = max(np.max(np.abs(L)), np.max(np.abs(R))) + 1e-9
    L = np.tanh(L / peak * 1.3) / np.tanh(1.3) * gain; R = np.tanh(R / peak * 1.3) / np.tanh(1.3) * gain
    data = np.empty(n * 2, dtype=np.int16); data[0::2] = (L * 32767).astype(np.int16); data[1::2] = (R * 32767).astype(np.int16)
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
    print(name, f"{total:.1f}s")

CH = {  # 화음 (MIDI)
    "C": [48, 52, 55], "Am": [45, 48, 52], "F": [41, 45, 48], "G": [43, 47, 50], "Dm": [50, 53, 57], "Em": [52, 55, 59],
    "G7": [43, 47, 50, 53], "Fmaj7": [41, 45, 48, 52], "Em7": [40, 43, 47, 50], "Dm7": [38, 41, 45, 48], "Cmaj7": [36, 40, 43, 47],
    "Bbmaj7": [46, 50, 53, 57], "Am7": [45, 48, 52, 55], "Gm7": [43, 46, 50, 53], "Csus": [36, 41, 43, 48],
}

# ═══ 1. home: 포근한 겨울 가게 (92bpm, 16마디) ═══
def home():
    bpm = 92; b = 60 / bpm; bars = 16; total = bars * 4 * b
    m = Mix(total)
    prog = ["C", "Am", "F", "G", "C", "Am", "Dm", "C", "F", "G", "Em", "Am", "F", "G", "C", "G7"]
    mel = [  # (마디, 박, 음, 길이)
        (0, 0, 76, 1), (0, 1, 79, 1), (0, 2, 81, 1), (0, 3, 79, 1), (1, 0, 76, 2), (1, 2, 72, 2),
        (2, 0, 77, 1), (2, 1, 81, 1), (2, 2, 84, 1), (2, 3, 81, 1), (3, 0, 79, 3), (3, 3, 74, 1),
        (4, 0, 76, 1), (4, 1, 79, 1), (4, 2, 84, 1), (4, 3, 83, 1), (5, 0, 81, 2), (5, 2, 76, 2),
        (6, 0, 77, 1), (6, 1, 81, 1), (6, 2, 79, 1), (6, 3, 74, 1), (7, 0, 72, 3),
        (8, 0, 81, 1), (8, 1, 84, 1), (8, 2, 81, 1), (8, 3, 77, 1), (9, 0, 79, 1), (9, 1, 83, 1), (9, 2, 86, 2),
        (10, 0, 76, 1), (10, 1, 79, 1), (10, 2, 83, 1), (10, 3, 79, 1), (11, 0, 81, 2), (11, 2, 84, 1), (11, 3, 83, 1),
        (12, 0, 81, 1), (12, 1, 77, 1), (12, 2, 72, 1), (12, 3, 77, 1), (13, 0, 79, 2), (13, 2, 81, 1), (13, 3, 83, 1),
        (14, 0, 84, 2), (14, 2, 79, 1), (14, 3, 76, 1), (15, 0, 72, 2), (15, 2, 67, 1), (15, 3, 74, 1),
    ]
    for bar, beat, note, ln in mel:
        at = (bar * 4 + beat) * b
        m.add(at, celesta(N(note), ln * b), 0.32, -0.15)
        m.add(at + 0.01, marimba(N(note - 12), ln * b), 0.2, 0.2)
    for i, c in enumerate(prog):
        notes = CH[c]
        m.add(i * 4 * b, pad([N(x + 12) for x in notes], 4 * b + 0.3), 0.09)
        for k in range(8):   # 퉁기는 반주 (8분음표)
            x = notes[[0, 1, 2, 1, 0, 2, 1, 2][k] % len(notes)] + 12
            m.add((i * 4 + k * 0.5) * b, pluck(N(x), b * 0.5), 0.16, 0.35 if k % 2 else -0.25)
        for beat in (0, 2):
            m.add((i * 4 + beat) * b, bass(N(notes[0] - 12 if notes[0] > 40 else notes[0]), b * 1.6), 0.36)
        m.add(i * 4 * b, kick(), 0.18)
        for k in range(8): m.add((i * 4 + k * 0.5) * b, shaker(), 0.06 if k % 2 else 0.035, 0.3)
        if i % 2 == 1: m.add((i * 4 + 1) * b, sleigh(), 0.07, -0.4); m.add((i * 4 + 3) * b, sleigh(), 0.07, -0.4)
    finish(m, total, "bgm_home", wet=0.25)

# ═══ 2. play: 차분한 집중 (72bpm, 16마디, 북 없음) ═══
def play():
    bpm = 72; b = 60 / bpm; bars = 16; total = bars * 4 * b
    m = Mix(total)
    prog = ["Fmaj7", "Em7", "Dm7", "Cmaj7", "Bbmaj7", "Am7", "Gm7", "Csus"] * 2
    pattern = [0, 2, 3, 1, 2, 3, 0, 2]   # 화음 안에서 오르내리는 오르골
    for i, c in enumerate(prog):
        notes = CH[c]
        m.add(i * 4 * b, pad([N(x + 12) for x in notes], 4 * b + 0.6), 0.14)
        m.add(i * 4 * b, bass(N(notes[0] - 12 if notes[0] >= 40 else notes[0]), 3.5 * b), 0.22)
        for k in range(8):
            if (i + k) % 5 == 4: continue   # 조금씩 비워 숨 쉬게
            x = notes[pattern[(k + i) % 8] % len(notes)] + 24
            m.add((i * 4 + k * 0.5) * b, musicbox(N(x), b * 0.5), 0.16 if k % 2 == 0 else 0.1, -0.3 + 0.6 * (k / 7))
        if i % 4 == 0:   # 가끔 높은 종
            m.add((i * 4 + 2) * b, celesta(N(notes[-1] + 36), 2 * b), 0.07, 0.4)
    finish(m, total, "bgm_play", wet=0.35, gain=0.7)

# ═══ 3. rush: 신나는 포장 (132bpm, 16마디) ═══
def rush():
    bpm = 132; b = 60 / bpm; bars = 16; total = bars * 4 * b
    m = Mix(total)
    prog = ["C", "G", "Am", "F"] * 2 + ["C", "G", "F", "G"] * 2
    arps = {"C": [72, 76, 79, 76, 72, 76, 79, 84], "G": [71, 74, 79, 74, 71, 74, 79, 83], "Am": [69, 72, 76, 72, 69, 72, 76, 81], "F": [65, 69, 72, 69, 65, 69, 72, 77]}
    tune = [76, 76, 79, 76, 74, 74, 79, 74, 72, 72, 76, 79, 77, 76, 74, 79]
    for i, c in enumerate(prog):
        notes = CH[c]
        if i < 8:
            for k, x in enumerate(arps[c]): m.add((i * 4 + k * 0.5) * b, marimba(N(x), b * 0.4), 0.26, 0.25 if k % 2 else -0.15)
        else:
            for k in range(4):
                x = tune[((i - 8) * 4 + k) % len(tune)]
                m.add((i * 4 + k) * b, marimba(N(x), b * 0.8), 0.3, -0.1)
                m.add((i * 4 + k) * b, celesta(N(x + 12), b * 0.6), 0.12, 0.2)
        root = notes[0] - 12 if notes[0] >= 40 else notes[0]
        for k in range(8): m.add((i * 4 + k * 0.5) * b, bass(N(root + (12 if k % 2 else 0)), b * 0.45), 0.3)
        m.add(i * 4 * b, pad([N(x + 12) for x in notes], 4 * b), 0.06)
        for beat in (0, 2): m.add((i * 4 + beat) * b, kick(), 0.32)
        for beat in (1, 3): m.add((i * 4 + beat) * b, clap(), 0.22, 0.1)
        for k in range(16): m.add((i * 4 + k * 0.25) * b, shaker(), 0.05 if k % 2 else 0.03, 0.35)
        m.add((i * 4 + 3.5) * b, woodblock(), 0.12, -0.35)
        if i % 4 == 3: m.add((i * 4 + 2.75) * b, woodblock(), 0.1, 0.35)
    finish(m, total, "bgm_rush", wet=0.15, gain=0.8)

home(); play(); rush()
