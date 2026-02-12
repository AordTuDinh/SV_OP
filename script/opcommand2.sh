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
runcmd=$2

case "$1" in
reset)
  goto 'reset'
  ;;
stop)
  goto 'stop'
  ;;
test)
  goto 'test'
  ;;
deploy)
  goto 'deploy'
  ;;
backup)
  goto 'backup'
  ;;
jstack)
  goto 'jstack'
  ;;
command)
  goto 'command'
  ;;
*)
  echo $"Usage: $0 {reset|stop|deploy|backup|jstack|command|test}"
  exit 1
  ;;
esac

#test:#
echo "running '$runcmd'"
  localdir=/mnt/d/grepcode/server/luffy3q/target/
  remotedir=op1:/root/test/target/
  echo "rsync $localdir -> $remotedir"
  rsync -auv $localdir $remotedir
goto 'end'

#command:#
echo "running '$runcmd'"
for x in 1 2; do
  host=op${x}
  echo "===============Server $host======================"
  ssh $host $runcmd
done
goto 'end'

#deploy:#
echo "deploy all server"
for x in 1 2; do
  host=op${x}
  echo "===============Server $host======================"
  localdir=/mnt/d/grepcode/server/luffy3q/target/
  remotedir=$host:/root/game/target/
  echo "rsync $localdir -> $remotedir"
  rsync -auv $localdir $remotedir
  ssh $host ./rungame.sh
done
goto 'end'

#backup:#
echo "backup"
ssh op1 ./game/backup.sh
goto 'end'

#stop:#
echo "stop all server"
for x in 1 2; do
  host=op${x}
  echo "===============Server $host======================"
  ssh $host pkill -f gameserver
done
goto 'end'

#reset:#
echo "reset all server"
for x in 1 2; do
  host=op${x}
  echo "===============Server $host======================"
  ssh $host ./rungame.sh
done
goto 'end'

#jstack:#
echo "profiler java process by jstack"
for x in 1 2; do
  host=op${x}
  echo "===============Server $host======================"
  ssh $host ./jstack.sh
done
goto 'end'

#end:#
echo "done"
