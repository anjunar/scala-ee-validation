# Sums the bytes of a Scala.js fastLinkJS main.js by the origin of its classes (by encoded class name; approximate),
# for two bundles side by side: python js-breakdown.py <base main.js> <core main.js>. Used for the size growth (16.2).
import re, sys, collections
pat = re.compile(r'\$(?:c|h|p|s|f|m|ct|d|is|as|isArrayOf|asArrayOf|n|b|t|i|cd)_([A-Za-z0-9_$]+)')
def group(enc):
    if "$$Reflection" in enc: return "generated metadata ($$Reflection)"
    if enc.startswith('Lcom_anjunar_scalaee_validation'): return 'validation core (AP0)'
    if enc.startswith('Lcom_anjunar_scalaee_reflection'): return 'reflection api+runtime'
    if enc.startswith('Lap0_') or enc.startswith('Lcom_anjunar_validation_ap0') : return 'program and module index'
    if enc.startswith('ju_regex') or enc.startswith('Lju_regex'): return 'java.util.regex'
    if enc.startswith('ju_') or enc.startswith('Lju_'): return 'java.util (other)'
    if enc.startswith('jl_') or enc.startswith('Ljl_'): return 'java.lang'
    if enc.startswith('Ljava_text') or enc.startswith('Ljava_math') or enc.startswith('jm_'): return 'java.math, java.text'
    if enc[:3] in ('sc_','sci','scm','scg') or enc.startswith('Lscala_collection'): return 'scala.collection'
    if enc.startswith('s_') or enc.startswith('Lscala'): return 'scala (other)'
    return 'other/runtime'
def breakdown(path):
    acc = collections.Counter(); cur = 'other/runtime'
    for line in open(path, encoding='utf-8'):
        m = pat.search(line)
        if m and (line.startswith('function') or line.startswith('class') or line.startswith('var') or line.startswith('const') or line.startswith('let') or line.startswith('/**') or line.startswith('$')):
            cur = group(m.group(1))
        acc[cur] += len(line.encode('utf-8'))
    return acc
b, c = breakdown(sys.argv[1]), breakdown(sys.argv[2])
keys = sorted(set(b)|set(c), key=lambda k: -(c[k]-b[k]))
print(f"{'group':32} {'base':>10} {'core':>10} {'growth':>10}")
for k in keys: print(f"{k:32} {b[k]:>10} {c[k]:>10} {c[k]-b[k]:>10}")
print(f"{'total':32} {sum(b.values()):>10} {sum(c.values()):>10} {sum(c.values())-sum(b.values()):>10}")
