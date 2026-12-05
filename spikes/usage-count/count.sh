#!/usr/bin/env sh
# Counts Jakarta Validation usage in anjunar-stack (read-only). Run from the anjunar-stack checkout:
#   sh /path/to/scala-ee-validation/spikes/usage-count/count.sh
# Output: docs/evidence/anjunar-usage.txt (E-V14).
echo "anjunar-stack $(git log -1 --format='%h %cs')"
for a in Size NotBlank NotNull Pattern Min Max Email AssertTrue AssertFalse Digits DecimalMin DecimalMax NotEmpty Valid \
         Past Future Positive PastOrPresent FutureOrPresent Negative NegativeOrZero PositiveOrZero Null \
         Length Range URL UUID UniqueElements CodePointLength LuhnCheck ISBN EAN CreditCardNumber ScriptAssert \
         GroupSequence ConvertGroup; do
  printf "@%s %s\n" "$a" "$(git grep -hoE "@$a\b" -- '*.scala' | wc -l)"
done
echo "groups = Array(classOf[...]) $(git grep -hoE 'groups *= *Array\(classOf' -- '*.scala' | wc -l)"
git grep -hoE 'groups *= *Array\(classOf\[[A-Za-z.]+' -- '*.scala' | sort | uniq -c | sort -rn
echo "payload = in constraint use: $(git grep -hoE '@[A-Z][A-Za-z]*\([^)]*payload *=' -- '*.scala' | wc -l)"
echo "files with method validation (ValidateOnExecution|ExecutableValidator|forExecutables): $(git grep -lE 'ValidateOnExecution|ExecutableValidator|forExecutables' -- '*.scala' '*.java' | wc -l)"
echo "Java @interface constraint definitions: $(git grep -lE '@Constraint\(' -- '*.java' | wc -l)"
echo "Scala ConstraintValidator implementations: $(git grep -lE 'extends ConstraintValidator' -- '*.scala' | wc -l)"
echo "addPropertyNode calls: $(git grep -hoE 'addPropertyNode' -- '*.scala' | wc -l)"
echo "constrained members by kind (first constraint before the member):"
"${PYTHON:-python}" -I "$(dirname "$0")/members.py"
echo "where the class-level validators report (ConstraintChecks.field = addPropertyNode(name); index = inIterable/atIndex):"
for f in $(git grep -lE 'extends ConstraintValidator' -- '*.scala'); do
  printf "  %s field=%s addPropertyNode=%s indexed=%s\n" "$(basename "$f" .scala)" "$(grep -cE '(^|[^a-zA-Z])field\(context' "$f")" \
    "$(grep -c 'addPropertyNode' "$f")" "$(grep -cE 'atIndex' "$f")"
done | sort
echo "validators reporting without a property node: $(for f in $(git grep -lE 'extends ConstraintValidator' -- '*.scala'); do grep -qE 'field\(context|addPropertyNode' "$f" || echo x; done | wc -l)"
echo "@Pattern expressions (literals and the constants they name):"
"${PYTHON:-python}" -I "$(dirname "$0")/patterns.py" | sed 's/^/  /'
echo "  with flags =: $(git grep -hoE '@Pattern\([^)]*flags' -- '*.scala' | wc -l)"
echo "Java constraint annotation targets:"
for f in $(git grep -lE '@Constraint\(' -- '*.java'); do
  printf "  %s %s\n" "$(basename "$f" .java)" "$(grep -oE '@Target\([^)]*\)' "$f" | tr -d ' ' | head -1)"
done | sort
echo "files importing org.hibernate.validator.constraints: $(git grep -lE 'org\.hibernate\.validator\.constraints' -- '*.scala' '*.java' | wc -l)"
