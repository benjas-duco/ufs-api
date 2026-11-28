# UFS - microservicios con Docker

Todo corre local con Docker: base de datos, 3 microservicios y una puerta de entrada (gateway).
Las rutas de la API son las mismas de siempre; la página solo habla con `http://localhost:10000`.

```
Página / Postman ──► gateway (nginx) :10000
                       ├─ /api/auth, /api/me, /api/admin/users ─────────► users-service   :8081 ─► users_db
                       ├─ /api/figures, /api/tags ──────────────────────► catalog-service :8082 ─► catalog_db
                       └─ /api/cart, /api/purchases, /api/admin/purchases ► orders-service :8083 ─► orders_db
orders-service ──(rutas /internal, solo red de Docker)──► catalog-service y users-service
postgres: un solo contenedor con las 3 bases de datos
```

## Cómo ejecutarlo

1. Abre **Docker Desktop** y espera a que diga que está corriendo.
2. En esta carpeta (donde está `docker-compose.yml`):
   ```
   docker compose up --build
   ```
   La primera vez tarda varios minutos (descarga e instala dependencias de Maven). Las siguientes son rápidas.
3. Cuando los logs muestren `Started ...Application` de los tres servicios, abre http://localhost:10000 y debe decir `UFS gateway OK`.

Otros comandos:
- Dejarlo corriendo en segundo plano: `docker compose up --build -d`
- Ver logs de un servicio: `docker compose logs -f orders-service`
- Detener: `docker compose down`
- Detener y **borrar la base de datos** (empezar de cero): `docker compose down -v`
- Después de cambiar el `.env`: `docker compose up -d --force-recreate`

Para mirar la base de datos con DBeaver o pgAdmin: host `localhost`, puerto `5433`, usuario y contraseña del `.env` (bases `users_db`, `catalog_db`, `orders_db`).

## Usuario admin inicial

Es el **único admin**. Se crea solo al arrancar con los datos del `.env` (`ADMIN_EMAIL` / `ADMIN_PASSWORD`, por defecto `admin@ufs.local` / `admin12345`) si todavía no hay ninguno.
El admin puede dar el rol de despachador a otros: `PUT /api/admin/users/{id}/role` con `{ "role": "SHIPPER" }` (ver `API.md`). Quien se registra es siempre `USER`.

## Probarlo (PowerShell)

```powershell
$base = "http://localhost:10000"

# Registro de un cliente (devuelve accessToken y refreshToken)
Invoke-RestMethod -Method Post -Uri "$base/api/auth/register" -ContentType "application/json" `
  -Body '{"email":"cliente@correo.com","password":"clave12345","nickname":"cliente"}'

# Login como admin
$login = Invoke-RestMethod -Method Post -Uri "$base/api/auth/login" -ContentType "application/json" `
  -Body '{"email":"admin@ufs.local","password":"admin12345"}'
$h = @{ Authorization = "Bearer $($login.accessToken)" }

# Crear una figura (solo admin)
Invoke-RestMethod -Method Post -Uri "$base/api/figures" -Headers $h -ContentType "application/json" `
  -Body '{"name":"Hatsune Miku","brand":"POPUP_PARADE","price":29990,"state":"AVAILABLE","tags":["vocaloid"],"units":10,"imageUrl":"https://example.com/miku.png","description":"Prueba"}'

# Listar figuras (público)
Invoke-RestMethod "$base/api/figures"
```

## Cómo funciona por dentro

- **Login propio**: `users-service` guarda los usuarios (contraseñas con BCrypt) y entrega un `accessToken` (JWT, dura 30 min) y un `refreshToken` (14 días, de un solo uso). Los otros servicios validan el token con la misma clave (`JWT_SECRET`).
- **El rol viaja dentro del token**. Si cambias el rol de alguien, se aplica cuando esa persona renueve su sesión (`/api/auth/refresh`) o vuelva a iniciar sesión, no al instante.
- **Una base de datos por servicio**: orders guarda solo el `figureId` y el precio al comprar, y el `userId` del comprador; los datos de la figura se piden al catálogo y el nickname actual, a usuarios.
- **Comprar**: `orders-service` le pide al catálogo reservar el stock (todo o nada) y luego guarda la compra. Si guardar falla, le devuelve el stock.
- Las rutas `/internal/...` del catálogo solo se pueden llamar entre contenedores: el gateway no las publica.
- Las clases repetidas entre servicios (`Roles`, `SecurityConfig`, `States`, `Brands`...) están copiadas a propósito, para que cada servicio sea independiente.

## Antes de publicarlo en algún lado

Cambia `JWT_SECRET`, `DB_PASSWORD` y `ADMIN_PASSWORD` en el `.env`. El `.env` no se sube a GitHub (está en `.gitignore`); `.env.example` sí.
