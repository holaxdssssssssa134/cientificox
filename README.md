# Evento Científico 3.0 (NeoForge 1.20.1)

Todo el mod en una sola `.jar`: el Científico malo (el Científico), la **Científica Desertora**, el cielo, la votación y las misiones.

## Comandos (OP nivel 2)

| Comando | Qué hace |
|---|---|
| `/evento cielo iniciar` · `/evento cielo fin` | Cielo verde corrupto, **sin animación** (el fin es un fundido de ~4 s) |
| `/evento cielo <verde\|azul\|guerra> [iniciar\|fin]` | Solo el cielo: verde, azul, o **mitad y mitad peleando** (el lado verde lanza rayos 3D) |
| `/evento cientifico holograma bienvenida` | El científico malo asomando por una grieta de la pantalla (versión original) |
| `/evento cientifico rompercielo` · `… rompercielo fin` | **El Científico rompe el cielo con las manos**, truenos, laboratorio detrás, y le habla a Compound 079 (voz de la grieta) |
| `/evento cientifica desertora` · `… desertora fin` | La **Desertora**: cielo azul → jugadores inmóviles → cúpula 30×30 → abre un corazón con las manos → habla (+flashback) |
| `/evento votacion` · `/evento votacion fin` | Cielo azul/verde peleando + botones **"Elige el futuro"** |
| `/evento zombies fuertes\|normales` | +67 % de daño de zombies (también se activa solo con *rompercielo*) |
| `/evento cientifico detener` | Corta cualquier escena en curso |

Para jugadores (sin OP): `/mision lista|estado|abandonar|aceptar <id>`, `/votar`. Admin: `/mision dar <jugadores> <id>`.

## Cómo funciona cada evento

**Rompercielo.** El cielo se vuelve el vórtice verde, hay truenos y la cámara tiembla. Aparece una grieta **en el cielo del mundo** (no en el HUD) donde se ve un laboratorio siniestro y, al fondo, el científico: la grieta es **exactamente la forma que dejan sus manos al separarse** y se queda abierta mientras habla. Al final dice *"…los zombies quitan un 67 % más de daño"* y el servidor lo aplica en ese momento (con mensaje rojo en el chat).

**Desertora.** En las coordenadas de quien lanza el comando: (1) el cielo cambia a azul (todos lo ven); (2) a los 6 s los jugadores **dentro de 15 bloques** quedan inmóviles (Lentitud 255 + salto negativo + fatiga + resistencia total) y se **eliminan los mobs hostiles** de la zona (se repite cada 0,5 s); (3) se levanta una cúpula de cristal hexagonal de abajo hacia arriba; (4) dentro aparece un laboratorio luminoso y ella **abre un corazón con las manos**; (5) habla con subtítulos azules. **Solo quien está dentro la ve y la oye.** A los 7,6 s de su voz sale el **flashback** de tu imagen (3 s, sepia, con zoom lento, parpadeo de proyector, barras de película y sonido de recuerdo). Al terminar el corazón se cierra, la cúpula se disuelve y todos se liberan.

**Votación.** El cielo se azulea, el lado derecho se vuelve verde con rayos y, tras ~9 s, se abre la pantalla *Elige el futuro* con dos botones (caras 3D reales: el científico con la jeringa en rojo/verde; la Desertora en azul). Al elegir: aparece su frase (el Científico, en rojo: *"Después de tanto al fin eliges el camino correcto"* / azul: *"Ayúdame a acabar con el bucle…"*) y a los 4 s el chat ofrece sus misiones con botones **[ACEPTAR]** clicables.

## Misiones (sin voz; chat rojo = Compound, azul = Desertora)

Contador y reloj arriba de la pantalla. Un solo encargo activo por jugador; se guarda aunque te desconectes o mueras.

| Rojo (si fallas pierdes corazones **para siempre**) | |
|---|---|
| `malo_cosecha` | Mata 100 zombies en 1 h → fallo −2 ♥ |
| `malo_sin_piedad` | Mata 40 hostiles en 45 min → −1 ♥ |
| `malo_infeccion` | Mata 20 aldeanos zombi en 50 min → −2 ♥ |
| `malo_insomnio` | Sobrevive 40 min sin dormir ni morir → −2 ♥ |
| `malo_marcha` | Recorre 1500 bloques en 30 min → −1 ♥ |

| Azul (si cumples ganas corazones **para siempre**) | |
|---|---|
| `buena_cura` | Cura 15 aldeanos zombi en 2 h → **+4 ♥** ("te protegeré la mente de él") |
| `buena_refugio` | Cura 5 aldeanos zombi en 45 min → +1 ♥ |
| `buena_guardian` | Mata 60 zombies en 1 h → +2 ♥ |
| `buena_paz` | Sobrevive 30 min sin matar aldeanos → +1 ♥ |
| `buena_camino` | Recorre 1000 bloques en 40 min → +2 ♥ |

Límites: se puede ganar hasta +10 ♥ y perder hasta −8 ♥ en total. Se editan en `Misiones.java` (lista `TODAS`).

## Compilar

> **Si el build dice que el .jar sale incompleto / el juego no detecta el mod:** algunos entornos descartan archivos al copiar el proyecto (se han visto perder `.png`, `mods.toml`, `.mcmeta` e incluso `sounds.json`). Desde la v3.4 **todos** los recursos viajan tambien como texto en `src/main/recursos-embebidos/recursos_*.json`; el build recrea los que falten (`[cientifico] Faltaban N archivos ... restaurados automaticamente`) y verifica que el `.jar` tenga **cada uno** de los 46 recursos. Copia el proyecto COMPLETO, incluida esa carpeta. Si cambias cualquier recurso, ejecuta `python3 tools/empaquetar_recursos.py`.

Java 17+ (Gradle baja el JDK solo) e internet la primera vez:

```bash
./gradlew build          # Windows: gradlew.bat build
```

Sale en `build/libs/cientifico-3.0.0.jar`. Va en `mods/` del **servidor y de cada jugador**. El build usa ModDevGradle con `neo_version=47.1.106` (en `gradle.properties`; si no resolviera, pon otra 47.1.x).

## Qué NO está probado / límites honestos

- Este código **no se pudo ejecutar dentro de Minecraft** donde fue escrito: se compiló contra stubs de la API y los modelos se verificaron con un renderizador de prueba (`docs/previa_*.png`). El primer `gradlew build` y `runClient` en tu PC son la prueba real; si algo falla, mándame el log.
- La frase de cada botón de votación sale **como texto** (sin audio): solo tengo las dos voces que me diste (grieta y Desertora).
- La cúpula es **visual**; lo que impide moverse son los efectos de poción. Los jugadores inmóviles pueden mirar, hablar y abrir el inventario.
- El cielo (`/evento cielo`) y la votación son del **cliente**: cada jugador lo ve en su pantalla; quien entra después recibe el cielo activo.
- **Compound 079 es un jugador**: el villano se llama **Científico** y es quien le habla. Los mensajes rojos salen como `[Científico a Compound 079]` (se cambia en `Chat.java`).
- En los subtítulos de la Desertora se lee **"Voz azul"** hasta que dice "me presento" (28,9 s de su voz); desde ahí pasa a **"Científica Desertora"** (parámetro `revelaNombre` de su `Dialogo`).
- El volumen del fondo (drone, latidos, ambiente…) se baja a la mitad y otro 45 % extra mientras alguien habla: constantes `FONDO` y `BAJAR_EN_DIALOGO` en `EventoCliente.java`.

## Lore extra que agregué

La Desertora es "la voz azul" que menciona el villano: por eso el rompercielo la nombra y la votación enfrenta sus dos tonos. En el flashback ella está *en la imagen* que le muestra a Aurora y Moon, y las misiones azules hablan de "proteger la mente" del científico (el +4 ♥ de `buena_cura`), mientras las rojas castigan "el control del cuerpo". Si quieres más, el sitio natural es `Dialogos.java` (otro `Dialogo` + subtítulos).

## Regenerar assets (opcional; `python3`, `numpy`, `pillow`, `scipy`, `ffmpeg`)

| Script | Genera |
|---|---|
| `tools/pintar.py` | Científico malo (modelo en `modelo_def.py`) |
| `tools/pintar_cientifica.py` | Desertora (`modelo_cientifica.py`) |
| `tools/pintar_lab.py` | Laboratorio 3D, variante mala y buena (`modelo_lab.py`) |
| `tools/generar_cielo.py`, `generar_cielo_azul.py` | Vórtices verde y azul + patrón de la cúpula |
| `tools/generar_flashback.py` | Tono sepia de tu imagen (`fuentes/flashback_original.png`) |
| `tools/generar_botones.py` | Botones de la votación |
| `tools/generar_sonidos2.py` | **Todos** los sonidos, voces procesadas y envolventes de la boca |
| `tools/alinear.py <voz.mp3>` | Reparte subtítulos sobre las pausas de un audio nuevo |

Animaciones: `client/modelo/CriaturaRig.java` (villano), `CientificaRig.java` (Desertora), `LabRig.java`.
