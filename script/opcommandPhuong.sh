#!/bin/bash
cd $(dirname $0)

function goto() {
  local label=$1
  cmd=$(sed -En "/^[[:space:]]*#[[:space:]]*$label:[[:space:]]*#/{:a;n;p;ba};" "$0")
  eval "$cmd"
  exit
}

cmd=$1
echo "processing command '$cmd'"

case "$1" in
reset)
  goto 'reset'
  ;;
stop)
  goto 'stop'
  ;;
deploy)
  goto 'deploy'
  ;;
backup)
  goto 'backup'
  ;;
*)
  echo $"Usage: $0 {reset|stop|deploy|backup}"
  exit 1
  ;;
esac

#deploy:#
echo "deploy all server"
for x in 1 2 3 4 5 6 7 8; do
  host=test${x}
  echo "===============Server $host======================"
  localdir=/mnt/d/GrepGame/DevOP/target/
  remotedir=$host:/root/game/target/
  echo "rsync $localdir -> $remotedir"
  rsync -auv $localdir $remotedir
  ssh $host ./rungame.sh
done
goto 'end'

#backup:#
echo "backup"
ssh test1 ./game/backup.sh
goto 'end'

#stop:#
echo "stop all server"
for x in 1 2 3 4 5 6 7 8; do
  host=test${x}
  echo "===============Server $host======================"
  ssh $host pkill -f gameserver
done
goto 'end'

#reset:#
echo "reset all server"
for x in 1 2 3 4 5 6 7 8; do
  host=test${x}
  echo "===============Server $host======================"
  ssh $host ./rungame.sh
done
goto 'end'

#end:#
echo "done"
