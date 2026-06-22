# Etapa 1: build — compila el proyecto con el JDK completo
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copiamos primero solo lo necesario para descargar dependencias
# (aprovecha la caché de Docker si el código cambia pero las dependencias no)
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./
RUN ./gradlew dependencies --no-daemon

# Ahora copiamos el resto del código y compilamos
COPY src ./src
RUN ./gradlew clean build -x test --no-daemon

# Etapa 2: runtime — imagen final, liviana, sin el JDK ni Gradle
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]