#!/bin/bash
# Paired cold metadata builds (A-V8): `bench.Cold` with the core jar given as $1 ("before") against the class path of
# target/bench-cp.txt ("after"), alternating, $2 pairs, each in a fresh JVM. Run from the repository root after
# `sbt writeClasspath bench/Compile/packageBin`; summarise the output with cold-paired.py.
set -e
CP=$(cat target/bench-cp.txt)
CORE=$(tr ';' '\n' < target/bench-cp.txt | grep -E 'scala-ee-validation[\\/]scala-ee-validation_3-[^\\/]*\.jar$')
BEFORE=$(cygpath -w "$1")
CPB="${CP/"$CORE"/$BEFORE}"
P=com.anjunar.scalaee.validation
for i in $(seq 1 "$2"); do
  for side in before after; do
    if [ $side = before ]; then cp="$CPB"; else cp="$CP"; fi
    java -Xms1g -Xmx1g -cp "$cp" $P.bench.Cold ours $P.bench.BBooking $P.tests.Booking $P.tests.ScheduleEvent \
      $P.tests.GroupTerms $P.tests.RequirementDraft | sed "s/^/$side /"
  done
done
