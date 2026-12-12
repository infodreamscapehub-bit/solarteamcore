"""Verifica modelele JSON (limite -16..32, unghiuri permise, display ca liste, nume de texturi valide).
Rulare: python3 tools/validate_models.py mod/src/main/resources  (iese cu cod 1 daca gaseste probleme)
"""
import json,glob,re,os,sys
ROOT=sys.argv[1]
RL=re.compile(r'^([a-z0-9_.-]+:)?[a-z0-9/._-]+$')
problems={}
def add(f,m): problems.setdefault(f,[]).append(m)
for f in glob.glob(ROOT+'/assets/*/models/**/*.json',recursive=True):
    try: j=json.load(open(f))
    except Exception as e: add(f,'json '+str(e)[:60]); continue
    if not isinstance(j,dict): continue
    if j.get('loader') : continue
    for k,v in (j.get('textures') or {}).items():
        if isinstance(v,str) and not v.startswith('#') and not RL.match(v): add(f,'tex '+v)
    p=j.get('parent')
    if isinstance(p,str) and not RL.match(p): add(f,'parent '+p)
    for ctx,d in (j.get('display') or {}).items():
        for key in ('scale','rotation','translation'):
            if key in d and not isinstance(d[key],list): add(f,'display '+key)
    for e in j.get('elements') or []:
        for c in e.get('from',[])+e.get('to',[]):
            if c<-16 or c>32: add(f,'bounds'); break
        r=e.get('rotation')
        if r and r.get('angle',0) not in (0,22.5,-22.5,45,-45,0.0): add(f,'angle %s'%r.get('angle'))
for f,m in sorted(problems.items()):
    print(f.replace(ROOT+'/assets/',''), sorted(set(m))[:4])
print(len(problems),'fisiere cu probleme')
sys.exit(1 if problems else 0)
