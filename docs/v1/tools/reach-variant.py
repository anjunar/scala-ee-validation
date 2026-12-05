# Writes a variant of the built-ins' declarations for the reach measurement of 10.3 (Q-V16), for size/core's form,
# which uses @NotBlank and @Min. Made for the measurement only: restore the original afterwards.
#
#   python reach-variant.py <original Constraints.scala> <Constraints.scala to write> A|AB
#
# A:  `validatedBy` emptied in every built-in but @NotBlank and @Min: only their validators are reachable.
# AB: in addition, `@reflect` and `@Constraint` removed from every other built-in, @Each, @EachKey and @EachValue
#     included: only the two used classes are described.
import re, sys

src, dst, mode = sys.argv[1], sys.argv[2], sys.argv[3]
s = open(src, encoding='utf-8').read()
keep = {'NotBlankValidator', 'MinValidator'}


def validators(m):
    named = {b.strip() for b in m.group(1).split(',')}
    return m.group(0) if named & keep else '@Constraint(validatedBy = Array())'


s = re.sub(r'@Constraint\(validatedBy = Array\(([^)]*)\)\)', validators, s)
if mode == 'AB':
    lines = s.split('\n')
    for i, line in enumerate(lines):
        if line.startswith('@reflect '):
            following = lines[i + 1] if i + 1 < len(lines) else ''
            m = re.match(r'final class (\w+)', following) or re.match(r'@reflect final class (\w+)', line)
            if not m or m.group(1) not in ('NotBlank', 'Min'):
                lines[i] = line.replace('@reflect ', '', 1)
    s = '\n'.join(lines)
    s = s.replace('@Constraint(validatedBy = Array()) ', '').replace('@Constraint(validatedBy = Array())', '')
    s = s.replace('@Constraint() @ReportAsSingleViolation @Min(0) @Max(Long.MaxValue)', '')
open(dst, 'w', encoding='utf-8', newline='\n').write(s)
