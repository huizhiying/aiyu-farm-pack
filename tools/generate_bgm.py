# -*- coding: utf-8 -*-
"""
像素小农场 内置背景音乐生成脚本 v2（原创、程序合成、无采样、无第三方素材）。
v2 修正：v1 的主旋律颤音写成了不断累积的相位偏移，音高会越飘越离谱（听着像“毒蘑菇”）；
        本版改为正确的轻微颤音并重新编曲，走温暖木琴/尤克里里/八音盒的轻松田园风。
生成两首轻松愉快的循环 BGM：
  1. 田园晨风 (bgm_meadow.ogg) —— 90 BPM，C 大调，12 小节约 32 秒
  2. 丰收小舞曲 (bgm_harvest.ogg) —— 104 BPM，G 大调，16 小节约 37 秒
依赖：numpy + imageio_ffmpeg（仅用于把 WAV 压成 OGG）
运行：python generate_bgm.py
"""
import os
import subprocess
import tempfile
import wave
import numpy as np

try:
    import imageio_ffmpeg
except Exception:
    imageio_ffmpeg = None

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "res", "raw")
os.makedirs(OUT_DIR, exist_ok=True)


def hz(m):
    return 440.0 * (2.0 ** ((m - 69) / 12.0))


def note(name):
    """科学音高记号 -> MIDI，如 C4=60, A4=69。"""
    base = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}
    n = name[0]
    rest = name[1:]
    acc = 0
    if rest.startswith("#"):
        acc = 1
        rest = rest[1:]
    elif rest.startswith("b"):
        acc = -1
        rest = rest[1:]
    octv = int(rest)
    return 12 * (octv + 1) + base[n] + acc


class Mixer:
    """循环混音：音符尾巴超出循环末尾会绕回开头，保证循环接缝无缝。"""

    def __init__(self, seconds):
        self.n = int(round(seconds * SR))
        self.buf = np.zeros(self.n, dtype=np.float64)

    def add(self, start_sec, samples):
        if samples is None or len(samples) == 0:
            return
        start = int(round(start_sec * SR)) % self.n
        first = min(len(samples), self.n - start)
        self.buf[start:start + first] += samples[:first]
        if first < len(samples):
            rest = samples[first:]
            # 尾巴超过一整圈的情况极少，按循环继续叠加即可
            pos = 0
            while pos < len(rest):
                room = self.n - pos
                take = min(room, len(rest) - pos)
                self.buf[pos:pos + take] += rest[pos:pos + take]
                pos += take

    def reverb(self, taps=((0.091, 0.055), (0.143, 0.038), (0.211, 0.026))):
        """一点点空间感，幅度很小避免糊成一团。"""
        wet = self.buf.copy()
        for delay, gain in taps:
            wet += gain * np.roll(self.buf, int(delay * SR))
        self.buf = wet

    def normalize(self, rms_db=-17.5, peak_max=0.90):
        rms = float(np.sqrt(np.mean(self.buf * self.buf)))
        if rms > 1e-9:
            self.buf *= (10.0 ** (rms_db / 20.0)) / rms
        peak = float(np.max(np.abs(self.buf)))
        if peak > peak_max:
            self.buf *= peak_max / peak
        return self.buf


def _fade_out(sig, sec=0.04):
    n = len(sig)
    f = min(int(sec * SR), n)
    if f > 0:
        sig[-f:] *= np.linspace(1.0, 0.0, f)
    return sig


def _fade_in(sig, sec=0.004):
    n = len(sig)
    a = min(int(sec * SR), n)
    if a > 0:
        sig[:a] *= np.linspace(0.0, 1.0, a)
    return sig


def soft_lead(midi, dur=0.8, amp=0.19, vib_depth=0.0032):
    """柔和的陶笛/口哨主旋律。轻微颤音用正确的相位积分（相对音高只飘 ±0.06 个半音）。"""
    f = hz(midi)
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    # 颤音 0.2s 后淡入，变化很小，只是让长音不那么死板
    v_env = np.clip((t - 0.20) / 0.35, 0.0, 1.0)
    inst = f * (1.0 + vib_depth * np.sin(2.0 * np.pi * 5.0 * t) * v_env)
    phase = 2.0 * np.pi * np.cumsum(inst) / SR
    sig = np.sin(phase) + 0.10 * np.sin(2.0 * phase) + 0.025 * np.sin(3.0 * phase)
    e = np.ones(n)
    att = min(int(0.045 * SR), n // 2)
    rel = min(int(0.09 * SR), n // 2)
    if att > 0:
        e[:att] = np.linspace(0.0, 1.0, att) ** 1.4
    if rel > 0:
        e[-rel:] = np.linspace(1.0, 0.0, rel) ** 1.3
    return amp * sig * e


def music_box(midi, dur=1.3, amp=0.16, decay=0.48):
    """八音盒/钟琴：清脆但不刺耳。"""
    f = hz(midi)
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    w = 2.0 * np.pi * f * t
    sig = (np.sin(w) * np.exp(-t / decay)
           + 0.24 * np.sin(2.0 * w) * np.exp(-t / (decay * 0.52))
           + 0.07 * np.sin(4.0 * w) * np.exp(-t / (decay * 0.22)))
    sig = _fade_in(sig, 0.003)
    sig = _fade_out(sig, 0.04)
    return amp * sig


def pluck(midi, dur=0.85, amp=0.2, decay=0.26):
    """尼龙吉他/尤克里里拨弦：暖、圆润，高次泛音衰减快。"""
    f = hz(midi)
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    w = 2.0 * np.pi * f * t
    sig = np.zeros(n)
    for k in range(1, 5):
        sig += (1.0 / (k ** 1.7)) * np.sin(k * w) * np.exp(-t / (decay / (k ** 0.75)))
    sig = _fade_in(sig, 0.003)
    sig = _fade_out(sig, 0.04)
    return amp * sig


def bass(midi, dur=0.9, amp=0.32):
    """温和的低音提琴感，不轰头。"""
    f = hz(midi)
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    w = 2.0 * np.pi * f * t
    sig = (np.sin(w) + 0.18 * np.sin(2.0 * w)) * np.exp(-t / 0.42)
    sig = _fade_in(sig, 0.012)
    sig = _fade_out(sig, 0.06)
    return amp * sig


def pad(midi_list, dur, amp=0.05):
    """很轻的暖垫音铺底，缓起缓收，不抢主旋律。"""
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    sig = np.zeros(n)
    for m in midi_list:
        f = hz(m)
        w = 2.0 * np.pi * f * t
        sig += np.sin(w) + 0.12 * np.sin(2.0 * w) + 0.04 * np.sin(3.0 * w)
    att = min(int(0.35 * SR), n // 3)
    rel = min(int(0.45 * SR), n // 2)
    e = np.ones(n)
    if att > 0:
        e[:att] = np.linspace(0.0, 1.0, att) ** 1.2
    if rel > 0:
        e[-rel:] = np.linspace(1.0, 0.0, rel) ** 1.2
    return amp * sig * e / max(1, len(midi_list))


def shaker(dur=0.08, amp=0.035, seed=1):
    rng = np.random.default_rng(seed)
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    hp = np.zeros(n)
    if n > 1:
        hp[1:] = noise[1:] - 0.94 * noise[:-1]
    env = np.exp(-t / 0.022)
    a = min(int(0.004 * SR), n)
    if a > 0:
        env[:a] *= np.linspace(0.0, 1.0, a)
    return amp * hp * env


def soft_kick(dur=0.17, amp=0.14):
    n = max(1, int(dur * SR))
    t = np.arange(n) / SR
    f = 52.0 + 48.0 * np.exp(-t / 0.035)
    phase = 2.0 * np.pi * np.cumsum(f) / SR
    env = np.exp(-t / 0.055)
    env = _fade_in(env, 0.004)
    return amp * np.sin(phase) * env


def strum(mx, tsec, midis, amp=0.10, spread=0.014, decay=0.22):
    """轻扫弦：几个和弦音依次错开一点点。"""
    for i, m in enumerate(midis):
        mx.add(tsec + i * spread, pluck(m, dur=0.62, amp=amp, decay=decay))


CHORDS = {
    # 和弦名: (铺底音, 低音根音, 扫弦/分解用音)
    "C":  ([("C4"), ("E4"), ("G4")], "C2", ["C4", "E4", "G4", "C5"]),
    "Am": (["A3", "C4", "E4"], "A2", ["A3", "C4", "E4", "A4"]),
    "F":  (["F3", "A3", "C4"], "F2", ["F3", "A3", "C4", "F4"]),
    "G":  (["G3", "B3", "D4"], "G2", ["G3", "B3", "D4", "G4"]),
    "Em": (["E3", "G3", "B3"], "E2", ["E3", "G3", "B3", "E4"]),
    "D":  (["D3", "F#3", "A3"], "D2", ["D3", "F#3", "A3", "D4"]),
}


def ch(name):
    tones, bass_n, arp = CHORDS[name]
    return [note(x) for x in tones], note(bass_n), [note(x) for x in arp]


# ============================================================
# 曲 1：田园晨风（90 BPM，C 大调，12 小节 ≈ 32 秒）
# ============================================================
def build_meadow():
    bpm = 90.0
    beat = 60.0 / bpm
    bar_chords = ["C", "Am", "F", "G",
                  "C", "Am", "F", "G",
                  "C", "F", "G", "C"]
    bars = len(bar_chords)
    mx = Mixer(bars * 4 * beat)

    for bar, name in enumerate(bar_chords):
        tones, bass_n, arp = ch(name)
        b0 = bar * 4 * beat
        # 暖垫音铺底
        mx.add(b0, pad(tones, dur=4 * beat + 0.05, amp=0.042))
        # 低音：第 1 拍 + 第 3 拍轻一点
        mx.add(b0, bass(bass_n, dur=1.9 * beat, amp=0.30))
        mx.add(b0 + 2 * beat, bass(bass_n, dur=1.5 * beat, amp=0.19))
        # 木吉他/尤克里里分解和弦（八分音符，强弱分明）
        idx_pat = [0, 1, 2, 3, 2, 1, 2, 1]
        amp_pat = [0.17, 0.105, 0.13, 0.12, 0.10, 0.085, 0.11, 0.085]
        for i in range(8):
            mx.add(b0 + i * 0.5 * beat,
                   pluck(arp[idx_pat[i]], dur=beat * 0.95, amp=amp_pat[i], decay=0.22))
        # 轻沙锤
        for i in range(8):
            mx.add(b0 + i * 0.5 * beat,
                   shaker(amp=0.030 if i % 2 == 0 else 0.018, seed=bar * 10 + i))
        # 很轻的软底鼓，第 1 拍
        mx.add(b0, soft_kick(amp=0.11))

    # 主旋律（每小节：偏移拍, 音名, 拍长）——全部贴着和弦走，留呼吸
    melody = [
        # 1 C
        [(0.0, "E5", 1.0), (1.0, "G5", 0.5), (1.5, "A5", 0.5), (2.0, "G5", 1.0), (3.0, "E5", 1.0)],
        # 2 Am
        [(0.0, "C5", 1.0), (1.0, "E5", 0.5), (1.5, "G5", 0.5), (2.0, "E5", 2.0)],
        # 3 F
        [(0.0, "A5", 1.0), (1.0, "C6", 0.5), (1.5, "A5", 0.5), (2.0, "G5", 1.0), (3.0, "A5", 1.0)],
        # 4 G
        [(0.0, "G5", 1.0), (1.0, "A5", 0.5), (1.5, "G5", 0.5), (2.0, "D5", 2.0)],
        # 5 C
        [(0.0, "E5", 0.5), (0.5, "G5", 0.5), (1.0, "C6", 1.0), (2.0, "A5", 0.5), (2.5, "G5", 0.5), (3.0, "E5", 1.0)],
        # 6 Am
        [(0.0, "A5", 1.0), (1.0, "G5", 0.5), (1.5, "E5", 0.5), (2.0, "C5", 2.0)],
        # 7 F
        [(0.0, "F5", 0.5), (0.5, "A5", 0.5), (1.0, "C6", 1.0), (2.0, "A5", 1.0), (3.0, "F5", 1.0)],
        # 8 G
        [(0.0, "G5", 1.0), (1.0, "B5", 0.5), (1.5, "A5", 0.5), (2.0, "G5", 1.0), (3.0, "D5", 1.0)],
        # 9 C
        [(0.0, "E5", 0.5), (0.5, "G5", 0.5), (1.0, "C6", 1.0), (2.0, "G5", 0.5), (2.5, "A5", 0.5), (3.0, "G5", 1.0)],
        # 10 F
        [(0.0, "A5", 1.0), (1.0, "G5", 0.5), (1.5, "F5", 0.5), (2.0, "A5", 1.0), (3.0, "C6", 1.0)],
        # 11 G
        [(0.0, "D6", 0.5), (0.5, "B5", 0.5), (1.0, "G5", 1.0), (2.0, "A5", 0.5), (2.5, "B5", 0.5), (3.0, "D6", 1.0)],
        # 12 C
        [(0.0, "C6", 1.5), (1.5, "G5", 0.5), (2.0, "E5", 1.0), (3.0, "C5", 1.0)],
    ]
    for bar, notes in enumerate(melody):
        b0 = bar * 4 * beat
        for (off, nm, bl) in notes:
            m = note(nm)
            tsec = b0 + off * beat
            mx.add(tsec, soft_lead(m, dur=bl * beat * 0.96 + 0.06, amp=0.185))
            # 小节开头用八音盒轻轻点一下高八度，增加田园清亮感
            if off == 0.0:
                mx.add(tsec, music_box(m + 12, dur=1.0, amp=0.045, decay=0.40))
            elif bl >= 1.0:
                mx.add(tsec, music_box(m + 12, dur=0.8, amp=0.030, decay=0.32))

    # 每 4 小节末尾加一个很轻的高音铃铛，衔接段落
    for bar in (3, 7, 11):
        b0 = bar * 4 * beat
        mx.add(b0 + 3.5 * beat, music_box(note("G5") + 12, dur=1.1, amp=0.038, decay=0.45))

    mx.reverb()
    return mx.normalize(rms_db=-17.5)


# ============================================================
# 曲 2：丰收小舞曲（104 BPM，G 大调，16 小节 ≈ 37 秒）
# ============================================================
def build_harvest():
    bpm = 104.0
    beat = 60.0 / bpm
    bar_chords = ["G", "Em", "C", "D",
                  "G", "Em", "C", "D",
                  "G", "C", "G", "D",
                  "Em", "C", "D", "G"]
    bars = len(bar_chords)
    mx = Mixer(bars * 4 * beat)

    for bar, name in enumerate(bar_chords):
        tones, bass_n, arp = ch(name)
        b0 = bar * 4 * beat
        # 软垫音
        mx.add(b0, pad(tones, dur=4 * beat + 0.05, amp=0.036))
        # 低音：1、3 拍；第 3 拍更轻
        mx.add(b0, bass(bass_n, dur=1.6 * beat, amp=0.33))
        mx.add(b0 + 2 * beat, bass(bass_n, dur=1.3 * beat, amp=0.22))
        # 轻快切分木琴/尤克里里：1、2、3、4 拍轻扫弦，反拍单音点缀
        strum(mx, b0, arp[:3], amp=0.070, spread=0.012, decay=0.20)
        strum(mx, b0 + 2 * beat, arp[:3], amp=0.060, spread=0.012, decay=0.20)
        for i, off in enumerate((0.5, 1.5, 2.5, 3.5)):
            mx.add(b0 + off * beat,
                   pluck(arp[3] if i % 2 == 0 else arp[2], dur=beat * 0.55,
                         amp=0.080 if i % 2 == 0 else 0.060, decay=0.16))
        # 沙锤八分音符
        for i in range(8):
            mx.add(b0 + i * 0.5 * beat,
                   shaker(amp=0.034 if i % 2 == 0 else 0.020, seed=1000 + bar * 10 + i))
        # 软底鼓：1、3 拍
        mx.add(b0, soft_kick(amp=0.13))
        mx.add(b0 + 2 * beat, soft_kick(amp=0.09))

    # 主旋律（轻快但有留白，全部按和弦写）
    melody = [
        # 1 G
        [(0.0, "B4", 0.5), (0.5, "D5", 0.5), (1.0, "G5", 1.0), (2.0, "E5", 0.5), (2.5, "D5", 0.5), (3.0, "B4", 1.0)],
        # 2 Em
        [(0.0, "E5", 1.0), (1.0, "G5", 0.5), (1.5, "E5", 0.5), (2.0, "B4", 1.0), (3.0, "D5", 1.0)],
        # 3 C
        [(0.0, "C5", 0.5), (0.5, "E5", 0.5), (1.0, "G5", 1.0), (2.0, "E5", 0.5), (2.5, "D5", 0.5), (3.0, "C5", 1.0)],
        # 4 D
        [(0.0, "D5", 1.0), (1.0, "F#5", 0.5), (1.5, "A5", 0.5), (2.0, "F#5", 1.0), (3.0, "D5", 1.0)],
        # 5 G
        [(0.0, "G5", 0.5), (0.5, "A5", 0.5), (1.0, "B5", 1.0), (2.0, "G5", 0.5), (2.5, "D5", 0.5), (3.0, "B4", 1.0)],
        # 6 Em
        [(0.0, "E5", 0.5), (0.5, "G5", 0.5), (1.0, "B5", 1.0), (2.0, "A5", 0.5), (2.5, "G5", 0.5), (3.0, "E5", 1.0)],
        # 7 C
        [(0.0, "E5", 0.5), (0.5, "G5", 0.5), (1.0, "C6", 1.0), (2.0, "B5", 0.5), (2.5, "G5", 0.5), (3.0, "E5", 1.0)],
        # 8 D
        [(0.0, "D5", 0.5), (0.5, "F#5", 0.5), (1.0, "A5", 1.0), (2.0, "B5", 0.5), (2.5, "A5", 0.5), (3.0, "F#5", 1.0)],
        # 9 G
        [(0.0, "B5", 1.0), (1.0, "G5", 0.5), (1.5, "D5", 0.5), (2.0, "G5", 1.0), (3.0, "A5", 0.5), (3.5, "B5", 0.5)],
        # 10 C
        [(0.0, "C6", 1.0), (1.0, "G5", 0.5), (1.5, "E5", 0.5), (2.0, "G5", 1.0), (3.0, "E5", 1.0)],
        # 11 G
        [(0.0, "D5", 0.5), (0.5, "G5", 0.5), (1.0, "B5", 1.0), (2.0, "A5", 0.5), (2.5, "G5", 0.5), (3.0, "D5", 1.0)],
        # 12 D
        [(0.0, "A5", 1.0), (1.0, "F#5", 0.5), (1.5, "D5", 0.5), (2.0, "E5", 0.5), (2.5, "F#5", 0.5), (3.0, "A5", 1.0)],
        # 13 Em
        [(0.0, "B5", 1.0), (1.0, "G5", 0.5), (1.5, "E5", 0.5), (2.0, "G5", 1.0), (3.0, "B5", 0.5), (3.5, "A5", 0.5)],
        # 14 C
        [(0.0, "G5", 1.0), (1.0, "E5", 0.5), (1.5, "C5", 0.5), (2.0, "E5", 0.5), (2.5, "G5", 0.5), (3.0, "C6", 1.0)],
        # 15 D
        [(0.0, "D5", 1.0), (1.0, "F#5", 0.5), (1.5, "A5", 0.5), (2.0, "B5", 1.0), (3.0, "A5", 0.5), (3.5, "F#5", 0.5)],
        # 16 G
        [(0.0, "G5", 1.5), (1.5, "D5", 0.5), (2.0, "B4", 1.0), (3.0, "G4", 1.0)],
    ]
    for bar, notes in enumerate(melody):
        b0 = bar * 4 * beat
        for (off, nm, bl) in notes:
            m = note(nm)
            tsec = b0 + off * beat
            mx.add(tsec, soft_lead(m, dur=bl * beat * 0.95 + 0.05, amp=0.180))
            # 木琴轻轻跟一下旋律重音，让舞曲更弹跳
            if bl >= 0.5:
                mx.add(tsec, pluck(m, dur=0.38, amp=0.060, decay=0.12))
            if off == 0.0 and bl >= 1.0:
                mx.add(tsec, music_box(m + 12, dur=0.75, amp=0.028, decay=0.30))

    # 第 4、8、12 小节最后一拍加一个轻巧上行小过门（木琴）
    fills = {
        3: [(3.0, "D6"), (3.25, "E6"), (3.5, "F#6"), (3.75, "A6")],
        7: [(3.0, "D6"), (3.25, "B5"), (3.5, "A5"), (3.75, "F#5")],
        11: [(3.0, "G5"), (3.25, "A5"), (3.5, "F#5"), (3.75, "A5")],
    }
    for bar, seq in fills.items():
        b0 = bar * 4 * beat
        for off, nm in seq:
            mx.add(b0 + off * beat, pluck(note(nm), dur=0.3, amp=0.065, decay=0.10))

    mx.reverb()
    return mx.normalize(rms_db=-17.0)


def write_wav(path, buf):
    data = np.clip(buf, -1.0, 1.0)
    pcm = (data * 32767.0).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def encode_ogg(wav_path, ogg_path):
    if imageio_ffmpeg is not None:
        try:
            ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
            cmd = [ffmpeg, "-y", "-loglevel", "error", "-i", wav_path,
                   "-ac", "1", "-ar", str(SR), "-c:a", "libvorbis", "-q:a", "4", ogg_path]
            r = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            if r.returncode == 0 and os.path.exists(ogg_path) and os.path.getsize(ogg_path) > 1000:
                return True
            print("ffmpeg libvorbis failed:", r.stderr.decode("utf-8", "ignore")[:300])
        except Exception as e:
            print("ffmpeg exception:", e)
    return False


def main():
    tmpdir = tempfile.mkdtemp(prefix="farm_bgm_")
    for fname, builder in (("bgm_meadow", build_meadow), ("bgm_harvest", build_harvest)):
        print("generating", fname, "...")
        buf = builder()
        rms = float(np.sqrt(np.mean(buf * buf)))
        print("  peak", round(float(np.max(np.abs(buf))), 3), "rms_db",
              round(20 * np.log10(rms + 1e-9), 1))
        wav_path = os.path.join(tmpdir, fname + ".wav")
        write_wav(wav_path, buf)
        ogg_path = os.path.join(OUT_DIR, fname + ".ogg")
        if encode_ogg(wav_path, ogg_path):
            print("  ->", ogg_path, round(os.path.getsize(ogg_path) / 1024, 1), "KB")
        else:
            wav_out = os.path.join(OUT_DIR, fname + ".wav")
            write_wav(wav_out, buf)
            print("  -> fallback wav", wav_out, round(os.path.getsize(wav_out) / 1024, 1), "KB")


if __name__ == "__main__":
    main()