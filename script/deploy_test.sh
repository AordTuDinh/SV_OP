#!/bin/bash
cd `dirname $0`

host=test1
localdir=/mnt/d/grepcode/server/luffy3q/target/
remotedir=$host:/root/test/target/

echo "rsync $localdir -> $remotedir"
rsync -auv $localdir $remotedir