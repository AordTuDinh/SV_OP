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
gamevi)
  goto 'gamevi'
  ;;
gameen)
  goto 'gameen'
  ;;
*)
  echo $"Usage: $0 {reset|stop|deploy|backup|jstack|command|test}"
  exit 1
  ;;
esac

#gamevi:#
echo "running '$runcmd'"
  for x in 1 2 3 4 5 6 7 8 9 10; do
    host=test${x}
    echo "===============Server $host======================"
    ssh $host $runcmd
  done
goto 'end'

#gameen:#
echo "running '$runcmd'"
  for x in 1 2; do
    host=op${x}
    echo "===============Server $host======================"
    ssh $host $runcmd
  done
goto 'end'

#end:#
echo "done"
