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
    # Warm glass and felt, with a shared A/E motif for the Fitness identity.
    "silent_alert": [(0, .21, 69, .48, 0), (.083, .24, 76, .65, 0), (.158, .27, 81, .44, 0)],
    "alert_rest": [(0, .19, 76, .58, 0), (.139, .26, 76, .63, 0), (.212, .21, 81, .24, 0)],
    "alert_checkin": [(0, .21, 76, .46, 0), (.112, .23, 73, .62, 0)],
    "alert_walk": [(0, .15, 69, .56, 0), (.11, .18, 71, .54, 0), (.21, .22, 76, .53, 0)],
    "alert_achievement": [(0, .23, 76, .59, 0), (.088, .23, 81, .51, 0), (.182, .26, 85, .44, 0)],
    "sparkle_water": [(0, .15, 76, .64, 3), (.072, .14, 83, .30, -2)],
    "sparkle_workout": [(0, .21, 69, .58, 0), (.086, .23, 73, .49, 0),
                        (.17, .25, 76, .46, 0), (.246, .28, 81, .37, 0)],
    "sparkle_goal": [(0, .22, 81, .49, 0), (.065, .23, 85, .43, 0),
                     (.125, .26, 88, .41, 0), (.196, .30, 93, .28, 0)],
    "cue_set": [(0, .117, 69, .55, 0), (.045, .12, 76, .44, 0)],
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
            timbre = (.88*math.sin(phase) + .09*math.sin(.502*phase)*math.exp(-8*t)
                      + .23*math.sin(1.997*phase)*math.exp(-25*t)
                      + .085*math.sin(3.31*phase)*math.exp(-33*t)
                      + .035*math.sin(5.07*phase)*math.exp(-70*t))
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
    encode_control("cue_menu", .065, 630, 1080, 6350)
    encode_control("cue_tab", .047, 780, 1020, 5950)
