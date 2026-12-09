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
