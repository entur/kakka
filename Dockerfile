FROM gcr.io/distroless/java25-debian13:nonroot@sha256:4618e7a1a1f5177222985347e1ffd503076f6be5837b89c8fd02800bd8551bde AS builder
COPY target/*-SNAPSHOT.jar /tmp/application.jar
# No shell, and nonroot can only write to /tmp
RUN [ "/usr/bin/java", "-Djarmode=tools", "-jar", "/tmp/application.jar", "extract", "--layers", "--destination", "/tmp/extracted" ]

FROM gcr.io/distroless/java25-debian13:nonroot@sha256:4618e7a1a1f5177222985347e1ffd503076f6be5837b89c8fd02800bd8551bde
WORKDIR /deployments
COPY --from=builder /tmp/extracted/dependencies/ ./
COPY --from=builder /tmp/extracted/spring-boot-loader/ ./
COPY --from=builder /tmp/extracted/snapshot-dependencies/ ./
COPY --from=builder /tmp/extracted/application/ ./
# Netty and grpc still use JNI and sun.misc.Unsafe, which Java 25 warns about
ENTRYPOINT [ "/usr/bin/java", "--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow", "-jar", "application.jar" ]
