FROM gcr.io/distroless/java25-debian13:nonroot@sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca AS builder
COPY target/*-SNAPSHOT.jar /tmp/application.jar
# No shell, and nonroot can only write to /tmp
RUN [ "/usr/bin/java", "-Djarmode=tools", "-jar", "/tmp/application.jar", "extract", "--layers", "--destination", "/tmp/extracted" ]

FROM gcr.io/distroless/java25-debian13:nonroot@sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca
WORKDIR /deployments
COPY --from=builder /tmp/extracted/dependencies/ ./
COPY --from=builder /tmp/extracted/spring-boot-loader/ ./
COPY --from=builder /tmp/extracted/snapshot-dependencies/ ./
COPY --from=builder /tmp/extracted/application/ ./
# Netty and grpc still use JNI and sun.misc.Unsafe, which Java 25 warns about
ENTRYPOINT [ "/usr/bin/java", "--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow", "-jar", "application.jar" ]
