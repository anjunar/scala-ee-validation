import re, subprocess, sys, collections
files = subprocess.run(["git", "ls-files", "*.scala"], capture_output=True, text=True).stdout.split()
C = re.compile(r"@(Size|NotBlank|NotNull|Pattern|Min|Max|Email|AssertTrue|AssertFalse|Digits|DecimalMin|NotEmpty|Valid)\b")
M = re.compile(r"(?:^|[\s(,])(def|var|val)\s+[A-Za-z_][A-Za-z0-9_]*")
count = collections.Counter(); params = 0
for f in files:
    pending = False
    for line in open(f, encoding="utf-8", errors="replace"):
        s = line.strip()
        if C.search(s): pending = True
        if pending:
            m = M.search(C.sub("", s)) if C.search(s) else M.search(s)
            if m:
                count[m.group(1)] += 1; pending = False
            elif s and not s.startswith("@") and not s.startswith("//"):
                count["other"] += 1; pending = False
print(dict(count))
