#!/bin/bash

cd `dirname $0`

testDir=~/test

rm -rf $testDir.'/target'
cp -r ./target $testDir/
cd $testDir
./run.sh
