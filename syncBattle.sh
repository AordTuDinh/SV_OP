#!/bin/bash

cd `dirname $0`

srcPath=/home/mashi/workspace/server/idle3q/src/main/java/monster/service/battle
desPath=/home/mashi/workspace/server/luffy3q/src/main/java/monster/service/battle

echo $srcPath
echo $desPath

rm -rf $desPath
cp -r $srcPath $desPath