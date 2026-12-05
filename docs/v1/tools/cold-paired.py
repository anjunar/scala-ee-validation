# Summarises the output of cold-paired.sh: per measure, the median of each side and every run.
import re, sys, statistics, collections

d = collections.defaultdict(list)
for line in open(sys.argv[1], encoding='utf-8'):
    side, rest = line.split(' ', 1)
    m = re.match(r'cold ours start registry ([\d.]+) factory ([\d.]+) ms', rest)
    if m:
        d[(side, 'registry')].append(float(m.group(1)))
        d[(side, 'factory')].append(float(m.group(2)))
        continue
    m = re.match(r'cold ours (first|next) (\w+) ([\d.]+) ms', rest)
    if m:
        d[(side, m.group(1) + ' ' + m.group(2))].append(float(m.group(3)))
keys = ['registry', 'factory'] + sorted({k for _, k in d} - {'registry', 'factory'}, key=lambda k: (not k.startswith('first'), k))
print(f"{'':24} {'before median':>14} {'after median':>13}   before / after (every run)")
for k in keys:
    b, a = d[('before', k)], d[('after', k)]
    print(f"{k:24} {statistics.median(b):>14.2f} {statistics.median(a):>13.2f}   "
          f"{' '.join(f'{x:.1f}' for x in b)} / {' '.join(f'{x:.1f}' for x in a)}")
start = lambda side: [r + f + x for r, f, x in zip(d[(side, 'registry')], d[(side, 'factory')], d[(side, 'first BBooking')])]
print(f"{'start to first class':24} {statistics.median(start('before')):>14.2f} {statistics.median(start('after')):>13.2f}")
