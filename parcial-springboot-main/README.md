# CampusTechHub

Plataforma académica para publicar talleres y mentorías, gestionar cuentas e inscribirse en actividades. El backend usa Java 21, Spring Boot, Gradle, Spring Data JPA y PostgreSQL. El frontend está en `frontend/` y usa HTML, CSS y JavaScript. Los dos se ejecutan por separado y se comunican mediante una API REST con autenticación Bearer JWT.

## Arranque local

Necesitas Java 21, PostgreSQL y Python 3 o Live Server para servir el frontend. Ejecuta los comandos desde la raíz del repositorio.

1. Inicia PostgreSQL y crea una base de datos llamada `campustech`.
2. Copia el archivo de ejemplo a `.env` si todavía no tienes uno.

   ```powershell
   Copy-Item .env.example .env
   ```

3. Completa `DB_URL`, `DB_USER` y `DB_PASSWORD` en `.env` con tu configuración de PostgreSQL. Una URL local de ejemplo es `jdbc:postgresql://localhost:5432/campustech`.
4. Para una **base de datos local de demostración**, usa este administrador inicial. La aplicación lo crea al arrancar solo si no existe ninguna cuenta con rol ADMIN.

   ```dotenv
   ADMIN_NAME=Administrador de prueba
   ADMIN_EMAIL=admin@campustech.local
   ADMIN_PASSWORD=CampusTechDemo2026!
   ```

   Si ya hay un ADMIN, las variables `ADMIN_*` son opcionales y puedes iniciar sesión con una cuenta existente. Si falta un ADMIN y el correo configurado ya pertenece a un USER, el arranque pide otro correo. La contraseña de arriba es pública y está destinada a la demostración local. Guarda las credenciales de PostgreSQL y los secretos de otros entornos en tu `.env` local.

5. Genera la clave de firma y copia el resultado a `JWT_SECRET_BASE64` en `.env`. El token dura 30 minutos por defecto. Puedes ajustar ese tiempo con `JWT_TTL_SECONDS`.

   ```powershell
   $bytes = [byte[]]::new(32)
   $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
   try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
   [Convert]::ToBase64String($bytes)
   ```

6. Arranca el backend y espera el mensaje `Started CampusTechHubApplication`. En Linux o macOS usa `bash gradlew bootRun`.

   ```powershell
   .\gradlew.bat bootRun
   ```

7. En otra terminal, sirve el frontend. Puedes usar Live Server en el puerto 5500 como alternativa.

   ```powershell
   python -m http.server 5500 --bind 127.0.0.1 --directory frontend
   ```

8. Abre [CampusTechHub](http://127.0.0.1:5500/) e inicia sesión con el administrador.

El frontend apunta por defecto a `http://localhost:8080/api`. Si cambias el puerto del backend, actualiza `api-base` en `frontend/index.html`. Los orígenes locales permitidos son `http://localhost:5500`, `http://127.0.0.1:5500` y `http://localhost:3000`.

## Recorrido de evaluación

1. Inicia sesión como administrador y crea un taller programado de capacidad 1 con una fecha futura.
2. Abre **Gestión de usuarios** y crea una cuenta con rol **Participante**.
3. Inicia sesión con esa cuenta, busca el taller en el catálogo e inscríbete. El taller debe mostrar cero cupos disponibles.
4. Inicia sesión como administrador para comprobar que el participante aparece en **Ver asistentes**.
5. Vuelve a la cuenta participante y cancela desde **Mis inscripciones**. El taller debe recuperar el cupo.

Para probar la API directamente, abre [Swagger UI](http://localhost:8080/swagger-ui.html). Ejecuta `POST /api/auth/login` con `email` y `password`. Copia el valor de `token` en **Authorize**. Las peticiones autenticadas usan la cabecera `Authorization: Bearer <token>`.

## Rutas principales

| Método y ruta | Acceso |
|---|---|
| `POST /api/auth/login` | Público |
| `GET /api/workshops` y `GET /api/workshops/{id}` | ADMIN y USER |
| `POST /api/users` y `POST /api/workshops` | ADMIN |
| `PUT /api/workshops/{id}` y `PATCH /api/workshops/{id}/status` | ADMIN |
| `GET /api/workshops/{id}/enrollments` | ADMIN |
| `POST /api/workshops/{id}/enroll` y `DELETE /api/workshops/{id}/enroll` | USER |
| `GET /api/enrollments/my` | USER |

El catálogo admite los filtros `status` y `category`. Para el alta de cuentas por API, envía `name`, `email`, `password` y `role` con valor `USER` o `ADMIN`.

## Pruebas automatizadas

Ejecuta `.\gradlew.bat test` en Windows o `bash gradlew test` en Linux o macOS. Las pruebas usan H2 en memoria y cubren JWT, permisos, validaciones, CORS, OpenAPI y la concurrencia por el último cupo.

## Ramas del equipo

| Cuenta de GitHub | Rama |
|---|---|
| Zenda0610 | `David` |
| CastroMariaJ | `Maria` |
| GabrielaRincon06 | `Gaby` |
| johanserrano200613 | `johan` |

## Reglas de inscripción

Las inscripciones y cancelaciones se cierran al llegar la hora de inicio del taller. Cancelar libera el cupo y conserva la inscripción en el historial personal. El listado de asistentes incluye únicamente inscripciones activas. Los estados CANCELADO y FINALIZADO son terminales.
