#!/bin/bash
cd `dirname $0`

oneonly=false
for x in 39 140 141; do
    echo
    echo "========================================"
    echo Server [${x}]
    echo "========================================"
    host=gosu${x}
    local_root=/home/truong/Projects/K2/one-grpc/

    # 1
    remote_root=${host}:/home/one-grpc/
    unison_config_file="320 - ${host} - one-grpc"
    echo
    echo "******"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-grpc/ "${unison_config_file}"
    echo
    ssh ${host} /home/one-grpc/nginx/deploy_grpc.sh
    #ssh ${host} /home/one-grpc/nginx/deploy_gproxy.sh
    sleep 1
    [[ "$oneonly" == true ]] && break

    # Skip
    [[ "$x" == "141" ]] && continue

    # 2
    remote_root=${host}:/home/one-grpc_2/
    unison_config_file="320 - ${host} - one-grpc_2"
    echo
    echo "******"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-grpc/ "${unison_config_file}"
    echo
    container=one-grpc-64010
    echo "Restarting container '$container'..."
    ssh ${host} docker restart ${container}
    #ssh ${host} /home/one-grpc_2/nginx/2/deploy-init_gproxy.sh
    sleep 1

    # Skip
    [[ "$x" == "141" || "$x" == "39" ]] && continue

    # 3
    remote_root=${host}:/home/one-grpc_3/
    unison_config_file="320 - ${host} - one-grpc_3"
    echo
    echo "******"
    echo "Unison [${local_root}] -> [${remote_root}]..."
    unison -batch -force /home/truong/Projects/K2/one-grpc/ "${unison_config_file}"
    echo
    container=one-grpc-63010
    echo "Restarting container '$container'..."
    ssh ${host} docker restart ${container}
    #ssh ${host} /home/one-grpc_3/nginx/3/deploy-init_gproxy.sh
    sleep 1
done
