#!/bin/bash
cd $(dirname $0)

localdir=/mnt/d/grepcode/server/luffy3q/target/classes
remotedir=/root/game/target/classes

filenames=(HeroBattleEntity* PVPMode* AMode*)

cd $localdir

for x in 1 2 3 4 5 6 7 8 9 10; do #
  host=test${x}
  echo "===============Server $host======================"
  for filename in "${filenames[@]}"; do
    copyfiles=$(find . -name $filename -print)
    for file in $copyfiles; do
      target="$remotedir/${file:2}"
      echo "copying file: $file -> $target"
      scp $file $host:$target
    done
  done
done

echo "done"
