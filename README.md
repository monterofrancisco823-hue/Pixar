# Omniverso Infinito (Fabric 1.20.1, cliente y servidor)

Mod de universos animados **originales**, inspirado en géneros (juguetes, carreras, emociones, océano, robots...).
No contiene personajes, nombres, arte ni música de Pixar ni está afiliado a Pixar/Disney.

**Descarga:** [releases/omniverso-infinito-1.0.0.jar](https://github.com/monterofrancisco823-hue/Pixar/raw/main/releases/omniverso-infinito-1.0.0.jar)

## Instalar
1. Instala Fabric Loader (0.14.21 o superior) para Minecraft 1.20.1, con Java 17 o superior.
2. Copia en `mods/` este `.jar` y [Fabric API](https://modrinth.com/mod/fabric-api) para 1.20.1.
3. Crea un **mundo nuevo** de tipo "Default". Los mundos ya existentes no cambian de regiones.
   En servidor, el mismo par de `.jar` en `mods/` y `level-type=minecraft:normal`.

## Qué incluye
- 15 mundos x 10 regiones = 150 biomas en un mapa infinito, con suelo, colores y música propios.
- 105 habitantes (7 roles por mundo): guías, mercaderes, constructores, guardianes, exploradores, habitantes y villanos.
  Charlan, pelean entre facciones y los constructores levantan refugios.
- 150 estructuras (10 formas x 15 paletas) con cofres.
- 15 armas, 15 comidas, 15 reliquias, 15 emblemas de poder, 30 bloques y 4 karts.
- Misiones, 15 fragmentos de historia, eventos, crisis con jefe y 4 finales.
- Las criaturas vanilla se sustituyen (excepto Dragón, Wither y las que tengan nombre).

## Cómo se juega
- Clic derecho en un **Guía**: pedir o entregar misión. 3 misiones de un mundo dan su fragmento.
- Clic derecho en un **Mercader** con fichas en la mano: comida, arma o poder.
- **Códice** (papel + ficha): tu progreso. **Kart** (tinte, 3 hierros, 2 fichas): clic para subir, W/S y ratón;
  agáchate y golpéalo para recogerlo.
- `/omniverso estado`, `/omniverso localizar <mundo>`, `/omniverso final <nombre>`; con permisos: `viajar <mundo>`, `crisis`.
- Ajustes en `config/omniverso.properties`.

## Límites de esta versión
- El terreno base, la piedra, los minerales, los ítems de crafteo, las estructuras vanilla y varios sonidos
  siguen siendo de Minecraft: no es "0 vanilla".
- Los modelos son de cubos (7 siluetas) y las texturas son generadas y sencillas.
- La IA es básica y los diálogos son frases fijas.
- Probado: compilación y arranque en servidor dedicado, generación, sustitución de criaturas y estructuras.
  **Sin probar:** el cliente gráfico (modelos, texturas, manejo del kart) ni las misiones con un jugador real.

## Compilar
    ./gradlew build
Para regenerar datos, texturas y música (tras un primer build):

    uv run --with numpy --with soundfile tools/generate.py ~/.gradle/caches/fabric-loom/1.20.1/minecraft-extracted_server.jar

hola
