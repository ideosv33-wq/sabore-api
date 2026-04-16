# Etapa de build: cachear dependencias Maven antes de copiar fuentes de la aplicación
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /build

COPY mvnw mvnw.cmd ./
COPY .mvn .mvn
COPY pom.xml ./

RUN chmod +x mvnw \
	&& (./mvnw -B -ntp dependency:go-offline || ./mvnw -B -ntp dependency:resolve)

COPY src ./src
RUN ./mvnw -B -ntp package -DskipTests

# Etapa de runtime
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system --gid 1001 spring \
	&& useradd --system --uid 1001 --gid spring --no-create-home spring

COPY --from=builder --chown=spring:spring /build/target/app.jar app.jar

COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh

EXPOSE 8080

ENTRYPOINT ["/docker-entrypoint.sh"]
