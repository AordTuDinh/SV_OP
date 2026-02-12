#!/bin/bash
cd `dirname $0`

for x in 1 2 3 4 5 6 7 8; do
    host=test${x}
    echo "===============Server $host======================"
    ssh $host ./rungame.sh
done

echo "done"