# Tickets Backend - Microservicios Spring Boot

## 1. Integrantes
- **Raúl Palestro**

## 2. Arquitectura y Microservicios
El backend está dividido en dos microservicios independientes desplegados en **Render**:

1. **Microservicio de Usuarios (`usuarios-llco`):**
   - Gestiona la autenticación de usuarios, generación de tokens **JWT**, validación de credenciales y consulta de responsables técnicos.
2. **Microservicio de Tickets (`tickets-esuc`):**
   - Gestiona el ciclo de vida completo (CRUD y cambios de estado) de los tickets de mantención, catálogos de categorías y ubicaciones, comentarios, historial de estados y solicitud de materiales.
   - Valida los tokens JWT emitidos por el servicio de usuarios mediante una clave secreta compartida (`JWT_SECRET`).

## 3. Tecnologías y Base de Datos
- **Framework:** Spring Boot (Spring Web, Spring Data JPA, Spring Security)
- **Autenticación:** JSON Web Tokens (JWT)
- **Base de Datos:** PostgreSQL alojada en **Neon**
- **Despliegue:** Contenedores Docker en **Render**

## 4. Endpoints Expuestos

### Servicio de Usuarios (`usuarios-llco`)
- `POST /api/auth/login` — Autenticación de usuario y generación de token JWT (Pública).
- `GET /api/usuarios/responsables` — Listado de técnicos/responsables activos para asignación (Bearer Token).

### Servicio de Tickets y Catálogos (`tickets-esuc`)
- `GET /api/categorias` — Obtención del catálogo de categorías de mantención (Bearer Token).
- `GET /api/ubicaciones` — Obtención del catálogo de ubicaciones del establecimiento (Bearer Token).
- `GET /api/tickets` — Listado de tickets con soporte para filtros por `estado`, `prioridad`, `categoriaId`, `ubicacionId` y `query` (Bearer Token).
- `GET /api/tickets/{id}` — Consulta del detalle completo de un ticket: comentarios, historial de estados y evidencias (Bearer Token).
- `POST /api/tickets` — Creación de una nueva solicitud de mantención (Solicitante).
- `PUT /api/tickets/{id}/gestionar` — Asignación de responsable, prioridad, categoría y cambio de estado (Administrador).
- `PATCH /api/tickets/{id}/iniciar` — Inicio de atención técnica del ticket (Responsable).
- `PATCH /api/tickets/{id}/solucionar` — Registro de solución técnica aplicada (Responsable).
- `PATCH /api/tickets/{id}/confirmar` — Confirmación de cierre por parte del solicitante (Solicitante).
- `PATCH /api/tickets/{id}/cancelar` — Cancelación de ticket con registro de motivo (Bearer Token).
- `POST /api/tickets/{id}/comentarios` — Agregado de comentarios en el historial del ticket (Bearer Token).
- `POST /api/tickets/{id}/materiales` — Registro de solicitud de materiales asociados al ticket (Responsable).
- `DELETE /api/tickets/{id}` — Eliminación de ticket (Administrador).
