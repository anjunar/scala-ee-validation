# Compares the check's RegexGate with Scala.js (V111, docs/v2/report.md §5): for each pattern of
# scala-ee-validation-bench/regex/shared/Corpus.scala that java.util.regex compiles, the gate's verdict against what
# Scala.js's java.util.regex did on Node.js, linked for each ECMAScript version given.
#
#   python regex-oracle.py <output of regexGate/run> <year>=<output of regexOracleJS/run linked for that year> ... [corpus=<Corpus.scala>]
#
# The year of ES5.1 is 2011, as in the gate. Prints one row per pattern and the disagreements; exits 1 if there are any.
import re, sys


def read(path, prefix):
    rows = {}
    for line in open(path, encoding='utf-8', errors='replace'):
        line = line.strip()
        m = re.match(r'(?:\[info\] )?' + prefix + r' (\d+) (.*)', line)
        if m:
            rows[int(m.group(1))] = m.group(2)
    return rows


gate = read(sys.argv[1], 'gate')
js = {}
corpus_path = 'scala-ee-validation-bench/regex/shared/Corpus.scala'
for arg in sys.argv[2:]:
    key, path = arg.split('=', 1)
    if key == 'corpus':
        corpus_path = path
    else:
        js[int(key)] = read(path, 'js')
years = sorted(js)
corpus = re.findall(r'\("""(.*?)""", (0x[0-9a-f]+|\d+)\)', open(corpus_path, encoding='utf-8').read())

disagreements = []
skipped = 0
print(f"{'#':>3} {'pattern':32} {'flags':>6}  {'gate':30} " + ' '.join(f"{'ES' + str(y):7}" for y in years))
for i, (regexp, flags) in enumerate(corpus):
    g = gate.get(i, '?')
    jvm, verdict = g.split(' ', 1) if ' ' in g else (g, '')
    if jvm != 'jvm=ok':
        skipped += 1
        print(f"{i:>3} {regexp:32} {flags:>6}  {'(not valid Java: skipped)':30}")
        continue
    need = None if verdict.startswith('never') else int(re.match(r'es(\d+)', verdict).group(1))
    cells = []
    for es in years:
        a = js[es].get(i, '?')
        ok = a.startswith('ok')
        predicted = need is not None and need <= es
        if predicted != ok:
            disagreements.append(f"#{i} {regexp!r} flags {flags} at ES{es}: gate '{verdict}', Scala.js '{a}'")
        cells.append(f"{'ok' if ok else 'fails':7}")
    shown = verdict if len(verdict) <= 30 else verdict[:27] + '...'
    print(f"{i:>3} {regexp:32} {flags:>6}  {shown:30} " + ' '.join(cells))

print()
print(f"{len(corpus)} patterns, {skipped} not valid Java; {len(disagreements)} disagreements")
for d in disagreements:
    print('  ' + d)
sys.exit(1 if disagreements else 0)
