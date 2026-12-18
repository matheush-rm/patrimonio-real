"""
Recorta as fontes de emoji e símbolos da versão web para só os caracteres usados pelo app.

Uso (precisa de `pip install fonttools brotli`):
    npm pack @expo-google-fonts/noto-color-emoji @fontsource/noto-sans-symbols-2 @fontsource/noto-sans-math
    (extraia cada .tgz numa pasta dentro de PASTA_FONTES)
    python3 web/tools/subset_fonts.py CAMINHO/NotoColorEmoji_400Regular.ttf PASTA_FONTES web/src/wasmJsMain/resources/fonts

Para incluir um emoji novo, acrescente-o em `need` abaixo e rode de novo.
"""
import sys, os, glob
from fontTools.ttLib import TTFont
from fontTools import subset
emoji_src, sym_dir, out = sys.argv[1], sys.argv[2], sys.argv[3]
need = set("→⇒−≈⋮⏱⏳✅✕⬆⬇🎉🎯🐷🐻👍💅💎💰💳💸📅📈🔁🔄🔒🔥🔺🔻🗓🟢✨💡⚠✓★")
os.makedirs(out, exist_ok=True)
def sub(path, chars, dest, drop=()):
    font = TTFont(path)
    for t in drop:
        if t in font: del font[t]
    o = subset.Options(); o.flavor = None; o.layout_features = ["*"]; o.drop_tables += list(drop)
    s = subset.Subsetter(o); s.populate(unicodes=[ord(c) for c in chars] + [0xFE0F, 0x200D]); s.subset(font)
    font.flavor = None; font.save(dest)
    return os.path.getsize(dest)
e = TTFont(emoji_src); ecm = set(chr(c) for c in e.getBestCmap())
emo = need & ecm
# Setas e sinais de conta ficam melhores como texto (não emoji): vêm das fontes de símbolos.
textual = set("→⇒−≈⋮✕✓★")
emo -= textual
print("emoji.ttf", sub(emoji_src, emo, out + "/emoji.ttf", drop=("SVG ",)), "".join(sorted(emo)))
rest = need - emo
syms = sorted(glob.glob(sym_dir + "/*symbols*/package/files/*.woff2")) + sorted(glob.glob(sym_dir + "/*math*/package/files/*.woff2"))
parts = []
for f in syms:
    cm = set(chr(c) for c in TTFont(f).getBestCmap())
    hit = rest & cm
    if hit:
        p = out + f"/_sym{len(parts)}.ttf"; sub(f, hit, p); parts.append(p); rest -= hit
print("faltando:", "".join(sorted(rest)))
for i, p in enumerate(parts):
    os.rename(p, out + f"/symbols-{i}.ttf"); print("symbols-%d.ttf" % i, os.path.getsize(out + f"/symbols-{i}.ttf"))
