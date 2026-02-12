#!/bin/bash
cd `dirname $0`

cd ..
for x in 141; do # 60 140 141 39
    echo
    echo "========================================"
    echo Server [${x}]
    echo "========================================"
    for y in {1..2}; do
        host=gosu${x}
        local_root=/home/truong/Projects/K2/one-grpc/
        remote_root=${host}:/home/one-grpc_scheduled${y}/
        unison_config_file="320 - ${host} - one-grpc_scheduled${y}"
        echo
        echo "******"
        echo "Unison [${local_root}] -> [${remote_root}]..."
        unison -batch -force /home/truong/Projects/K2/one-grpc/ "${unison_config_file}"
        echo
        local_file=application-scheduling.properties
        remote_file=${remote_root}/src/main/resources/application.properties
        echo "Copying '${local_file}' to '${remote_file}'..."
        local_file=src/main/resources/${local_file}
        scp ${local_file} ${remote_file}
        echo
        container=one-grpc_scheduled-1501${y}
        echo "Restarting container '$container'..."
        ssh ${host} docker restart ${container}
        sleep 1
    done
done
