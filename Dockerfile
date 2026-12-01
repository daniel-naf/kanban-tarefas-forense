# Imagem única de produção: o Tomcat serve a API em /api e o build do React em /.
# Três etapas ("multi-stage"): as duas primeiras só compilam; a imagem final leva só o Java (JRE),
# o JAR e os arquivos estáticos do front. Node, Maven e o código-fonte ficam para trás.

# ---- 1. Front: npm ci + vite build -> /front/dist ----
FROM node:26-alpine AS front
WORKDIR /front
# Copiar só os manifests antes do código faz o Docker reaproveitar a camada do "npm ci"
# enquanto as dependências não mudam (o build fica bem mais rápido).
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ---- 2. Back: Maven Wrapper -> /back/target/kanban-forense.jar ----
FROM eclipse-temurin:25-jdk AS back
# Sem unzip, o mvnw troca o download do Maven de .zip para .tar.gz, e aí o SHA-256 anotado
# (que é o do .zip) não confere mais. Com unzip, ele baixa exatamente o arquivo verificado.
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /back
COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
# Clonado no Windows, o Git pode trocar as quebras de linha por CRLF; o "\r" sobrando quebra o script
# e a conferência do SHA-256 do Maven. O sed volta tudo para LF.
# Depois, baixa as dependências numa camada própria (mesma ideia do npm ci acima).
RUN sed -i 's/\r$//' mvnw .mvn/wrapper/maven-wrapper.properties \
    && chmod +x mvnw \
    && ./mvnw -q -B dependency:go-offline
COPY backend/src src
# Os testes rodam no CI e na máquina de quem desenvolve; aqui só empacota.
RUN ./mvnw -q -B package -DskipTests

# ---- 3. Imagem final ----
FROM eclipse-temurin:25-jre-alpine
# Nunca rodar como root dentro do container.
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=back /back/target/kanban-forense.jar app.jar
COPY --from=front /front/dist frontend
ENV FRONTEND_DIR=/app/frontend
USER app
EXPOSE 8080
# MaxRAMPercentage: o Java usa até 75% da memória do container (os planos pequenos têm ~512 MB).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
