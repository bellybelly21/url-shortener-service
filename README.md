# URL Shortener Service (`url-shortener-service`)

Servicio acortador de URLs de alto rendimiento construido con **Java 21** y **Spring Boot 4.2.0**, diseñado con arquitectura *cloud-ready* sin dependencia de contenedores locales. Integra caché distribuida en **Redis Cloud**, persistencia con **Spring Data JPA (H2)**, analítica asíncrona de clics, observabilidad completa con **OpenTelemetry + Grafana Cloud** y análisis estático continuo con **SonarQube**.

---

## Arquitectura y flujo de datos

```text
                        ┌──────────────────────┐
                        │    Cliente HTTP      │
                        └──────────┬───────────┘
                                   │
                    POST /api/v1/shorten | GET /{shortCode}
                                   │
                        ┌──────────▼───────────┐
                        │ UrlShortenerController│ (Validación Base62 + @RestControllerAdvice)
                        └──────────┬───────────┘
                                   │
                        ┌──────────▼───────────┐
                        │  UrlShortenerService │ (@Observed + Métricas Micrometer)
                        └──┬────────────────┬──┘
                           │                │
            1. Cache Hit   │                │ 2. Cache Miss / Write-Through
          (TTL 24 horas)   │                │
                 ┌─────────▼───┐        ┌───▼──────────┐
                 │ Redis Cloud │        │ Base de Datos│
                 │  (K/V url:) │        │   H2 (JPA)   │
                 └─────────────┘        └──────┬───────┘
                                               │
                                   ┌───────────▼───────────┐
                                   │   Analítica Asíncrona  │ (Span: analytics.record.click)
                                   └───────────┬───────────┘
                                               │
                                   Exportación OTLP (cada 60s)
                                               │
                        ┌──────────────────────▼──────────────────────┐
                        │                Grafana Cloud                │
                        │   Tempo (Trazas)   |   Prometheus (Métricas) │
                        └─────────────────────────────────────────────┘
```

### Características
- **Codificación Base62:** Transforma los IDs autoincrementales en códigos cortos alfanuméricos (`[a-zA-Z0-9]+`).
- **Estrategia de Caché Híbrida:** *Write-Through* al crear enlaces (precarga inmediata en Redis con TTL de 24 horas) y *Cache-Aside* al resolver redirecciones.
- **Protección de Rutas y Manejo de Errores:** Restricción por expresión regular lineal en el controlador para evitar que peticiones automáticas del navegador (como `/favicon.ico`) consulten Redis o H2, junto con respuestas `404 Not Found` controladas mediante `GlobalExceptionHandler`.
- **Observabilidad End-to-End:** Instrumentación automática y personalizada (`@Observed`) con propagación de `Trace ID` hacia tareas asíncronas.
- **Calidad Verificada:** Cobertura de pruebas superior al **84%** con JUnit 5, Mockito y JaCoCo, validada con `0 Issues` y `0 Security Hotspots` en SonarQube.

---

## Stack

| Categoría | Tecnología | Uso en el Proyecto |
| :--- | :--- | :--- |
| **Lenguaje y Framework** | Java 21, Spring Boot 4.2.0 | API REST, inyección de dependencias y ejecución asíncrona |
| **Caché Distribuida** | Redis Cloud (`StringRedisTemplate`) | Almacenamiento clave-valor (`url:{shortCode}`) de baja latencia |
| **Persistencia** | Spring Data JPA + H2 | Almacenamiento relacional de URLs y registro de clics |
| **Observabilidad** | Micrometer + OpenTelemetry (OTLP) | Exportación de métricas y trazas distribuidas |
| **Visualización** | Grafana Cloud (Tempo & Prometheus) | Inspección de trazas en cascada y dashboards en tiempo real |
| **Testing y Calidad** | JUnit 5, Mockito, JaCoCo, SonarQube | Pruebas unitarias/integración y análisis estático de código |

---

## Requisitos previos

- **JDK 21** instalado y configurado en `JAVA_HOME`.
- **Maven Wrapper** incluido en el repositorio (`mvnw.cmd` en Windows / `./mvnw` en Linux/macOS).
- Cuenta gratuita en **Redis Cloud** (instancia activa).
- Cuenta gratuita en **Grafana Cloud** (con token OTLP habilitado para Tempo y Prometheus).
- **SonarQube Community Edition** (opcional, para ejecutar análisis estático local en `http://localhost:9000`).

---

## Configuración de entorno y secretos

Las credenciales externas no se almacenan en el repositorio. Copia el archivo plantilla `src/main/resources/application-local.yml.example` como `src/main/resources/application-local.yml` (ignorado en `.gitignore`) y completa tus credenciales:

```yaml
spring:
  data:
    redis:
      host: TU_HOST_DE_REDIS_CLOUD
      port: 12345
      password: TU_PASSWORD_DE_REDIS_CLOUD

management:
  otlp:
    metrics:
      export:
        url: [https://otlp-gateway-prod-xx.grafana.net/otlp/v1/metrics](https://otlp-gateway-prod-xx.grafana.net/otlp/v1/metrics)
        step: 60s
        headers:
          Authorization: "Basic TU_TOKEN_BASE64_DE_GRAFANA"
    tracing:
      endpoint: [https://otlp-gateway-prod-xx.grafana.net/otlp/v1/traces](https://otlp-gateway-prod-xx.grafana.net/otlp/v1/traces)
      headers:
        Authorization: "Basic TU_TOKEN_BASE64_DE_GRAFANA"
  tracing:
    sampling:
      probability: 1.0
```

Entradas protegidas en `.gitignore`:

```gitignore
src/main/resources/application-local.yml
data/
```

---

## Ejecución local

1. **Clonar el repositorio y entrar al directorio:**
   ```bash
   git clone [https://github.com/bellybelly21/url-shortener-service.git](https://github.com/bellybelly21/url-shortener-service.git)
   cd url-shortener-service
   ```

2. **Arrancar la aplicación:**
   - **Windows (PowerShell):**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
   - **Linux / macOS:**
     ```bash
     ./mvnw spring-boot:run
     ```

El servidor quedará disponible en `http://localhost:8080`.

---

## Documentación de la API

### 1. Acortar una URL
Crea un nuevo enlace corto, lo persiste en H2 y lo precarga en Redis Cloud.

- **Endpoint:** `POST /api/v1/shorten`
- **Headers:** `Content-Type: application/json`
- **Body:**
  ```json
  {
    "url": "[https://spring.io](https://spring.io)"
  }
  ```
- **Ejemplo con `curl`:**
  ```bash
  curl -i -X POST http://localhost:8080/api/v1/shorten \
    -H "Content-Type: application/json" \
    -d '{"url":"[https://spring.io](https://spring.io)"}'
  ```
- **Respuesta (`201 Created`):**
  ```json
  {
    "shortCode": "1"
  }
  ```

### 2. Redirigir a la URL original
Resuelve el código corto desde Redis (o H2 en caso de *Cache Miss*), registra el clic de forma asíncrona y redirige al destino.

- **Endpoint:** `GET /{shortCode}` (acepta únicamente caracteres Base62 `[a-zA-Z0-9]+`)
- **Ejemplo con `curl`:**
  ```bash
  curl -i http://localhost:8080/1
  ```
- **Respuestas:**
  - `302 Found`: Incluye la cabecera `Location: https://spring.io`.
  - `404 Not Found`: Si el código no existe (`{"error": "Código corto no encontrado: 999"}`).

---

## Observabilidad en Grafana

La aplicación publica telemetría bajo el nombre de servicio **`url-shortener-service`** cada 60 segundos.

![Dashboard de Observabilidad en Grafana Cloud](docs/grafana-dashboard.png)

### Trazas distribuidas (Tempo)
En **Explore → Tempo**, filtra por `Service Name = url-shortener-service`. Al abrir cualquier traza `http get /{shortCode}` podrás inspeccionar en cascada:
1. El span HTTP de entrada.
2. La operación instrumentada `shortener.resolve` y la consulta a Redis.
3. El span asíncrono `analytics.record.click` correlacionado bajo el mismo `Trace ID`.

### Consultas PromQL para dashboards (Prometheus)

- **Tasa de Cache Hits vs. Cache Misses:**
  ```promql
  shortener_cache_hits_total{service_name="url-shortener-service"}
  shortener_cache_misses_total{service_name="url-shortener-service"}
  ```

- **Porcentaje de Efectividad de Caché (Cache Hit Ratio %):**
  ```promql
  (sum(shortener_cache_hits_total{service_name="url-shortener-service"}) /
  (sum(shortener_cache_hits_total{service_name="url-shortener-service"}) +
   sum(shortener_cache_misses_total{service_name="url-shortener-service"}))) * 100
  ```

- **Latencia Promedio por Endpoint (en milisegundos):**
  ```promql
  rate(http_server_requests_milliseconds_sum{service_name="url-shortener-service"}[15m]) /
  rate(http_server_requests_milliseconds_count{service_name="url-shortener-service"}[15m])
  ```

---

## Pruebas y calidad de código (SonarQube)

> **Nota:** Detén el servidor (`Ctrl + C`) antes de ejecutar las pruebas para evitar bloqueos sobre el archivo local de base de datos H2.

![Reporte de Calidad en SonarQube](docs/sonarqube-overview.png)

1. **Ejecutar suite de pruebas y reporte de cobertura JaCoCo:**
   - **Windows (PowerShell):**
     ```powershell
     .\mvnw.cmd clean verify
     ```
   - **Linux / macOS:**
     ```bash
     ./mvnw clean verify
     ```

2. **Enviar análisis estático a SonarQube local (`http://localhost:9000`):**
   - **Windows (PowerShell):**
     ```powershell
     .\mvnw.cmd clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar `
       "-Dsonar.projectKey=urlshortener" `
       "-Dsonar.host.url=http://localhost:9000" `
       "-Dsonar.token=TU_TOKEN_DE_SONARQUBE"
     ```
   - **Linux / macOS (Bash):**
     ```bash
     ./mvnw clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
       -Dsonar.projectKey=urlshortener \
       -Dsonar.host.url=http://localhost:9000 \
       -Dsonar.token=TU_TOKEN_DE_SONARQUBE
     ```