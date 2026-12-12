#!/usr/bin/env python3
"""Pune moduri Forge in META-INF/jarjar/ dintr-un jar FlowCityCore (Jar-in-Jar Forge 1.20.1).

Rulare: python3 tools/jarjar.py FlowCityCore-1.20.1-1.0.0.jar folder-cu-moduri/ [iesire.jar]

- fiecare .jar din folder intra in META-INF/jarjar/ si in META-INF/jarjar/metadata.json;
- identificatorul e modId-ul din mods.toml, versiunea minima e versiunea jar-ului,
  deci daca un jucator are acelasi mod separat in mods/, Forge il incarca o singura data (pe cel mai nou);
- moduri cu acelasi modId: ramane doar unul (primul in ordine alfabetica).
"""
import json, os, re, sys, zipfile


def mod_info(path):
    with zipfile.ZipFile(path) as z:
        t = z.read('META-INF/mods.toml').decode('utf8', 'ignore')
        mf = z.read('META-INF/MANIFEST.MF').decode('utf8', 'ignore') if 'META-INF/MANIFEST.MF' in z.namelist() else ''
    t = '\n'.join(l for l in t.splitlines() if not l.strip().startswith('#'))
    mid = re.search(r'modId\s*=\s*"([^"]+)"', t).group(1)
    ver = re.search(r'^\s*version\s*=\s*"([^"]+)"', t, re.M).group(1)
    if '${file.jarVersion}' in ver:
        m = re.search(r'Implementation-Version:\s*(\S+)', mf)
        ver = m.group(1) if m else '0'
    return mid, ver


def main():
    src, folder = sys.argv[1], sys.argv[2]
    out = sys.argv[3] if len(sys.argv) > 3 else src.replace('.jar', '-jij.jar')
    jars, seen = [], set()
    for f in sorted(os.listdir(folder)):
        if not f.endswith('.jar'):
            continue
        p = os.path.join(folder, f)
        mid, ver = mod_info(p)
        if mid in seen or mid == 'flowcitycore':
            print('sar peste', f, '(' + mid + ')')
            continue
        seen.add(mid)
        jars.append((p, f.replace('+', '_'), mid, ver))
    meta = {'jars': [{'identifier': {'group': 'flowcity.bundled', 'artifact': mid},
                      'version': {'range': '[%s,)' % ver, 'artifactVersion': ver},
                      'path': 'META-INF/jarjar/' + name, 'isObfuscated': False} for p, name, mid, ver in jars]}
    with zipfile.ZipFile(src) as zi, zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as zo:
        for it in zi.infolist():
            if it.filename.startswith('META-INF/jarjar/'):
                continue
            zo.writestr(it, zi.read(it.filename))
        for p, name, mid, ver in jars:
            zo.write(p, 'META-INF/jarjar/' + name, compress_type=zipfile.ZIP_STORED)
            print('inclus', name, mid, ver)
        zo.writestr('META-INF/jarjar/metadata.json', json.dumps(meta, indent=2))
    print('scris', out, round(os.path.getsize(out) / 1e6, 1), 'MB')


if __name__ == '__main__':
    main()
