# Tickets – Backend (2 Microservicios Spring Boot)

Backend distribuido para la gestión de solicitudes de mantención de la **Escuela Escritora Marcela Paz**.

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `usuarios-service` | 8081 | Registro público, autenticación, recuperación de contraseña, perfil y emisión de JWT |
| `tickets-service`  | 8082 | Tickets, flujo de estados, comentarios, materiales, evidencias y catálogos |

```
App Android ──login/registro──▶ usuarios-service (8081) ──▶ BD usuarios (PostgreSQL)
     │  JWT
     └────────────────────────▶ tickets-service (8082) ──▶ BD tickets (PostgreSQL) + evidencias
                                        │
                                        └─ GET /api/usuarios/{id} (con JWT) para validar responsable
```

- Cada microservicio posee **su propia base de datos PostgreSQL** independiente. `tickets-service` valida el token JWT mediante clave secreta compartida (`JWT_SECRET`) y consulta `usuarios-service` al asignar responsables.
- Roles soportados: `SOLICITANTE`, `RESPONSABLE` y `ADMINISTRADOR`.

## Versiones y Stack

| Componente | Versión / Tecnología |
|---|---|
| Spring Boot | 4.0.6 (Spring Framework 7, Spring Security 7, Hibernate 7) |
| Java | 21 |
| Maven | Wrapper incluido (`./mvnw`) |
| Seguridad / JWT | `nimbus-jose-jwt` 10.0.2 (HS256) + contraseñas cifradas con BCrypt |
| Contenedores | Docker multi-stage (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`) |
| Base de datos | PostgreSQL (Neon en producción / H2 en memoria para pruebas locales) |

## Ejecución Local

### Opción A: sin Docker (H2 en memoria)
```bash
export JWT_SECRET="clave-secreta-compartida-minimo-32-caracteres"
cd usuarios-service && ./mvnw spring-boot:run
cd tickets-service  && ./mvnw spring-boot:run
```
*(En Windows utilizar `mvnw.cmd spring-boot:run`.)*

### Opción B: Docker + PostgreSQL
```bash
cp .env.example .env
docker compose up --build
```

## Despliegue en Render
Ambos microservicios están desplegados en Render (plan gratuito; la primera petición tras inactividad puede tardar ~40-60 segundos en despertar el servicio):
- **`usuarios-service`:** `https://tickets-usuarios.onrender.com`
- **`tickets-service`:** `https://tickets-backend-1u7d.onrender.com`

## Pruebas Unitarias
```bash
cd usuarios-service && ./mvnw test
cd tickets-service  && ./mvnw test
```

## Usuarios de Demostración (`APP_SEED=true`, clave `123456`)
- **Administrador:** `ti@mpaz.test` (Carlos Rojas)
- **Responsables:** `luis@mpaz.test` (Luis Pérez), `marta@mpaz.test` (Marta Soto)
- **Solicitantes:** `andrea@mpaz.test` (Andrea Vidal), `jorge@mpaz.test` (Jorge Núñez), `paula@mpaz.test` (Paula Araya)

## Endpoints – `usuarios-service`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/api/auth/login` | Público | `{correo, password}` → `{token, tipo, usuario}` |
| `POST` | `/api/auth/registro` | Público | `{nombre, cargo, correo, password}` → Crea cuenta `SOLICITANTE` y devuelve `{token, tipo, usuario}` |
| `POST` | `/api/auth/recuperar-password/solicitar` | Público | `{correo}` → Genera código temporal de 6 dígitos |
| `POST` | `/api/auth/recuperar-password/confirmar` | Público | `{correo, codigo, nuevaPassword}` → Actualiza contraseña |
| `GET` | `/api/usuarios/me` | Autenticado | Obtiene el perfil del usuario en sesión |
| `PUT` | `/api/usuarios/me/password` | Autenticado | `{actual, nueva}` → Cambia la contraseña actual |
| `GET` | `/api/usuarios/responsables` | Autenticado | Lista administradores y responsables activos |
| `GET` | `/api/usuarios/{id}` | Autenticado | Resumen público del usuario |
| `GET` | `/api/usuarios?rol=` | Administrador | Listado completo de usuarios |
| `POST` | `/api/usuarios` | Administrador | Creación administrativa de usuario con cualquier rol |
| `PUT` | `/api/usuarios/{id}` | Administrador | Edición, activación/desactivación o cambio de rol |

## Endpoints – `tickets-service`

Todas las rutas requieren cabecera `Authorization: Bearer <token>`.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `GET` | `/api/catalogos/categorias` · `/ubicaciones` | Todos | Listado de categorías y ubicaciones |
| `POST` | `/api/catalogos/categorias` · `/ubicaciones` | Administrador | Crear categoría o ubicación |
| `PUT` · `DELETE` | `/api/catalogos/categorias/{id}` · `/ubicaciones/{id}` | Administrador | Editar o eliminar catálogo |
| `POST` | `/api/tickets` | Solicitante | Crear nueva solicitud de mantención |
| `GET` | `/api/tickets` | Todos | Listado filtrado según rol (`estado`, `prioridad`, `categoriaId`, `ubicacionId`, `q`) |
| `GET` | `/api/tickets/resumen` | Administrador | Conteo de tickets por estado |
| `GET` | `/api/tickets/{id}` | Participantes | Detalle completo (ticket, comentarios, historial y evidencias) |
| `PUT` | `/api/tickets/{id}/gestion` | Administrador | Definir categoría, prioridad, responsable y estado |
| `DELETE` | `/api/tickets/{id}` | Administrador | Eliminar ticket |
| `POST` | `/api/tickets/{id}/iniciar` | Responsable | Cambia estado de `ASIGNADO` a `EN_PROCESO` |
| `POST` | `/api/tickets/{id}/materiales` | Responsable | `{texto}` → Registra solicitud de materiales |
| `POST` | `/api/tickets/{id}/solucion` | Responsable | `{acciones}` → Cambia estado a `SOLUCIONADO` |
| `POST` | `/api/tickets/{id}/devolver` | Responsable | `{motivo}` → Devuelve ticket a `REVISADO` |
| `POST` | `/api/tickets/{id}/cancelar` | Solicitante / Admin | `{motivo}` → Cancela el ticket |
| `POST` | `/api/tickets/{id}/confirmar` | Solicitante | Confirma solución (`SOLUCIONADO` → `CERRADO`) |
| `POST` | `/api/tickets/{id}/rechazar` | Solicitante | `{motivo}` → Reabre el ticket a `EN_PROCESO` |
| `POST` | `/api/tickets/{id}/comentarios` | Participantes | `{texto}` → Agrega comentario al ticket |
| `POST` | `/api/tickets/{id}/evidencias` | Solicitante / Resp. | Adjunta evidencia fotográfica (`multipart/form-data`) |
| `GET` | `/api/evidencias/{id}/archivo` | Participantes | Descarga imagen de evidencia |

## Variables de Entorno

| Variable | Servicio | Por defecto |
|---|---|---|
| `PORT` | Ambos | `8081` (usuarios) / `8082` (tickets) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Ambos | H2 en memoria (en Render apunta a PostgreSQL Neon) |
| `DDL_AUTO` | Ambos | `update` |
| `JWT_SECRET` | Ambos (**iguales**) | **Obligatorio** (mínimo 32 caracteres) |
| `JWT_HORAS` | Ambos | `8` |
| `APP_SEED` | `usuarios-service` | `true` |
| `USUARIOS_URL` | `tickets-service` | `http://localhost:8081` |
| `STORAGE_DIR` | `tickets-service` | `./uploads` |
| `APP_ZONA` | `tickets-service` | `America/Santiago` |
