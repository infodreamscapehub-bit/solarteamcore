"""Genereaza sunete de motor originale (sinteza procedurala), loop perfect.
Fiecare fisier e inregistrat la turatia 'rpm'; jocul ii schimba pitch-ul 0.5..1.2 dupa viteza.
Uz: python3 gen.py <out_dir> [preview.wav]
Poti inlocui oricare .ogg cu o inregistrare proprie (mono, loop)."""
import sys, os, subprocess, numpy as np
SR = 44100
rng = np.random.default_rng(7)

# cyl, rpm, uneven(0..1), formante [(Hz, decay_ms, gain)], noise, rasp, turbo, clatter, lowpass
P = {
 "i4":     dict(cyl=4,  rpm=2600, uneven=.08, f=[(140,35,1),(420,12,.45),(1500,4,.18)], noise=.25, rasp=.10, turbo=0,   clat=0,   lp=5000),
 "i6":     dict(cyl=6,  rpm=2600, uneven=.04, f=[(170,30,1),(520,10,.5),(2100,4,.25)],  noise=.20, rasp=.18, turbo=.05, clat=0,   lp=7000),
 "v6":     dict(cyl=6,  rpm=2700, uneven=.15, f=[(150,32,1),(480,11,.5),(1800,4,.2)],   noise=.22, rasp=.15, turbo=.08, clat=0,   lp=6500),
 "v8":     dict(cyl=8,  rpm=2200, uneven=.35, f=[(95,55,1),(260,18,.6),(900,6,.25)],    noise=.30, rasp=.20, turbo=0,   clat=0,   lp=5000),
 "v10":    dict(cyl=10, rpm=3200, uneven=.10, f=[(210,22,1),(650,9,.6),(2600,3,.3)],    noise=.18, rasp=.28, turbo=0,   clat=0,   lp=9000),
 "v12":    dict(cyl=12, rpm=3000, uneven=.03, f=[(240,20,1),(760,8,.6),(3000,3,.35)],   noise=.15, rasp=.30, turbo=0,   clat=0,   lp=10000),
 "flat6":  dict(cyl=6,  rpm=2800, uneven=.22, f=[(130,30,1),(390,14,.55),(1300,5,.3)],  noise=.25, rasp=.22, turbo=.06, clat=0,   lp=7000),
 "diesel": dict(cyl=4,  rpm=1700, uneven=.06, f=[(80,45,1),(220,16,.4),(700,6,.15)],    noise=.35, rasp=.05, turbo=.10, clat=.55, lp=4000),
 "moto":   dict(cyl=4,  rpm=5200, uneven=.05, f=[(300,14,1),(900,6,.5),(3200,2,.3)],    noise=.20, rasp=.30, turbo=0,   clat=0,   lp=11000),
}

def circ_conv(x, h):
    n = len(x); H = np.fft.rfft(h[:n] if len(h) >= n else np.pad(h, (0, n - len(h))))
    return np.fft.irfft(np.fft.rfft(x) * H, n)

def lowpass(x, fc):
    X = np.fft.rfft(x); fr = np.fft.rfftfreq(len(x), 1 / SR)
    X *= 1 / np.sqrt(1 + (fr / fc) ** 4); X[fr < 30] = 0
    return np.fft.irfft(X, len(x))

def make(p, seconds=2.4):
    cycle = int(round(SR * 120.0 / p["rpm"]))          # 2 ture = un ciclu complet
    ncyc = max(4, int(round(seconds * SR / cycle)))
    n = cycle * ncyc
    pulses = np.zeros(n); clicks = np.zeros(n)
    cyl = p["cyl"]
    # amplitudini per cilindru (fix pe ciclu -> "burble" la V8 cross-plane)
    base = 1 - p["uneven"] * rng.random(cyl)
    if cyl == 8: base[[1, 2, 5, 6]] *= 1 - p["uneven"] * .8
    for c in range(ncyc):
        for k in range(cyl):
            off = p["uneven"] * .25 * (rng.random() - .5)
            pos = int((c + (k + off) / cyl) * cycle) % n
            pulses[pos] += base[k] * (1 + .12 * (rng.random() - .5))
            clicks[pos] += 1
    t = np.arange(int(SR * .12)) / SR
    ir = sum(g * np.exp(-t / (d / 1000)) * np.sin(2 * np.pi * fz * t) for fz, d, g in p["f"])
    body = circ_conv(pulses, ir)
    # zgomot de evacuare modulat de puls
    env = circ_conv(pulses, np.exp(-t / .006))
    noise = lowpass(rng.standard_normal(n), 2500) * env * p["noise"] * 3
    rasp = lowpass(np.diff(np.r_[body[-1], body]) , p["lp"]) * p["rasp"] * 8
    out = body + noise + rasp
    if p["clat"]:
        click_ir = np.exp(-t / .0008) * rng.standard_normal(len(t))
        cl = circ_conv(clicks, click_ir)
        out += lowpass(cl, 6000) * p["clat"] * 2.5
    if p["turbo"]:
        tt = np.arange(n) / SR
        fw = round(4200 * n / SR) / (n / SR)               # frecventa intreaga -> loop curat
        out += np.sin(2 * np.pi * fw * tt) * p["turbo"] * np.abs(out).mean() * 1.5
    out = lowpass(out, p["lp"])
    out -= out.mean()
    out = np.tanh(out / (np.percentile(np.abs(out), 99.5) + 1e-9) * 1.2)
    return (out / np.abs(out).max() * .85).astype(np.float32)

def write_ogg(x, path):
    raw = path + ".raw"; x.tofile(raw)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", raw,
                    "-c:a", "libvorbis", "-q:a", "5", path], check=True)
    os.remove(raw)

def sweep(x, seconds=4.0):
    """pitch 0.5 -> 1.2 -> 0.5 ca in joc (pentru preview)."""
    m = int(seconds * SR); ph = np.linspace(0, 1, m)
    pitch = .5 + .7 * np.sin(np.pi * ph) ** 2
    idx = np.cumsum(pitch) % len(x)
    i0 = idx.astype(int); fr = idx - i0
    return x[i0] * (1 - fr) + x[(i0 + 1) % len(x)] * fr

if __name__ == "__main__":
    out = sys.argv[1]; os.makedirs(out, exist_ok=True)
    prev = []
    for name, p in P.items():
        x = make(p); write_ogg(x, os.path.join(out, name + ".ogg"))
        prev += [sweep(x), np.zeros(int(SR * .4), np.float32)]
        print(name, len(x) / SR, "s")
    if len(sys.argv) > 2:
        write_ogg(np.concatenate(prev).astype(np.float32), sys.argv[2])
