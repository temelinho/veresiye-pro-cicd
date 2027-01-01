# Pipeline'da test edilen WAR dosyasını Tomcat ile paketler; WAR önceden üretilmiş olmalıdır:
#   ./mvnw package -DskipUnitTests=true && docker build -t veresiye-pro .
FROM tomcat:10.1.63-jre17-temurin-noble

# Uygulama root yetkisiyle çalışmaz
RUN useradd --system --no-create-home veresiye \
    && mkdir -p conf/Catalina/localhost \
    && chown -R veresiye webapps work temp logs conf/Catalina

COPY --chown=veresiye target/veresiye-pro.war webapps/ROOT.war

# /health'te görünen sürüm; pipeline commit numarasını verir
ARG APP_VERSION=docker
# Belleğin yarısı heap'e ayrılır; gerisi JVM'in heap dışı kullanımına kalır
ENV APP_VERSION=$APP_VERSION \
    VERESIYE_SECURE_COOKIE=true \
    CATALINA_OPTS="-XX:MaxRAMPercentage=50"

USER veresiye
EXPOSE 8080
