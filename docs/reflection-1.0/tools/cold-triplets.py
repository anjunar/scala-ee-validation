# Summarises the output of cold-triplets.sh: per measure, the median of each side, and every run.
import re, sys, statistics, collections

sides = ['r013', 'r10', 'r10aot']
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
        continue
    m = re.match(r'wall (\d+) ms', rest)
    if m:
        d[(side, 'JVM wall time')].append(float(m.group(1)))
for s in sides:
    d[(s, 'start to first class')] = [r + f + x for r, f, x in
                                      zip(d[(s, 'registry')], d[(s, 'factory')], d[(s, 'first BBooking')])]
measures = ['registry', 'factory', 'first BBooking'] + sorted(k for s, k in d if s == 'r10' and k.startswith('next ')) \
    + ['start to first class', 'JVM wall time']
print(f"{'median, ms':24} " + ' '.join(f'{s:>9}' for s in sides) + f"   runs per side: {len(d[('r10', 'registry')])}")
for k in measures:
    print(f"{k:24} " + ' '.join(f'{statistics.median(d[(s, k)]):>9.2f}' for s in sides))
print()
for k in measures:
    for s in sides:
        print(f"{k:24} {s:7} " + ' '.join(f'{x:.1f}' for x in d[(s, k)]))
