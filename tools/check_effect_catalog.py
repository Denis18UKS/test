from pathlib import Path
import re
root=Path("effects-common/src/main")
s=(root/"java/dev/traskin/effects/Settings.java").read_text()
g=(root/"java/dev/traskin/effects/Geometry.java").read_text()
f=(root/"resources/assets/traskin_effects/shaders/core/effects.fsh").read_text()
for field in ("STYLES","EN","RU"):
    names=re.search(r'String\[\] '+field+r'=\{([^}]+)\}',s).group(1)
    names=re.findall(r'"([^"]+)"',names)
    assert len(names)==66,(field,len(names))
    if field=="STYLES": assert all(not re.search(r'[a-zA-Z]',n) for n in names)
assert len(re.findall(r'\{0x[0-9a-f]+,0x[0-9a-f]+\}',s))==66
assert set(range(66)) <= set(map(int,re.findall(r'style==(\d+)',f)))
assert 'clamp(a[0],0,65)' in Path("common/src/main/java/dev/traskin/ClientEffects.java").read_text()
new=g.split('private static void showcase(')[1]
labels=set()
for group in re.findall(r'case ([\d, ]+) ->',new):
    labels.update(map(int,group.split(',')))
assert set(range(42,66)) <= labels
print("66 localized styles, palettes, GLSL branches, 24 new geometry routes, core range OK")
