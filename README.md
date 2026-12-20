# WorldCupTicket — Backend

Sistema de venta de entradas para el Mundial 2026 basado en microservicios Spring Boot, con reserva temporal, pago sandbox de MercadoPago, generación de QR/PDF por entrada, notificaciones asíncronas y panel de administración.

## Arquitectura

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `gateway` | 8080 | Spring Cloud Gateway, ruteo y validación JWT |
| `eureka-server` | 8761 | Registro y descubrimiento |
| `ms-users` | 8081 | Registro, login, roles, perfil |
| `ms-catalog` | 8082 | Equipos, estadios, sectores, partidos (MongoDB) |
| `ms-sales` | 8083 | Stock, órdenes, reservas, pagos, QR/PDF y reportes |
| `ms-notifications` | 8085 | Consumidor RabbitMQ y mail simulado con adjuntos QR |
| PostgreSQL | 5433 | `ms_users_db` y `ms_sales_db` |
| MongoDB | 27017 | `ms_catalog_db` |
| RabbitMQ | 5672 / 15672 | Eventos de orden confirmada |
| MailHog | 1025 / 8025 | SMTP y UI de mails |
| Prometheus | 9090 | Métricas |
| Loki / Promtail | 3100 / 9080 | Logs centralizados |
| Grafana | 3001 | Dashboard `WorldCupTicket` (`admin` / `admin`) |

Flujo principal:

```text
Frontend -> Gateway -> ms-users / ms-catalog / ms-sales
ms-sales -> MercadoPago sandbox
MercadoPago -> webhook firmado -> ms-sales -> RabbitMQ
RabbitMQ -> ms-notifications -> MailHog (QR adjuntos)
ms-sales -> PostgreSQL (órdenes/stock)
ms-catalog -> MongoDB (fixture)
```

## Requisitos

- Docker Desktop
- Java 21 (solo si se ejecutan módulos fuera de Docker)
- Node.js 20+ para el frontend

## Configuración

```bash
cp .env.example .env
```

Completar en `.env`, como mínimo:

```env
JWT_SECRET=...
POSTGRES_USER=...
POSTGRES_PASSWORD=...
MONGO_INITDB_ROOT_USERNAME=...
MONGO_INITDB_ROOT_PASSWORD=...
RABBITMQ_DEFAULT_USER=...
RABBITMQ_DEFAULT_PASS=...
MERCADOPAGO_ACCESS_TOKEN=...
MERCADOPAGO_WEBHOOK_SECRET=...
ADMIN_EMAIL=admin@worldcupticket.com
ADMIN_PASSWORD=...
APP_PUBLIC_URL=https://<tu-tunel-publico>
APP_BACK_URL=https://<tu-tunel-publico>
APP_FRONTEND_URL=http://localhost:3000
TICKET_QR_SECRET=...
USD_TO_ARS_RATE=1000
```

`APP_PUBLIC_URL` debe ser accesible desde Internet para que MercadoPago entregue el webhook. `APP_BACK_URL` es la URL HTTPS a la que MercadoPago devuelve al usuario; `/payment/*` redirige automáticamente a `APP_FRONTEND_URL` cuando el retorno llega por un túnel `trycloudflare.com`. El checkout se abre en una pestaña nueva para mantener la aplicación abierta.

Los precios del catálogo y del frontend se muestran en **USD**; MercadoPago procesa el cobro en **ARS** convirtiendo con `USD_TO_ARS_RATE`. `TICKET_QR_SECRET` firma las URLs de validación de los QR (debe coincidir entre `ms-sales` y `ms-notifications`).

El usuario administrador se crea/actualiza al iniciar `ms-users` usando `ADMIN_EMAIL` y `ADMIN_PASSWORD`.

## Ejecutar

```bash
docker compose up -d --build
```

Verificar:

```bash
docker compose ps
curl http://localhost:8080/api/catalog/matches
curl http://localhost:8081/actuator/prometheus
```

Frontend:

```bash
cd ../worldcupticket-frontend
npm install
npm run dev
```

## Funcionalidades

- Catálogo de **104 partidos** (72 de fase de grupos + 32 de eliminación directa) y **16 estadios**; el contador del home se actualiza con la cantidad real del catálogo.
- **Fixture y horarios oficiales del Mundial 2026** cargados desde la fuente FIFA, con horario local de sede; los partidos se muestran sin resultados.
- Reserva de **40 segundos**, máximo **6 entradas por orden** y liberación automática de stock al expirar.
- Carrito aislado por sesión de usuario, filtros del home persistidos en la URL, historial de compras ordenado del más reciente al más antiguo y errores legibles ante caídas de servicios.
- Login con bloqueo por fuerza bruta por email e IP: tras 5 fallos se rechaza cualquier intento durante 5 minutos (`429` + `Retry-After`), incluso con credenciales válidas u otro email; el formulario deshabilita los campos y muestra una cuenta regresiva.
- Pago sandbox de MercadoPago con preferencia en ARS, webhook firmado (`x-signature` / HMAC-SHA256), idempotencia y circuit breaker Resilience4J (`mercadoPagoCB`).
- **Un QR y un PDF por entrada individual**, no por línea de compra. Cada QR es una URL firmada (`/validate/ticket/{ticketId}?sig=...`) que abre una página pública de validación.
- Mail asíncrono al email registrado con un adjunto QR por entrada y aviso a usuarios afectados cuando el admin modifica, pausa o elimina un partido, detallando qué cambió (fecha/hora, equipos, estadio, fase, precios por sector o estado de ventas).
- Stock sincronizado con la capacidad real de los sectores del estadio; al confirmar un pago se revalidan ventas activas, existencia del sector, capacidad y precio vigente.
- **Rechazo con reembolso automático**: si el pago se aprueba pero la revalidación falla (cambio de precio, ventas pausadas, sector eliminado o sin capacidad), la orden pasa a `CANCELLED`, se registra `paymentId` y `refundPending=true`, se llama al reembolso de MercadoPago y, si se confirma, se marca `refunded=true`. Los webhooks duplicados no reembolsan dos veces. La página de resultado muestra por separado el estado del pago y de la orden (pago revertido, pago acreditado con reembolso pendiente o pago no acreditado).
- Panel admin (`/admin`): ABM de partidos, precios, sectores/capacidad/VIP, pausa de ventas y reportes en USD.
- Edición de perfil, historial de compras y “Mis entradas”.
- Observabilidad: métricas Micrometer/Prometheus, logs Loki/Promtail y dashboard Grafana.

## Endpoints principales

```text
POST /api/auth/register
POST /api/auth/login
GET  /api/users/me
PUT  /api/users/me
GET  /api/catalog/matches
GET  /api/catalog/stadiums
GET  /api/sales/matches/{matchId}/stock
POST /api/sales/orders
GET  /api/sales/orders
GET  /api/sales/tickets
GET  /api/sales/tickets/{ticketId}/qr
GET  /api/sales/tickets/{ticketId}/pdf
GET  /api/sales/tickets/{ticketId}/validate?sig=...
POST /api/sales/payments/webhooks/mercadopago
GET  /api/sales/admin/reports/summary
POST /api/catalog/admin/matches
PUT  /api/catalog/admin/matches/{id}
PATCH /api/catalog/admin/matches/{id}/sales
DELETE /api/catalog/admin/matches/{id}
PUT  /api/catalog/admin/stadiums/{id}/sectors
```

Los endpoints `/api/catalog/admin/**` y `/api/sales/admin/**` requieren `ROLE_ADMIN`. El endpoint de validación de QR es público y requiere la firma `sig` válida.

## Demo de compra

1. Registrarse o iniciar sesión como cliente.
2. Elegir partido y sector, agregar hasta 6 entradas.
3. Confirmar compra y pagar en MercadoPago sandbox.
4. El webhook confirma la orden, descuenta stock y publica `order.confirmed`. Si el pago llega aprobado pero el partido fue pausado, cambió el precio o el sector ya no tiene stock, la orden se cancela y el pago se reembolsa automáticamente.
5. `ms-notifications` envía el mail con los QR adjuntos a MailHog (`http://localhost:8025`).
6. En “Mis entradas” se descargan QR/PDF individuales.
7. Como admin, revisar `/admin` y los reportes.

Smoke test rápido (requiere el backend levantado y `.env`):

```bash
bash scripts/smoke-test.sh
```

Valida login admin, 104 partidos, reporte de ventas y métricas de los 5 servicios.

Tarjeta de prueba habitual de MercadoPago sandbox:

```text
Mastercard 5031 7557 3453 0604
CVV 123
Vencimiento 11/30
Titular APRO
DNI 12345678
```

## Monitoreo

- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3001` (`admin` / `admin`)
- Loki: `http://localhost:3100`
- MailHog: `http://localhost:8025`
- RabbitMQ: `http://localhost:15672`
- Circuit breakers: `http://localhost:8083/actuator/circuitbreakers`

## Notas

- **Fixture y horarios oficiales (sin resultados)**: `ms-catalog/src/main/resources/fixtures/worldcup-2026.json` contiene los 104 partidos con equipos, estadio, fase y horario local, extraídos el 2026-12-20 de la página de FIFA indicada en `fixture` (API pública `api.fifa.com/api/v3/calendar/matches`, `idCompetition=17`, `idSeason=285023`). No se cargan ni exponen marcadores. Al arrancar, si detecta que el fixture oficial todavía no está cargado, `DataSeeder` sincroniza los partidos existentes conservando sus IDs para no romper órdenes/entradas históricas; una vez migrado no pisa los cambios que haga el admin.
- **Precios**: se toman de la información de tickets de la Scottish FA para la asignación PMA de Escocia en el Mundial 2026 (`OfficialPriceTable`). Los tres partidos de Escocia en grupos y todas las rondas de eliminación usan la fila publicada que corresponde. Como la fuente publica categorías (Cat 1 a Cat 4) y no precios por sector de cada estadio, a cada sector sin precio oficial propio se le asigna un precio aproximado según los sectores similares: Cat 1 = VIP/Palcos, Cat 2 = Especial Bajo/Platea Central, Cat 3 = General Norte/Superior Oeste-Este, Cat 4 = General Sur/Superior Norte-Sur (cualquier otro sector GENERAL usa Cat 3 como aproximación). El resto de los partidos de grupos usa la fila base de grupos (`GROUP_BASE`, Haití vs Escocia) de la misma fuente porque no está detallada.
- **Reembolsos**: `ms-sales` usa `PaymentClient.refund(paymentId)` de MercadoPago cuando una orden aprobada no supera la revalidación (precio cambiado, ventas pausadas, sector eliminado o capacidad insuficiente). El estado `refunded`, `refundPending`, `paymentId` y `refundedAt` quedan persistidos para idempotencia. Si MercadoPago rechaza el reembolso, la orden queda cancelada con `refundPending=true` y la UI lo informa explícitamente.
- **Fuerza bruta**: el gateway reemplaza `X-Forwarded-For` por la IP real de la conexión y `ms-users` bloquea por email e IP tras 5 fallos. El bloqueo corre antes de consultar la base o validar la contraseña y no admite intentos con otras cuentas desde la misma IP.
- Los archivos `.env` y `application.properties` locales no se versionan.
- El frontend está en el repositorio `worldcupticket-frontend`.
