# Bonth Launcher 0.2.0

## Sacar el .exe (GitHub, gratis)
1. Crea un repositorio y sube TODO el contenido de esta carpeta, incluida `.github`.
2. Pestaña Actions: espera a que "build" termine en verde.
3. Descarga `BonthLauncher-Windows` y ejecuta `BonthLauncherSetup.exe`.
Si Actions sale en rojo, copia el error y lo corregimos (el mod de Java no se pudo compilar donde se escribió).

## Lo nuevo
- **Interfaz estilo Lunar**: barra superior "Bonth Launcher", menú lateral, Inicio, Versiones (cuadrícula con loaders y perfiles), Mods, Cosméticos, Emotes, Amigos, Ajustes.
- **Sin anuncios**: en Inicio, "Novedades" empieza vacío. Con "+ Añadir" pones tus propios banners (título, imagen, enlace).
- **Fondo**: `launcher/ui/background.jpg` (launcher) y `mod/src/main/resources/assets/bonthclient/textures/gui/background.png` (juego). Cambia esos archivos por tu imagen.
- **Pantalla de carga** con logo, barra y música (launcher y juego). La música es `launcher/ui/menu.ogg` y `.../music/menu.wav`; el volumen está en Ajustes > Apariencia.
- **Cuentas**: "Agregar cuenta" arriba a la derecha, en Ajustes, y dentro del juego (menú principal > Cuentas). El login se abre en la ventana del launcher.
- **Amigos**: lista de amigos por nombre de Minecraft, en el launcher y en el juego.
- **Cosméticos 3D** (35) con vista previa que gira y **10 emotes**, siempre disponibles (sin necesidad de cuenta). Los emotes que marques (máx. 8) salen en la rueda de emotes dentro del juego (tecla B).
- **Los tuyos**: en Cosméticos, "+ Subir modelo (.bbmodel)" (grupos que empiecen por Head, Body, RightArm, LeftArm, RightLeg o LeftLeg) y se ven en 3D en el launcher. En Emotes, "+ Importar emote (.json)": copia un emote de `launcher/ui/emotes-data.js` como ejemplo (name, item, dur, loop, parts). "Abrir carpeta" abre donde se guardan.
- **Vanilla y Fabric cargan el Bonth Mod** (en Vanilla se usa Fabric por debajo, con carpeta de juego propia). En Versiones puedes activar o desactivar el Bonth Mod por versión.
- **Versiones agrupadas** (26.x, 1.21.x, 1.20.x…) con selector de versión; en Mods eliges para qué versión instalas.
- **Idiomas**: es, en, pt, fr, de (Ajustes > Apariencia). La música de la pantalla de carga viene apagada.
- **Vista previa con tu skin** de la cuenta activa (cosméticos y emotes).
- **Mod (solo en las versiones con jar)**: menú principal de Bonth, ventana "Bonth Launcher", menú de mods con **Shift derecho** (perfiles, filtros, buscador, OPTIONS por mod, ajustes, waypoints) y **EDITAR HUD** para mover/redimensionar. 35 mods; ya no aparecen mods bloqueados.

## Amigos en línea (opcional)
Sin servidor, la lista funciona pero no muestra quién está conectado. Para el estado en línea:
`server/presence.js` (sin dependencias, `node presence.js`). Súbelo a un hosting (Render, Railway...) y pon su URL en `launcher/server-url.js` (ver abajo).

## Cosméticos y emotes: los dibuja el Bonth Mod (sin Figura ni otros mods)
- El launcher ya no instala Figura ni mods de optimización. Lo único extra que baja es Fabric API, que el Bonth Mod necesita para funcionar.
- Dentro del juego: los cosméticos se pegan a tu cuerpo, el aura son partículas y **B** abre la rueda de emotes (se cortan al agacharte o caminar).
- **Que otros usuarios de Bonth te vean:** necesitan el mismo servidor. Sube `server/presence.js` (instrucciones arriba), pon su URL en `launcher/server-url.js` antes de compilar. Al jugar se publica tu look; quien juegue con Bonth Client y esté cerca verá tus cosméticos y emotes. La identidad se verifica con Mojang (ver abajo).

## En todas las versiones
Funcionan en TODAS las versiones (lo hace el launcher): pantalla de carga, cuentas, amigos, perfiles, mods de Modrinth y el título "Bonth Launcher <versión>" en la ventana del juego (Windows).

## Límites
- Solo en 1.21.1 Fabric (por ahora): el menú principal propio, el menú de Shift derecho, los 35 mods, **y ahora también los cosméticos y emotes dentro del juego**. Son código compilado contra cada versión de Minecraft, hay que construir una versión del mod por cada una.
- Los cosméticos, los emotes y la sincronización con otros jugadores no se pudieron probar: hay que verlos en el juego. Los modelos propios se dibujan como cajas de color gris (los colores/texturas de Blockbench no se leen).


## Servidor seguro (amigos, cosmeticos y emotes compartidos)
- Tu identidad se verifica con Mojang: nadie puede hacerse pasar por otro jugador.
- Solo el **owner** puede publicar modelos (.bbmodel) y emotes nuevos; los demas solo eligen lo que ya existe.
- La direccion del servidor va **dentro del launcher**: edita `launcher/server-url.js` (ej. `module.exports = 'https://tu-servidor.onrender.com';`) ANTES de compilar. Los jugadores no la ven.
- Sube la carpeta `server/` a un hosting con Node 18+ (Render, Railway...) y arrancalo con `node presence.js`. Variables: `OWNERS=TuNombreDeMinecraft` (varios separados por coma), `DATA_FILE` (opcional).
- El servidor necesita salida a internet hacia sessionserver.mojang.com.
- Si cambias los cosmeticos/emotes incluidos: `node launcher/export-builtin.js` para regenerar `server/builtin.json`.
- Hostings gratis pueden borrar `data.json`; no pasa nada: tu launcher (owner) vuelve a publicar tu catalogo cada vez que abres el juego.
- Sin `server-url.js` configurado todo funciona igual, pero sin amigos en linea ni cosmeticos de otros.

## Mod en varias versiones
- GitHub Actions compila un jar por version (`.github/workflows/build.yml`, lista `matrix.include`): 1.20.1, 1.20.4, 1.20.6, 1.21, 1.21.1, 1.21.3, 1.21.4, 1.21.9, 1.21.10 y 1.21.11. El codigo comun esta en `mod/src/main`; lo que cambia entre versiones esta en `mod/src/compat/<era>` (a0 = 1.20.1, a1 = 1.20.4, a2 = 1.20.6-1.21.1, b = 1.21.3-1.21.4, c = 1.21.9-1.21.11). Las que fallen al compilar no generan jar: el .exe se arma igual y esas versiones corren sin el mod.
- El launcher instala solo el jar de la version que juegas (con Fabric). Si no hay jar para esa version, esa version corre sin el mod (solo cuentas, amigos y perfiles).
- Para agregar una version: ponla en `matrix.include` con su era. Mappings y Fabric API se buscan solos. Si el build falla en esa version, el error de GitHub dice que linea cambio en Minecraft.
- Sin probar: nunca se ha compilado aqui, puede haber errores en alguna version.

## Novedades, banners y cosmeticos por jugador (desde GitHub)
Nadie edita nada dentro del launcher: todo sale de `content/content.json` del repositorio (la URL esta en `launcher/content-url.js`).
- **Novedades / banners:** en `news` pon `title`, `text`, `link` (https) e `image` (URL https://raw.githubusercontent.com/... de una imagen que subas al repo).
- **Cosmeticos para jugadores concretos:** `node tools/add-cosmetic.js modelo.bbmodel hat "Nombre" Jugador1,Jugador2` (o `*` para todos). Sube el `content.json` y listo.
  Categorias: hat, face, back, cape, gloves, shoes. Los gratis de siempre vienen dentro del launcher y los ve cualquier cuenta.
- **Emotes especiales:** en `emotes` con `players` igual que arriba (mismo formato que los emotes .json de antes).
Cada cuenta solo ve lo que le asignaste, y al cambiar de cuenta el launcher lo recarga sin cerrarse.

## Cambios recientes
- Mod: pestañas COSMETICS y EMOTES en el menú (Shift derecho), rueda de emotes (B) con tu skin y free look al emotear, Crosshair con estilos y ejemplos, Zoom suave, cuenta con cabeza en el menú principal.
- Launcher: sin amigos ni estrellas, idiomas es/en/pt, saludo por hora, RAM según tu PC, cosméticos y novedades desde GitHub (carpeta `content/`), boost de FPS automático (Sodium, Lithium...), GUI scale 2 y sin VSync la primera vez.

## Publicar el servidor en 3 pasos (necesario para ver cosmeticos, emotes y la B de otros)
1. En render.com: New > Blueprint > elige tu repo de GitHub (usa `render.yaml`). Cambia `OWNERS` por tu nombre de Minecraft.
2. Copia la URL que te da (ej. `https://bonth-server.onrender.com`) y ponla en `launcher/server-url.js`: `module.exports = 'https://bonth-server.onrender.com';`
3. Sube el cambio a GitHub y compila el launcher de nuevo. Todos los que usen esa version se veran entre si. (En el plan gratis el servidor se duerme tras 15 min sin uso: la primera peticion tarda ~30 s.)
