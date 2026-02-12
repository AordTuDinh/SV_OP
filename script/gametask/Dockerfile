#FROM openjdk:8-jdk-alpine # Error: protoc is not compatible with alpine (musl libc)
#RUN apk add tzdata

#FROM openjdk:8
#COPY install_hotswap.sh /tmp/
#RUN ["/tmp/install_hotswap.sh"]

FROM openjdk:11

WORKDIR /root/app
#COPY . .
ENTRYPOINT ["./run.sh"]
#EXPOSE 9030