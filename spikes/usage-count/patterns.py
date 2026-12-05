"""Lists the regular expressions of anjunar's @Pattern constraints and flags those Scala.js rejects on its default
ECMAScript target (look-behind, \\p{...}, (?U); E-V11). Run from the anjunar-stack checkout (read only)."""
import re, subprocess

files = subprocess.run(["git", "ls-files", "*.scala"], capture_output=True, text=True).stdout.split()
LIT = r'"((?:[^"\\]|\\.)*)"'
use_lit = re.compile(r'@Pattern\(\s*regexp\s*=\s*' + LIT)
use_const = re.compile(r'@Pattern\(\s*regexp\s*=\s*([A-Z][A-Za-z0-9_]*\.[A-Za-z0-9_]+)')
const_def = re.compile(r'(?:final\s+)?val\s+([A-Za-z0-9_]+)\s*(?::\s*String\s*)?=\s*' + LIT)
es2018 = re.compile(r'\(\?<[=!]|\\[pP]\{|\(\?U\)')

def unescape(s):  # Scala string literal escapes that matter here
    return s.replace('\\\\', '\x00').replace('\\"', '"').replace('\x00', '\\')

uses, literals, consts_used, consts = 0, [], set(), {}
for f in files:
    src = open(f, encoding="utf-8", errors="replace").read()
    uses += len(re.findall(r'@Pattern\(', src))
    literals += [unescape(m) for m in use_lit.findall(src)]
    consts_used |= {m.split(".")[-1] for m in use_const.findall(src)}
    for name, value in const_def.findall(src):
        consts.setdefault(name, unescape(value))

resolved = {c: consts[c] for c in consts_used if c in consts}
exprs = sorted(set(literals) | set(resolved.values()))
print(f"@Pattern uses: {uses}; with a string literal: {len(literals)}; naming a constant: {len(consts_used)} distinct, "
      f"{len(resolved)} resolved")
print(f"distinct expressions checked: {len(exprs)}")
flagged = [e for e in exprs if es2018.search(e)]
print(f"needing ES2018 on Scala.js (look-behind, \\p{{...}}, (?U)): {len(flagged)}")
for e in flagged:
    print("  " + e)
print(f"with look-ahead (supported on every target): {sum(1 for e in exprs if re.search(r'\(\?[=!]', e))}")
unresolved = sorted(consts_used - set(resolved))
if unresolved:
    print("constants not resolved: " + ", ".join(unresolved))
