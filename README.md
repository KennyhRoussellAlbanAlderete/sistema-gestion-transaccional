# Sistema de Gestión Transaccional

Aplicación web fullstack para la operación diaria de un procesador de pagos con tarjeta: consulta de
transacciones de comercios afiliados, anulación de ventas, registro y seguimiento de incidencias,
reportes y **conciliación diaria** de operaciones inconsistentes.

> Todos los datos (comercios, RUC, tarjetas, montos) son ficticios y se generan automáticamente.

![Dashboard](docs/dashboard.png)

## Tecnologías

| Capa | Stack |
|------|-------|
| Backend | Java 17, Spring Boot 3 (Web, Data JPA, Security, Validation), JWT, OpenAPI/Swagger |
| Base de datos | SQL Server 2022 (procedimientos almacenados, índices, constraints) · H2 para desarrollo y pruebas |
| Frontend | Angular 19 (standalone components, signals), Bootstrap 5 |
| Pruebas | JUnit 5, MockMvc, colección Postman |
| DevOps | Docker Compose, GitHub Actions |

## Arquitectura

```
frontend/ (Angular)  ──HTTP + JWT──►  backend/ (Spring Boot REST)  ──JPA / JDBC──►  SQL Server
                                        │                                         ├─ tablas + índices
                                        ├─ controllers → services → repositories ├─ sp_resumen_dashboard
                                        └─ ReporteRepository ─────── EXEC ──────► ├─ sp_resumen_por_comercio
                                                                                  ├─ sp_resumen_por_marca
                                                                                  └─ sp_conciliacion_diaria
```

- **Búsquedas** (transacciones, comercios, incidencias): JPA con `Specification` y paginación.
- **Reportes**: procedimientos almacenados en SQL Server. La interfaz `ReporteRepository` tiene dos
  implementaciones: `SqlServerReporteRepository` (ejecuta los SP) y `JpaReporteRepository`
  (misma lógica sobre H2), seleccionadas por perfil de Spring.

## Funcionalidades

- **Transacciones**: filtros por estado, marca, tipo, rango de fechas y referencia; detalle con código de
  respuesta ISO 8583 (00, 05, 51, 91…); anulación de ventas del mismo día (solo rol `ADMIN`).
- **Incidencias**: registro vinculado a un comercio y opcionalmente a una transacción; flujo de estados
  `ABIERTA → EN_PROCESO → ESCALADA → RESUELTA → CERRADA` validado en el dominio (no se puede cerrar
  sin resolver ni resolver sin registrar la solución).
- **Dashboard**: total de operaciones, monto aprobado, tasa de aprobación y resumen por comercio y marca.
- **Conciliación diaria**: detecta aprobadas sin código de autorización, estado inconsistente con el código
  de respuesta, pendientes sin respuesta, reversos sin venta original y reversos que exceden la venta.

| Transacciones | Incidencias |
|---|---|
| ![Transacciones](docs/transacciones.png) | ![Incidencias](docs/incidencias.png) |

## Seguridad (OWASP)

- Autenticación **JWT** stateless y autorización por rol (`ADMIN`, `ANALISTA`) con `@PreAuthorize`.
- Contraseñas con **BCrypt**; usuarios iniciales y secreto JWT tomados de variables de entorno.
- **Inyección SQL**: todas las consultas usan parámetros enlazados (JPA, `Specification`, `JdbcTemplate`).
- **Datos de tarjeta**: nunca se almacena el PAN completo, solo BIN + últimos 4 dígitos (también validado con
  un `CHECK` en la base de datos).
- Validación de entrada con Bean Validation y mensajes de error genéricos (sin trazas internas ni
  enumeración de usuarios en el login).
- CORS restringido al origen del frontend, usuario de base de datos con privilegios mínimos y contenedor
  que no se ejecuta como root.

## Cómo ejecutarlo

### Opción 1: desarrollo rápido (H2 en memoria)

```bash
# Backend (http://localhost:8080 · Swagger en /swagger-ui.html)
cd backend
mvn spring-boot:run

# Frontend (http://localhost:4200)
cd frontend
npm install
npm start
```

Usuarios de desarrollo: `admin / Admin123!` y `analista / Analista123!`.

### Opción 2: SQL Server con Docker

```bash
cp .env.example .env   # completar contraseñas y APP_JWT_SECRET (openssl rand -base64 48)
docker compose up --build
```

Esto levanta SQL Server, ejecuta los scripts de `database/` (esquema, procedimientos y datos de ejemplo) y
arranca la API con el perfil `sqlserver`.

## Pruebas

```bash
cd backend && mvn test
```

- Pruebas unitarias del dominio (flujo de incidencias, enmascaramiento de PAN).
- Pruebas de integración con MockMvc: login, token inválido, permisos por rol, validaciones, anulación,
  incidencias y reportes.
- `postman/SGT.postman_collection.json`: colección con scripts de prueba (guarda el token automáticamente).

## Estructura

```
backend/     API REST Spring Boot
database/    Scripts SQL Server: esquema, procedimientos almacenados y datos de ejemplo
frontend/    Aplicación Angular
postman/     Colección de pruebas de la API
docs/        Capturas de pantalla
```

## Autor

**Kennyh Roussell Alban Alderete** · [LinkedIn](https://www.linkedin.com/in/kennyh-alban-alderete-5bbb0635b)
