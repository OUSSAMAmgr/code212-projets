# Image du service Code 212, construite après `mvn clean verify` à partir du JAR validé.
FROM eclipse-temurin:17-jre
ARG GIT_SHA=inconnu
ARG BUILD_NUMBER=local
LABEL org.opencontainers.image.title="code212-projets" \
      org.opencontainers.image.revision="${GIT_SHA}" \
      ma.uca.code212.build="${BUILD_NUMBER}"
WORKDIR /app
COPY target/reservations-1.0.0.jar app.jar
ENV HOST=0.0.0.0 \
    APP_REVISION=${GIT_SHA}
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=3 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /health HTTP/1.0\r\n\r\n" >&3 && grep -q "^ok" <&3'
ENTRYPOINT ["java", "-jar", "app.jar", "8080"]
