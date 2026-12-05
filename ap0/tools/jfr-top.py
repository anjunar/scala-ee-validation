# Summarises `jfr print --events jdk.ExecutionSample` output: the share of samples in validation that each method is
# on the stack of (inclusive) and on top of (self). Used for the profile of the optimisation round (X5).
import sys, re, collections
def events(path):
    cur=None
    for line in open(path, encoding='utf-8', errors='replace'):
        s=line.strip()
        if s.startswith('jdk.ExecutionSample'): cur=[]
        elif s.startswith('stackTrace = ['): pass
        elif s==']' or s=='}':
            if s=='}' and cur is not None: yield cur; cur=None
        elif cur is not None and ' line: ' in s: cur.append(re.sub(r'\(.*','',s.split(' line:')[0]))
for path in sys.argv[1:]:
    ev=[e for e in events(path) if any('ap0.bench.Profile' in f for f in e) or any('scalaee.validation' in f for f in e)]
    n=len(ev); inc=collections.Counter(); self_=collections.Counter()
    for e in ev:
        for m in set(e): inc[m]+=1
        self_[e[0]]+=1
    print(f"== {path}: {n} samples in validation")
    print(" inclusive:")
    for m,c in inc.most_common(40):
        if 'scalaee' in m or 'java.util' in m or 'scala.' in m: print(f"  {100*c/n:5.1f}% {m}")
    print(" self:")
    for m,c in self_.most_common(12): print(f"  {100*c/n:5.1f}% {m}")
