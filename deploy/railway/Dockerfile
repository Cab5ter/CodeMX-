# syntax=docker/dockerfile:1
FROM eclipse-temurin:25-jre-noble AS wasi

RUN apt-get update \
    && apt-get install -y --no-install-recommends unzip xz-utils \
    && rm -rf /var/lib/apt/lists/*

ADD --checksum=sha256:a18020674fac4107f329bc9ed720ea9c88e4b30a61e8a527787bcce051123d32 \
    https://github.com/bytecodealliance/wasmtime/releases/download/v51.0.0/wasmtime-v51.0.0-x86_64-linux.tar.xz /tmp/wasmtime.tar.xz
ADD --checksum=sha256:8de7834105edef8db8a13299e2587cf8945021dd8764f2691d83bbc25129dfa2 \
    https://github.com/brettcannon/cpython-wasi-build/releases/download/v3.14.9/python-3.14.9-wasi_sdk-24.zip /tmp/python.zip

RUN mkdir -p /opt/codemx-wasi/stdlib \
    && tar -xJf /tmp/wasmtime.tar.xz -C /opt/codemx-wasi --strip-components=1 \
       wasmtime-v51.0.0-x86_64-linux/wasmtime \
    && unzip -q /tmp/python.zip -d /opt/codemx-wasi/stdlib \
    && /opt/codemx-wasi/wasmtime compile --target x86_64-unknown-linux-gnu \
       -o /opt/codemx-wasi/python.cwasm /opt/codemx-wasi/stdlib/python.wasm \
    && rm /opt/codemx-wasi/stdlib/python.wasm \
    && chmod -R a-w /opt/codemx-wasi

FROM eclipse-temurin:25-jre-noble

WORKDIR /app
COPY --from=wasi /opt/codemx-wasi /opt/codemx-wasi
COPY codemx.jar ./codemx.jar
COPY web/ ./web/

ENV SPRING_PROFILES_ACTIVE=cloud
ENV JAVA_TOOL_OPTIONS="-Xmx256m -XX:ActiveProcessorCount=2"
EXPOSE 8080
USER 10001:10001

RUN salida=$(/opt/codemx-wasi/wasmtime run --allow-precompiled -C cache=n -W max-memory-size=67108864 \
    -S inherit-env=n,inherit-network=n,tcp=n,udp=n \
    --dir /opt/codemx-wasi/stdlib::/python --env PYTHONHOME=/python \
    /opt/codemx-wasi/python.cwasm -B -s -P -c 'print("Hola, Mundo!")') \
    && test "$salida" = "Hola, Mundo!"

ENTRYPOINT ["java", "-jar", "/app/codemx.jar"]
