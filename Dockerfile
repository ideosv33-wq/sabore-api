# Etapa de build: cachear dependencias Maven antes de copiar fuentes de la aplicación
FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /build

COPY mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY pom.xml ./

RUN chmod +x mvnw \
	&& (./mvnw -B -ntp dependency:go-offline || ./mvnw -B -ntp dependency:resolve)

COPY src ./src
RUN ./mvnw -B -ntp package -DskipTests

# Etapa de runtime (Alpine: menos CVEs de OS que la variante Ubuntu)
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Zona horaria del contenedor (SO + JVM). tzdata es imprescindible: sin la base de zonas,
# la JVM Alpine no resuelve "America/Montevideo" y cae a UTC.
ENV TZ=America/Montevideo

RUN apk add --no-cache su-exec tzdata \
	&& addgroup -g 1001 spring \
	&& adduser -D -u 1001 -G spring -h /nonexistent -s /sbin/nologin spring

COPY --from=builder --chown=spring:spring /build/target/app.jar app.jar

COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh

EXPOSE 8080

ENTRYPOINT ["/docker-entrypoint.sh"]
