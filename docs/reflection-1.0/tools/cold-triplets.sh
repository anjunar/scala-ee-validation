#!/bin/bash
# Cold metadata builds (A-V8) on Reflection 0.1.0-SNAPSHOT and 1.0.0-SNAPSHOT, each in a fresh JVM, in rounds of three:
#   r013    the bench class path written by `sbt writeClasspath bench/Compile/packageBin` in a copy of this code with
#           Reflection 0.1.0-SNAPSHOT (revision 13), given as the file $1;
#   r10     target/bench-cp.txt of this repository, on Reflection 1.0.0-SNAPSHOT;
#   r10aot  the same with JDK 25's AOT cache (JEP 514), trained once before the rounds with -XX:AOTCacheOutput.
# $2 rounds; the order within a round alternates, so that no side always runs first. Each run is prefixed with its side,
# and followed by the JVM's wall time from launch to exit. Run from the repository root; summarise with cold-triplets.py.
set -e
CP0=$(cat "$1")
CP1=$(cat target/bench-cp.txt)
AOT=target/bench-r10.aot
P=com.anjunar.scalaee.validation
ARGS="ours $P.bench.BBooking $P.tests.Booking $P.tests.ScheduleEvent $P.tests.GroupTerms $P.tests.RequirementDraft"
run() {
  local side=$1; shift
  local t0=$(date +%s%N)
  java -Xms1g -Xmx1g "$@" $P.bench.Cold $ARGS | sed "s/^/$side /"
  local t1=$(date +%s%N)
  echo "$side wall $(( (t1 - t0) / 1000000 )) ms"
}
rm -f $AOT
java -Xms1g -Xmx1g -XX:AOTCacheOutput=$AOT -cp "$CP1" $P.bench.Cold $ARGS > /dev/null
for i in $(seq 1 "$2"); do
  if [ $((i % 2)) = 1 ]; then order="r013 r10 r10aot"; else order="r10aot r10 r013"; fi
  for side in $order; do
    case $side in
      r013)   run r013 -cp "$CP0" ;;
      r10)    run r10 -cp "$CP1" ;;
      r10aot) run r10aot -XX:AOTCache=$AOT -cp "$CP1" ;;
    esac
  done
done
