#!/bin/bash
cd `dirname $0`

host=test3
localdir=/mnt/d/GrepGame/DevOP/target/
remotedir=$host:/home/luffy/6663/target

echo "rsync $localdir -> $remotedir"
rsync -auv $localdir $remotedir


ssh $host ./test/run.sh

echo "done"
