"""Generate the original Fitness in-app cues; standard library only."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 24000
OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"

# onset, duration, MIDI note, gain, pitch glide in semitones
CUES = {
    "silent_alert": [(0, .15, 76, .61, 0), (.095, .21, 81, .46, 0)],
    "sparkle_water": [(0, .17, 76, .63, 2), (.082, .18, 83, .40, 0)],
    "sparkle_workout": [(0, .24, 69, .52, 0), (.082, .24, 76, .55, 0),
                        (.16, .25, 81, .49, 0), (.245, .28, 85, .32, 0)],
    "sparkle_goal": [(0, .28, 79, .54, 0), (.068, .27, 83, .43, 0),
                     (.135, .29, 86, .40, 0), (.20, .30, 91, .29, 0),
                     (.24, .24, 95, .12, 0)],
}

def encode(name, notes):
    mix = [0.0] * math.ceil(RATE * (max(t + d for t, d, *_ in notes) + .012))
    for onset, duration, note, gain, glide in notes:
        frequency = 440 * 2 ** ((note - 69) / 12)
        phase = 0
        start, length = round(onset * RATE), round(duration * RATE)
        for i in range(length):
            t = i / RATE
            phase += math.tau * frequency * 2 ** (glide * (1 - math.exp(-27*t)) / 12) / RATE
            envelope = min(t / .008, 1) * min((duration - t) / .045, 1) * math.exp(-t / (duration*.42))
            timbre = (math.sin(phase) + .17*math.sin(2.002*phase)*math.exp(-21*t)
                      + .065*math.sin(3.76*phase)*math.exp(-35*t))
            mix[start + i] += envelope * gain * timbre
    peak = max(abs(x) for x in mix)
    pcm = struct.pack("<" + "h" * len(mix), *(round(x * 10000 / peak) for x in mix))
    with wave.open(str(OUT / (name + ".wav")), "wb") as f:
        f.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        f.writeframes(pcm)

def encode_control(name, duration, start_hz, end_hz, peak):
    """A small mechanical transient with a short, damped body; not a chime."""
    rng = random.Random(26)
    samples = []
    phase = 0.0
    low = 0.0
    for i in range(round(duration * RATE)):
        t = i / RATE
        noise = rng.uniform(-1, 1)
        low += .38 * (noise - low)
        frequency = end_hz + (start_hz - end_hz) * math.exp(-t / .011)
        phase += math.tau * frequency / RATE
        edge = min(1, t / .0016) * min(1, (duration - t - 1/RATE) / .008)
        body = (.80 * math.sin(phase) + .20 * math.sin(2.08 * phase)) * math.exp(-t / .009)
        click = (noise - low) * .35 * math.exp(-t / .003)
        samples.append(max(0, edge) * (body + click))
    gain = peak / max(abs(sample) for sample in samples)
    pcm = struct.pack("<" + "h" * len(samples), *(round(gain * sample) for sample in samples))
    with wave.open(str(OUT / (name + ".wav")), "wb") as f:
        f.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        f.writeframes(pcm)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, notes in CUES.items():
        encode(name, notes)
    encode_control("sparkle_tap", .036, 1080, 840, 6500)
    encode_control("sparkle_back", .057, 860, 510, 5900)
