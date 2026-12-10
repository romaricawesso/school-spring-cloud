# Image Docker de departement-service (construction en 2 étapes)
# Construire seul : docker build -t departement-service ./departement-service   (ou tout lancer : docker compose up --build)

# --- Étape 1 : compilation avec Maven (le jar est produit dans l'image) ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline -B   # dépendances en cache tant que le pom ne change pas
COPY src ./src
RUN mvn -q package -DskipTests -B

# --- Étape 2 : image finale légère, seulement Java + le jar ---
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
