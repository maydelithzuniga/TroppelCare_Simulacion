# TropelCare Signal Engine

Backend en Spring Boot para registrar guardianes, sectores, Tropeles, señales, respuestas de cuidado y logs de notificación.

> Reemplaza los datos de integrantes antes de entregar.

## Integrantes

- Integrante 1: Nombre completo — Código UTEC
- Integrante 2: Nombre completo — Código UTEC
- Integrante 3: Nombre completo — Código UTEC

## Stack

- Java 21+
- Spring Boot 3.x
- Spring Web
- Spring Data JPA
- PostgreSQL local
- Spring Boot Mail
- GitHub Models API
- `@Async` + `@TransactionalEventListener(phase = AFTER_COMMIT)`
- JUnit 5 + Mockito

## Levantar PostgreSQL

```bash
docker run --name tropelcare-db \
  -e POSTGRES_DB=tropelcare \
  -e POSTGRES_USER=tropeluser \
  -e POSTGRES_PASSWORD=tropelpass \
  -p 5432:5432 \
  -d postgres:16
```

Si ya tienes PostgreSQL local, crea la base de datos `tropelcare` y ajusta el archivo `.env`.

## Variables de entorno

Copia el ejemplo:

```bash
cp .env.example .env
```

Completa estos valores reales en `.env`:

```properties
DB_HOST=localhost
DB_PORT=5432
DB_NAME=tropelcare
DB_USERNAME=tropeluser
DB_PASSWORD=tropelpass

GITHUB_TOKEN=<personal_access_token_con_permisos_de_models>
GITHUB_MODELS_URL=https://models.inference.ai.azure.com
MODEL_ID=gpt-4o-mini

MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=<email_del_equipo@gmail.com>
MAIL_PASSWORD=<app_password_de_16_caracteres>

ADMIN_NAME=Cameron Walker
ADMIN_EMAIL=cameron@tuckersoft.com
ADMIN_NOTIFICATION_EMAIL=<email_real_del_equipo@gmail.com>
```

El archivo `.env` está en `.gitignore`. No lo subas al repositorio.

Para Gmail usa una App Password de 16 caracteres, no la contraseña normal de tu cuenta.

## Ejecutar la app

```bash
./mvnw spring-boot:run
```

La aplicación corre en:

```text
http://localhost:8080
```

Al arrancar, el `DataInitializer` crea automáticamente a Cameron Walker si no existe un guardián con el email configurado.

## Ejecutar tests

```bash
./mvnw test
```

Los tests unitarios no requieren PostgreSQL, red ni SMTP porque usan Mockito.

## Flujo asíncrono implementado

1. `POST /api/v1/signals` entra al `SignalService` con `@Transactional`.
2. El service valida el Tropel, el guardián y que `guardianId` corresponda al responsable del Tropel.
3. Llama a GitHub Models.
4. Si la IA falla, devuelve fallback con `SENAL_CORRUPTA`, `LEVE`, `Archivo de Senales`, status `ERROR`, crea `CareResponse` con `ARCHIVE_AND_IGNORE` y no publica evento.
5. Si la IA responde bien, actualiza stats del Tropel, estabilidad del Sector si corresponde, guarda `TropelSignal` con `RECIBIDA`, crea `CareResponse` y publica `TropelSignalCreatedEvent`.
6. El controller devuelve `201`.
7. Después del commit de PostgreSQL, `TropelSignalNotificationListener` se activa con `@TransactionalEventListener(phase = AFTER_COMMIT)`.
8. El listener corre en un hilo `tropel-worker-X` por `@Async("tropelTaskExecutor")`.
9. El listener actualiza status a `PROCESANDO`, intenta enviar email, guarda `NotificationLog` con `SENT` o `FAILED`, y finalmente deja la señal en `ATENDIDA` o `ERROR`.

`SignalService` no inyecta `JavaMailSender` ni referencia directamente al listener.

## Endpoints principales

### Guardianes

```http
GET /api/v1/guardians
GET /api/v1/guardians/{id}
```

### Sectores

```http
POST /api/v1/sectors
GET /api/v1/sectors
GET /api/v1/sectors/{id}
```

Body de ejemplo:

```json
{
  "sectorCode": "SECTOR-7",
  "climate": "RETRO_ARCADE",
  "capacity": 1
}
```

### Tropeles

```http
POST /api/v1/tropels
GET /api/v1/tropels?species=GLITCHY&vitalState=ESTABLE&page=0&size=10
GET /api/v1/tropels/{id}
GET /api/v1/tropels/{id}/diary
```

Body de ejemplo:

```json
{
  "name": "BipBop",
  "species": "GLITCHY",
  "sectorId": 1,
  "guardianId": 1
}
```

### Señales

```http
POST /api/v1/signals
GET /api/v1/signals?signalType=HAMBRE&page=0&size=10
GET /api/v1/signals/{id}
GET /api/v1/signals/{id}/care-response
GET /api/v1/signals/{id}/notifications
```

Body de ejemplo:

```json
{
  "tropelId": 1,
  "guardianId": 1,
  "senderTag": "sensor-norte-7",
  "rawContent": "BipBop lleva 3 ciclos sin recibir nutrientes y ha empezado a morder los bordes del sector digital."
}
```

## Colección Postman

Importa este archivo:

```text
postman/TropelCare.postman_collection.json
```

La colección usa la variable `baseUrl = http://localhost:8080` y guarda automáticamente `sectorId`, `tropelId`, `signalId` y `signal2Id` cuando las respuestas son exitosas.

## Nota sobre el reto extra

El proyecto incluye el bonus de `personalityNote`:

- Campo `personalityNote` en `TropelSignal`.
- Prompt de IA con `personalityNote`.
- Endpoint `GET /api/v1/tropels/{id}/diary`.
