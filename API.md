# UFS API - guía para el equipo

Todas las rutas empiezan con `/api` y se llaman a **`http://localhost:10000`** (el gateway). Las respuestas son JSON.

## Autenticación y roles

Registro y login son de la propia API (ya no se usa Supabase). Para las rutas privadas se envía el token en cada petición:

```
Authorization: Bearer <accessToken>
```

| Método | Ruta | Body | Qué hace |
|---|---|---|---|
| POST | `/api/auth/register` | `{ "email", "password", "nickname" }` | Crea la cuenta (rol `USER`) y devuelve la sesión. `nickname` es opcional; `password` de 8 a 72 caracteres |
| POST | `/api/auth/login` | `{ "email", "password" }` | Devuelve la sesión |
| POST | `/api/auth/refresh` | `{ "refreshToken" }` | Renueva la sesión. El refresh token **sirve una sola vez**: guarda el nuevo |
| POST | `/api/auth/logout` | `{ "refreshToken" }` | Invalida el refresh token |

Respuesta de register / login / refresh:

```json
{
  "accessToken": "eyJ...",
  "refreshToken": "x8Qp...",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "user": { "id": "uuid", "email": "a@a.com", "nickname": "a", "role": "USER" }
}
```

`expiresIn` son los segundos que dura el `accessToken` (30 min). Renueva un poco antes de que venza, o cuando una ruta responda 401.
El rol viaja dentro del token: si se cambia el rol de alguien, se aplica cuando renueve la sesión o vuelva a iniciar sesión.

| Rol | Puede |
|---|---|
| `USER` | Comprar: carrito, compras propias |
| `SHIPPER` | Todo lo de `USER` + ver y despachar pedidos |
| `ADMIN` | Todo lo de `SHIPPER` + manejar figuras, quitar pedidos de la cola y dar o quitar el rol `SHIPPER` |

Cada rol incluye lo de los anteriores. **Solo existe un admin**: el que se crea al arrancar con los datos del `.env` (`admin@ufs.local` / `admin12345` por defecto). Quien se registra siempre es `USER`, y el admin puede convertirlo en `SHIPPER`.

## Rutas

| Método | Ruta | Quién | Qué hace |
|---|---|---|---|
| GET | `/api/figures` | público | Lista figuras (sin las `DELETED`). Filtros opcionales: `?brand=FIGMA&state=PRE_SALE&q=texto` |
| GET | `/api/figures/featured` | público | Solo las figuras destacadas (sin las `DELETED`) |
| GET | `/api/figures/{id}` | público | Detalle de una figura |
| GET | `/api/tags` | público | Todos los tags que existen (lista de textos) |
| POST | `/api/figures` | ADMIN | Crea una figura |
| PUT | `/api/figures/{id}` | ADMIN | Edita una figura (se envía completa) |
| DELETE | `/api/figures/{id}` | ADMIN | Quita una figura (la pasa a `DELETED`) |
| GET | `/api/me` | logueado | Datos del usuario (`id`, `email`, `nickname`, `role`) |
| PUT | `/api/me` | logueado | Cambia el nickname `{ "nickname": "..." }` |
| GET | `/api/admin/users` | ADMIN | Lista los usuarios |
| PUT | `/api/admin/users/{id}/role` | ADMIN | Pone a un usuario como `SHIPPER` o lo devuelve a `USER`: `{ "role": "SHIPPER" }`. No se puede otorgar `ADMIN` ni cambiar el rol del admin (409) |
| GET | `/api/cart` | logueado | Carrito con subtotales y total |
| POST | `/api/cart/items` | logueado | Agrega al carrito `{ "figureId": 1, "units": 2 }` (suma si ya estaba) |
| PUT | `/api/cart/items/{figureId}` | logueado | Fija la cantidad `{ "units": 3 }` |
| DELETE | `/api/cart/items/{figureId}` | logueado | Saca una figura del carrito |
| DELETE | `/api/cart` | logueado | Vacía el carrito |
| POST | `/api/purchases` | logueado | **Compra todo el carrito** (el body son los datos de envío) |
| GET | `/api/purchases` | logueado | Mis compras |
| GET | `/api/purchases/{id}` | logueado | Una de mis compras |
| GET | `/api/admin/purchases` | SHIPPER | Todas las compras. `?pending=true` solo las que tienen ítems por enviar, `?pending=false` solo las completas |
| PATCH | `/api/admin/purchases/{purchaseId}/items/{figureId}/sent` | SHIPPER | Marca un ítem como enviado |
| PATCH | `/api/admin/purchases/{purchaseId}/tracking` | SHIPPER | Guarda el código de seguimiento `{ "trackingCode": "..." }` |
| DELETE | `/api/admin/purchases/{purchaseId}` | ADMIN | Quita una compra de la cola (solo si no tiene ítems enviados) |

## Ejemplos de body

Figura (POST / PUT):

```json
{
  "name": "Hatsune Miku",
  "brand": "POPUP_PARADE",
  "price": 29990,
  "state": "AVAILABLE",
  "tags": ["vocaloid", "Miku"],
  "units": 10,
  "imageUrl": "https://...",
  "description": "Texto largo",
  "featured": true,
  "discountPercent": 15
}
```

`featured` (por defecto `false`) marca la figura como destacada. `discountPercent` es un **porcentaje** de 0 a 100 (por defecto `0`).

Los tags se guardan en minúsculas. Los que todavía no existen se crean solos.

Comprar (POST /api/purchases):

```json
{
  "recipientName": "Nombre Apellido",
  "phone": "+56912345678",
  "region": "Región Metropolitana",
  "comuna": "Santiago",
  "street": "Av. Ejemplo",
  "streetNumber": "123",
  "apartment": "Depto 45",
  "reference": "Portón negro"
}
```

`apartment` y `reference` son opcionales.

## Valores permitidos

- `brand`: `POPUP_PARADE`, `NENDROID`, `FIGMA`, `SCALE_FIGURE`
- `state`: `AVAILABLE`, `UNAVAILABLE`, `ON_PRODUCTION`, `PRE_SALE`, `ON_SALE`, `DELETED`
- `role`: `USER`, `SHIPPER`, `ADMIN`

## Reglas

- Se puede agregar al carrito y comprar una figura en `AVAILABLE`, `ON_SALE` o `PRE_SALE`. `UNAVAILABLE`, `ON_PRODUCTION` y `DELETED` no.
- En `AVAILABLE` y `ON_SALE` la cantidad no puede superar el stock (`units`). En `PRE_SALE` no se revisa ni se descuenta stock.
- Al comprar se descuenta el stock; si llega a 0, la figura pasa a `UNAVAILABLE`. El carrito queda vacío.
- El total y los precios los calcula siempre el servidor. Cada ítem de la compra guarda el precio del momento (`unitPrice`).
- Cada ítem de una compra tiene su propio `sent`. Una compra está `completed` cuando todos sus ítems están enviados.
- Un ítem de una figura en `PRE_SALE` no se puede marcar como enviado hasta que la figura salga de preventa.
- `discountPercent` solo cuenta cuando la figura está en `ON_SALE`: en cualquier otro estado la API devuelve `0`. La API **no calcula el precio con descuento** (`price` es siempre el precio normal); eso lo hace el frontend.
- Quitar una figura no borra la fila: la pasa a `DELETED`, desaparece del listado público y de los carritos. Un ADMIN puede verlas con `?state=DELETED`.
- Quitar una compra de la cola no devuelve el stock; si hace falta, se corrige editando la figura.
- Las compras guardan solo el id del usuario. `userNickname` se pide siempre al servicio de usuarios, así que es el nickname actual (si ese servicio no responde, sale `(usuario no disponible)`).

## Errores

Formato: `{ "status": 409, "message": "Solo quedan 2 unidades de 'Hatsune Miku'" }`

- 400: datos inválidos o carrito vacío
- 401: falta el token, es inválido o venció (o credenciales incorrectas en el login)
- 403: no tienes el rol necesario
- 404: no existe
- 409: no se puede por stock, estado o correo ya registrado
- 503: un microservicio no respondió (por ejemplo, el catálogo)
