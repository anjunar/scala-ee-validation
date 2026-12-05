# Summarises JFR execution samples of `bench.Profile cold <first> <second>` over many fresh JVMs (A-V8): the samples
# of one build, split between Scala EE Reflection and validation, and the share of linking call sites (lambdas spun on
# first use).
#
#   python cold-profile.py second|first split|reflection "<glob of `jfr print --events jdk.ExecutionSample` files>"
#
# `second` takes the samples after the longest pause of each file inside `preload` (the second, cold build), `first`
# those before it (the registry's start, the factory and the first build). `split` attributes each sample to Reflection
# or to validation by the frame of either nearest to the leaf; `reflection` lists Reflection's methods, inclusive.
import sys, re, glob, collections


def events(path):
    cur, t = None, None
    for line in open(path, encoding='utf-8', errors='replace'):
        s = line.strip()
        if s.startswith('jdk.ExecutionSample'):
            cur, t = [], None
        elif s.startswith('startTime = '):
            h, m, sec = s.split('= ')[1].split(' ')[0].split(':')
            t = int(h) * 3600 + int(m) * 60 + float(sec)
        elif s == '}' and cur is not None:
            yield t, cur
            cur = None
        elif cur is not None and ' line: ' in s:
            cur.append(re.sub(r'\(.*', '', s.split(' line:')[0]))


which, mode, pattern = sys.argv[1], sys.argv[2], sys.argv[3]
samples, runs = [], 0
for path in sorted(glob.glob(pattern)):
    ev = sorted(events(path), key=lambda e: e[0])
    if len(ev) < 2:
        continue
    runs += 1
    _, i = max((ev[k + 1][0] - ev[k][0], k) for k in range(len(ev) - 1))
    if which == 'second':
        samples += [e for _, e in ev[i + 1:] if any('preload' in f for f in e)]
    else:
        samples += [e for _, e in ev[:i + 1] if any('Profile$.main' in f for f in e)]
n = len(samples)
print(f"{n} samples in the {which} build, {runs} runs")
if mode == 'split':
    split, sites = collections.Counter(), collections.Counter()
    for e in samples:
        owner = next(('reflection' if 'scalaee.reflection' in f else 'validation'
                      for f in e if 'scalaee.reflection' in f or 'scalaee.validation' in f), 'other')
        linking = any('linkCallSite' in f for f in e)
        split[(owner, 'linking a call site' if linking else 'running')] += 1
        if linking:
            k = max(j for j, f in enumerate(e) if 'linkCallSite' in f)
            sites[next((f for f in e[k + 1:] if 'scalaee' in f), '?')] += 1
    for (owner, what), c in split.most_common():
        print(f"  {100 * c / n:5.1f}% {owner}, {what}")
    print(" the first framework frame below a linked call site:")
    for f, c in sites.most_common(30):
        print(f"  {c:4} {f}")
else:
    inclusive = collections.Counter()
    for e in samples:
        for f in set(e):
            if 'scalaee.reflection' in f:
                inclusive[f] += 1
    for f, c in inclusive.most_common(25):
        print(f"  {100 * c / n:5.1f}% {f}")
