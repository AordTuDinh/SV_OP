#!/bin/bash
cd $(dirname $0)

localdir=/mnt/d/grepcode/server/luffy3q/
remotedir=/root/game/

filenames=(HeroBattleEntity*)

cd $localdir

for x in 1 2 3 4 5 6 7 8 9; do #
  host=test${x}
  file=pom.xml
  echo "===============Server $host======================"
  for filename in "${filenames[@]}"; do
      echo "copying file: $file -> $remotedir"
      scp $file $host:$remotedir
  done
done

echo "done"
