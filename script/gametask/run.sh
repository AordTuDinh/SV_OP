#!/bin/bash
cd `dirname $0`

export MAVEN_OPTS=""
export MAVEN_OPTS="$MAVEN_OPTS -Dmaven.main.skip=true" # Skip compile
export MAVEN_OPTS="$MAVEN_OPTS -DskipTests=true"
export MAVEN_OPTS="$MAVEN_OPTS -Duser.timezone=Asia/Ho_Chi_Minh"
export MAVEN_OPTS="$MAVEN_OPTS -Djava.security.egd=file:/dev/./urandom"
export MAVEN_OPTS="$MAVEN_OPTS -Duser.language="

hotswap=false # Spring Boot 1 + HotswapAgent: not working
if [ "$hotswap" = true ] ; then
    HOTSWAP_JAR="/opt/hotswap-agent.jar"
    export MAVEN_OPTS="$MAVEN_OPTS -XXaltjvm=dcevm"
    export MAVEN_OPTS="$MAVEN_OPTS -javaagent:$HOTSWAP_JAR=autoHotswap=true -noverify"
fi

params=""
if [ "$#" -gt 0 ]; then
    params="-Dserver.port=$1" # $1 is custom port
fi

exec ./mvnw exec:java -Dexec.mainClass="monster.task.MainTask"