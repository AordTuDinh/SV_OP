#!/bin/bash
cd `dirname $0`

localdir=/mnt/d/GrepGame/Luffy3Q/target/classes
#remotedir=/root/game/target/classes
remotedir=/home/luffy/6663/target/classes

filenames=(Logs.class BossServerHandle*)

cd $localdir;

for x in 1 2 3 4 5 6 7 8; do #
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