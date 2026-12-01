# ---------------------------------------------------------------------------
# Imagen de produccion del backend de Room Mind.
# Etapa 1 compila el JAR con Maven; etapa 2 lo ejecuta sobre un JRE liviano.
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=compilacion /app/target/roommind-backend-*.jar app.jar
# Los planes gratuitos tienen ~512 MB: limitar el heap evita reinicios por memoria.
# Los servidores corren en UTC; los plazos, cierres de periodo y recordatorios
# usan la fecha local, asi que se fija la hora de Colombia.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -Duser.timezone=America/Bogota"
ENV SPRING_PROFILES_ACTIVE=postgres
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
