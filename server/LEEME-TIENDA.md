# Tienda y Bonth Coins

Todo se maneja desde un **Gist privado** de GitHub. El launcher no puede crear monedas ni códigos.
Si cambias algo, los jugadores lo ven en 1 minuto, o al reiniciar el launcher. No hace falta sacar una actualización.

## Configurar una vez (5 minutos)
1. Entra a https://gist.github.com y crea un **secret gist** con dos archivos:
   - `admin.json`: copia el contenido de `admin.example.json`.
   - `state.json`: escribe solo `{}`.
2. Copia el **ID del Gist**: es lo último de la URL, por ejemplo `https://gist.github.com/Juanitxx/`**`a1b2c3...`**.
3. Crea un token en https://github.com/settings/tokens?type=beta (Fine-grained token):
   - En **Account permissions** pon **Gists = Read and write**.
   - Copia el token.
4. En Render abre `bonth-server`, ve a **Environment** y agrega:
   - `GIST_ID` = el ID del paso 2.
   - `GITHUB_TOKEN` = el token del paso 3.
5. Guarda. Render reinicia el servidor y ya funciona.

## Dar Bonth Coins
Edita `admin.json` en tu Gist. En `coins` va el **total** que le has dado a cada jugador:
```json
"coins": { "Juanito": 1300, "Pepe": 600 }
```
Para darle 500 más a Juanito, cambia 1300 a 1800. Lo que gasta se resta solo.

## Crear códigos
```json
"codes": { "NAVIDAD500": { "items": [], "emotes": [], "coins": 500, "max": 50 } }
```
- `max` es cuántas personas lo pueden usar. 0 = sin límite.
- Un código puede dar cosméticos, emotes, monedas o todo junto.

## Regalar un cosmético directo, sin código
```json
"grants": { "Juanito": { "items": ["capa-rosa"], "emotes": ["jamal"] } }
```

## Cambiar precios, packs o lo destacado
Edita `server/store.json` en el repositorio y súbelo con GitHub Desktop. Render se actualiza solo.

No edites `state.json`. Ahí el servidor guarda las compras y los códigos usados.

## Ver cuántas monedas tiene cada jugador
En tu Gist aparece solo un archivo **`balances.json`**. Lo escribe el servidor cada vez que alguien compra, usa un código o entra.
Por cada jugador dice:
- `tiene`: lo que tiene ahora.
- `dadas`: lo que le diste en `admin.json`.
- `deCodigos`: lo que ganó con códigos.
- `gastadas`: lo que gastó.

Es solo para ver. Si lo editas, no cambia nada y se sobrescribe. Para dar monedas sigue usando `admin.json` → `coins`.

## Dar Bonth+
En `admin.json` agrega (o edita) la sección `plus`:
```json
"plus": {
  "Juanito": "permanente",
  "Pepe": { "meses": 1 },
  "Ana": { "dias": 15 },
  "Luis": "2027-01-12",
  "Maria": { "desde": "2026-12-12", "hasta": "2027-03-12" }
}
```
- `"permanente"`: para siempre.
- `{ "meses": N }` o `{ "dias": N }`: ese tiempo, contado desde que el servidor lo lee (en 1 minuto). Se quita solo al terminar.
- `"AAAA-MM-DD"`: hasta ese día. Se quita solo.
- Para quitarlo antes, borra su línea.
- Para renovar un mes a alguien, cambia su fecha o pon `{ "desde": "fecha de inicio", "hasta": "nueva fecha" }`.

Con Bonth+ el jugador tiene:
- el `+` de color al lado de la B, que cambia cada mes hasta los 12 meses,
- 15% menos en todo lo que compra,
- 16 espacios en la rueda de emotes,
- un cosmético gratis cada 2 semanas (lista `plus.biweekly` en `store.json`),
- los cosméticos de `plus.exclusive` en `store.json`.

El rol de Discord se lo das tú a mano.
