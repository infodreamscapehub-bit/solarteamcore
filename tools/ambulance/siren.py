import numpy as np, wave
sr=44100
lo,hi=680.0,1450.0
segs=[]
# wail: urcare 1.6s, coborare 2.4s, de doua ori
for _ in range(2):
    t=np.linspace(0,1,int(sr*1.6),endpoint=False); segs.append(lo+(hi-lo)*(1-(1-t)**2))
    t=np.linspace(0,1,int(sr*2.4),endpoint=False); segs.append(hi-(hi-lo)*t**1.4)
# yelp: 12 baleieri rapide
for _ in range(12):
    t=np.linspace(0,1,int(sr*0.32),endpoint=False); segs.append(lo+(hi-lo)*np.sin(np.pi*t)**0.8)
f=np.concatenate(segs)
cyc=f.sum()/sr
tail=(np.ceil(cyc)-cyc)*sr/lo
f=np.concatenate([f,np.full(int(round(tail)),lo)])
ph=2*np.pi*np.cumsum(f)/sr
x=sum(np.sin(k*ph)/k for k in (1,3,5,7))*0.9
x=np.tanh(1.6*x)
# filtru trece-jos simplu
a=0.35; y=np.zeros_like(x); acc=0
for i in range(len(x)):
    acc+=a*(x[i]-acc); y[i]=acc
y=y/np.abs(y).max()*0.85
with wave.open('siren.wav','wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((y*32767).astype(np.int16).tobytes())
print(len(y)/sr)
