# Práctica · Pokédex con Spinner, Material Design 3 y Material You (Java)

> **Asignatura:** Diseño y Desarrollo de Interfaces Móviles · **Carrera:** Ingeniería en Sistemas Computacionales
> **Institución:** TESOEM · **Alumno:** Hernandez Sanchez Christopher Oswaldo · **Grupo:** 7S1
> **Base del proyecto:** práctica `P_Spinner_pokedex` del M. en S.C.D. Gustavo Moisés Romero González (https://github.com/mokosoft/P_Spinner_pokedex), sobre la que se implementan **tres propuestas de mejora**.

Aplicación Android de **una sola pantalla**, escrita en **Java** con vistas **XML**, que descarga la lista de Pokémon de **WikiDex** (API de MediaWiki), la muestra en un **Spinner** y abre la ficha del elegido en un **contenedor flotante**. Usa **Material Design 3** y **Material You** (color dinámico) sin colores fijos en los layouts, por lo que se adapta al modo oscuro y a la paleta del sistema.

## Contenido

1. [Objetivos](#1-objetivos)
2. [Fase de investigación](#2-fase-de-investigación)
3. [Arquitectura](#3-arquitectura)
4. [Bocetos (sketches)](#4-bocetos-sketches)
5. [Esquemas estructurales (wireframes)](#5-esquemas-estructurales-wireframes)
6. [Maquetado visual (mockups)](#6-maquetado-visual-mockups)
7. [Prototipo en Android (Java + XML)](#7-prototipo-en-android-java--xml)
8. [Propuestas de mejora implementadas](#8-propuestas-de-mejora-implementadas)
9. [Pruebas](#9-pruebas)
10. [Capturas de la implementación](#10-capturas-de-la-implementación)
11. [Cómo compilar y ejecutar](#11-cómo-compilar-y-ejecutar)
12. [Conclusiones](#12-conclusiones)
13. [Referencias y créditos](#13-referencias-y-créditos)

---

## 1. Objetivos

**General.** Diseñar e implementar una Pokédex móvil que obtenga sus datos en línea, los presente con Material 3 / Material You y mejore la práctica base en interfaz, filtrado y manejo de caché.

**Específicos.**

- Investigar los componentes necesarios (Spinner, adaptadores, Material 3, Material You, API de MediaWiki, hilos de red, caché) y documentar la arquitectura.
- Elaborar bocetos, wireframes y mockups antes de programar.
- Implementar el prototipo en Android Studio (Java + XML) con Material 3 y Material You.
- Resolver **tres propuestas de mejora**: (1) interfaz, (2) filtrado y llenado del Spinner, (3) caché y actualización de los datos del servidor.

---

## 2. Fase de investigación

### 2.1 Spinner = AdapterView + Adapter

Un **Spinner** muestra un solo valor (el elegido) y despliega la lista de opciones al tocarlo. No guarda datos: un **adaptador** convierte cada objeto de una colección en una vista. El adaptador entrega **dos vistas distintas**: `getView()` (elemento elegido, Spinner cerrado) y `getDropDownView()` (cada fila de la lista). Material Components no trae un estilo M3 para `Spinner`, así que su aspecto se construye con un fondo propio que reproduce el campo *Outlined* de Material 3 (contorno `colorOutline` de 1 dp, 2 dp con `colorPrimary` al presionar, esquinas de 4 dp).

### 2.2 Material Design 3 y Material You

| Concepto | Qué es | Dónde se activa en el proyecto |
| --- | --- | --- |
| Material Design 3 | Sistema de diseño de Google: roles de color, tipografía, formas y componentes. En vistas XML se usa la biblioteca `com.google.android.material:material`. | Dependencia en `app/build.gradle.kts`, tema `Theme.Material3.DayNight.NoActionBar` en `themes.xml`, y `AppCompatActivity`. |
| Material You | Personalización de Android 12+ basada en **color dinámico**: el sistema genera una paleta a partir del fondo de pantalla. | `DynamicColors.applyToActivitiesIfAvailable(this)` en `PokedexApp.java`, registrada con `android:name=".PokedexApp"` en el manifiesto. |
| Roles de color | Los componentes usan roles (`?attr/colorPrimary`, `?attr/colorOnSurface`…) y no colores fijos. | Todos los layouts usan `?attr/…`; en Java se leen con `MaterialColors.getColor()`. |

Por eso `minSdk = 31`: el color dinámico requiere Android 12.

### 2.3 WikiDex como fuente de datos

WikiDex funciona con **MediaWiki**, que publica una API en `https://www.wikidex.net/api.php` y responde JSON.

| Petición | Parámetros clave | Resultado |
| --- | --- | --- |
| Lista de Pokémon | `generator=templates&titles=Lista de Pokémon` + `prop=revisions&rvprop=content` | Una sola petición trae el wikitexto de las páginas de cada generación; `WikiDexParser` extrae número, nombre y tipos con expresiones regulares (1025 especies). |
| Ficha | `prop=extracts\|pageimages\|info`, `exintro`, `explaintext`, `pithumbsize=480` | Descripción en texto plano, miniatura y URL del artículo. |
| Imagen | URL devuelta por PageImages | `BitmapFactory.decodeStream()`. |

Los textos de WikiDex están bajo **CC BY-SA 3.0**, por eso el pie de la pantalla muestra la atribución. La API pide un `User-Agent` descriptivo (`PokedexTESOEM/1.0`).

### 2.4 Red, hilos y permisos

Android prohíbe usar la red en el hilo principal (`NetworkOnMainThreadException`). `WikiDexCliente` ejecuta las peticiones en un `ExecutorService` de 2 hilos y devuelve el resultado al hilo principal con un `Handler`. El manifiesto declara los permisos normales `INTERNET` y `ACCESS_NETWORK_STATE`.

### 2.5 Estrategias de caché investigadas

| Estrategia | Descripción | Decisión |
| --- | --- | --- |
| Sin caché | Descargar siempre. | Descartada: lenta, gasta datos y falla sin red. |
| Caché con caducidad (TTL) | Guardar y reutilizar mientras no venza. | **Usada**: 24 h para la lista, 7 días para cada ficha. |
| *Stale-while-revalidate* | Mostrar lo guardado al instante y actualizar en segundo plano si venció. | **Usada** para la lista. |
| Base de datos (Room) | Consultas complejas y relaciones. | Innecesaria para este volumen; se usa JSON en archivos. |
| Caché de imágenes en memoria | `LruCache<String, Bitmap>` limitada a 1/8 de la memoria. | **Usada**. |

---

## 3. Arquitectura

![Arquitectura](docs/img/01_arquitectura.png)

| Clase | Capa | Responsabilidad |
| --- | --- | --- |
| `PokedexApp` | Aplicación | Activa Material You. |
| `MainActivity` | Interfaz (hilo principal) | Une filtros, Spinners, estado de carga y ficha flotante. |
| `PokemonSpinnerAdapter` | Interfaz | Vista cerrada y filas de la lista desplegable. |
| `FiltroPokedex` | Lógica (Java puro) | Filtra por texto/número y por tipo; calcula los tipos disponibles. |
| `Pokemon`, `DetallePokemon` | Modelo | Datos inmutables. |
| `WikiDexCliente` | Datos (hilos de fondo) | Peticiones HTTP a WikiDex. |
| `WikiDexParser` | Datos (Java puro) | Convierte wikitexto en objetos `Pokemon`. |
| `CacheLocal` | Datos (disco) | Guarda y lee JSON con vigencia. |

---

## 4. Bocetos (sketches)

Primeras ideas a mano alzada: tres estados de la única pantalla.

![Bocetos](docs/img/02_bocetos.png)

Decisiones tomadas en esta etapa: filtros arriba (lo primero que el usuario necesita), Spinner de Pokémon al centro, estado de los datos como tarjeta discreta y ficha flotante que se cierra al tocar fuera.

---

## 5. Esquemas estructurales (wireframes)

![Wireframes](docs/img/03_wireframes.png)

| N.º | Elemento | Componente Material 3 | Función |
| --- | --- | --- | --- |
| 1 | Barra superior | `MaterialToolbar` | Título y acciones: actualizar datos, borrar datos guardados. |
| 2 | Buscador | `TextInputLayout` *Outlined* + `TextInputEditText` | Filtra en vivo por nombre (sin acentos) o número. |
| 3 | Spinner de tipos | `Spinner` con fondo *Outlined* | Se llena con los tipos presentes en los datos. |
| 4 | Botones | `MaterialButton` Filled y Tonal | **Buscar** abre la ficha; **Limpiar** reinicia filtros. |
| 5 | Spinner de Pokémon | `Spinner` + `PokemonSpinnerAdapter` | Lista filtrada; muestra «N resultados». |
| 6 | Estado de los datos | `MaterialCardView` Filled | Descargando / guardados hace X / sin conexión / error + Reintentar. |
| A | Lista desplegable | Fila de 56 dp | Número, nombre y tipos. |
| B | Ficha flotante | `PopupWindow`, contenedor de diálogo M3 | Imagen, número, nombre, chips de tipo, descripción y acciones. |

---

## 6. Maquetado visual (mockups)

Diseño en tema claro y oscuro con los roles de color de Material 3. En el dispositivo, Material You sustituye la paleta por la del fondo de pantalla del usuario.

![Mockup claro](docs/img/04_mockup_claro.png)

![Mockup oscuro](docs/img/05_mockup_oscuro.png)

| Rol de Material 3 | Dónde se usa |
| --- | --- |
| `colorPrimary` / `colorOnPrimary` | Botón Buscar, números de la lista, contador de resultados. |
| `colorSecondaryContainer` / `colorTertiaryContainer` | Chips del primer y segundo tipo. |
| `colorSurfaceContainerHigh` (esquinas de 28 dp) | Fondo de la ficha flotante. |
| `colorSurfaceContainer` (esquinas de 4 dp) | Fondo de la lista desplegable. |
| `colorOutline` | Contorno de los campos. |
| `colorOnSurface` / `colorOnSurfaceVariant` | Texto principal y secundario. |

---

## 7. Prototipo en Android (Java + XML)

```
Pokedex/
├── .github/workflows/build-apk.yml      ← compila el APK en la nube
├── docs/img/                            ← bocetos, wireframes, mockups, capturas
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/mx/edu/tesoem/pokedex/
│       │   │   ├── PokedexApp.java           (Material You)
│       │   │   ├── MainActivity.java         (pantalla única)
│       │   │   ├── PokemonSpinnerAdapter.java
│       │   │   ├── FiltroPokedex.java        (mejora 2)
│       │   │   ├── CacheLocal.java           (mejora 3)
│       │   │   ├── WikiDexCliente.java
│       │   │   ├── WikiDexParser.java
│       │   │   ├── Pokemon.java
│       │   │   └── DetallePokemon.java
│       │   └── res/ (layout, drawable, color, menu, values)
│       └── test/java/mx/edu/tesoem/pokedex/   (pruebas JUnit)
├── build.gradle.kts · settings.gradle.kts · gradle.properties
```

| Requisito | Valor |
| --- | --- |
| Paquete | `mx.edu.tesoem.pokedex` |
| minSdk / targetSdk / compileSdk | 31 / 35 / 35 |
| Java | 17 |
| Material Components | 1.12.0 |
| Tema | `Theme.Material3.DayNight.NoActionBar` |

---

## 8. Propuestas de mejora implementadas

### Mejora 1 · Interfaz

**Problema.** La base tenía un solo campo de búsqueda con botón, sin retroalimentación del estado de los datos y una ficha con texto plano.

**Solución.**

- `MaterialToolbar` con acciones (actualizar y borrar datos guardados).
- Buscador `TextInputLayout` con icono inicial y botón de borrar texto (`endIconMode="clear_text"`).
- Botones **Filled** (Buscar) y **Tonal** (Limpiar) con icono.
- **Tarjeta de estado** (`MaterialCardView` Filled) y `LinearProgressIndicator` durante las descargas.
- **Contador de resultados** («12 resultados») sobre el Spinner.
- Ficha con **chips de tipo** que usan `colorSecondaryContainer` y `colorTertiaryContainer`: cambian con el modo oscuro y con Material You (sin colores fijos).
- Pantalla *edge-to-edge* con manejo de *insets* (barras del sistema y teclado).
- Etiquetas con `android:labelFor` para accesibilidad.

**Dónde:** `activity_main.xml`, `popup_pokemon.xml`, `MainActivity.agregarChips()`.

### Mejora 2 · Filtrado de las búsquedas y llenado del Spinner

**Problema.** El buscador solo seleccionaba una coincidencia; no se podía acotar la lista ni filtrar por tipo.

**Solución.**

- **Filtrado en vivo**: al escribir, el Spinner de Pokémon se vuelve a llenar solo con las coincidencias.
- Búsqueda **sin acentos ni mayúsculas** (`Normalizer` NFD) por parte del nombre o por número (`25`, `#25`, `0025`).
- **Segundo Spinner de tipos llenado dinámicamente**: `FiltroPokedex.tiposDisponibles()` calcula los tipos que existen en los datos (sin repetir y en orden alfabético); si WikiDex agrega un tipo nuevo aparece sin tocar el código.
- Los filtros **se combinan** (texto + tipo).
- Mensajes guía en la posición 0 del Spinner: «Cargando…», «Selecciona un Pokémon» o «Sin coincidencias».
- **Buscar** da prioridad al nombre exacto y abre la ficha.
- Al cerrar la ficha, el Spinner vuelve a la posición 0 para poder abrir el mismo Pokémon otra vez.

**Dónde:** `FiltroPokedex.java` (lógica pura, con pruebas), `MainActivity.aplicarFiltros()`, `llenarSpinnerTipos()`, `buscar()`.

### Mejora 3 · Caché y actualización de los datos del servidor

**Problema.** La base descargaba los 1025 Pokémon y cada ficha en todos los arranques, y sin red no mostraba nada.

**Solución.**

![Flujo de la caché](docs/img/06_flujo_cache.png)

| Dato | Dónde se guarda | Vigencia |
| --- | --- | --- |
| Lista de Pokémon | `filesDir/cache_pokedex/pokedex_lista.json` | 24 horas |
| Ficha de cada Pokémon | `filesDir/cache_pokedex/detalles/<hash>.json` | 7 días |
| Imágenes | `LruCache<String, Bitmap>` (memoria) | Mientras la app esté abierta |

- **Stale-while-revalidate**: con datos guardados la lista aparece al instante; si ya vencieron, se actualizan en segundo plano.
- **Sin conexión** la app sigue funcionando con lo guardado y lo avisa («Sin conexión. Se muestran 1025 Pokémon guardados hace 3 horas»).
- **Actualización manual** con el botón de la barra y borrado de la caché desde el menú.
- Escritura **atómica** (archivo temporal + renombrado) y en hilo de fondo; un archivo dañado se descarta solo.
- El estado de la caché se muestra al usuario («guardados hace…»).

**Dónde:** `CacheLocal.java`, `MainActivity.cargarPokedex()`, `descargarLista()` y `mostrarFicha()`.

---

## 9. Pruebas

Pruebas unitarias JUnit en `app/src/test/…` (no necesitan emulador):

| Prueba | Verifica |
| --- | --- |
| `FiltroPokedexTest` | Búsqueda por nombre parcial sin acentos, por número con y sin `#`, filtro por tipo, combinación de ambos y lista de tipos sin repetidos y ordenada. |
| `WikiDexParserTest` | Extracción de número, nombre y tipos de un fragmento real del wikitexto y descarte de formas regionales sin número. |

Se ejecutan automáticamente en cada *push* (pestaña **Actions**) antes de compilar el APK.

---

## 10. Capturas de la implementación

> Capturas reales tomadas en el dispositivo o emulador. Los archivos se guardan en `docs/img/`.

| Modo claro | Modo oscuro |
| :---: | :---: |
| ![Inicio claro](docs/img/captura_inicio_claro.png) | ![Inicio oscuro](docs/img/captura_inicio_oscuro.png) |
| ![Spinner claro](docs/img/captura_spinner.png) | ![Filtro por tipo](docs/img/captura_filtro_tipo.png) |
| ![Ficha](docs/img/captura_ficha.png) | ![Sin conexión](docs/img/captura_sin_conexion.png) |

*Figuras 10.1 – 10.6. Inicio (claro y oscuro), lista desplegable, filtro por tipo, ficha flotante y aviso de datos guardados sin conexión.*

---

## 11. Cómo compilar y ejecutar

**Con Android Studio:** *File → Open* sobre la carpeta del proyecto, esperar la sincronización de Gradle y ejecutar en un emulador o dispositivo con Android 12 o superior (API 31+).

**Sin Android Studio (en la nube):**

1. Subir el proyecto a GitHub.
2. Abrir la pestaña **Actions → Compilar APK → Run workflow** (también corre en cada *push*).
3. Al terminar, descargar el artefacto `pokedex-debug-apk` e instalar `app-debug.apk` en el teléfono.

---

## 12. Conclusiones

- Separar la lógica de filtrado y el análisis del wikitexto en clases de Java puro permitió probarlas sin emulador.
- Usar solo roles de color del tema (`?attr/…`) hace que la interfaz respete el modo oscuro y Material You sin código adicional.
- La caché con caducidad y actualización en segundo plano reduce el consumo de datos, acelera el arranque y permite usar la app sin conexión.
- Llenar el Spinner de tipos a partir de los datos evita listas escritas a mano que se desactualizan.

---

## 13. Referencias y créditos

- Romero González, G. M. *P_Spinner_pokedex* (práctica base). https://github.com/mokosoft/P_Spinner_pokedex
- Profesor: *P_imageView_MaterialCardView*, *P_Button_RButton_ChBox*, *P_Service_Foreground_Bound* (https://github.com/mokosoft).
- Material Components for Android y guías de Material Design 3 (m3.material.io).
- Android Developers: *Spinners*, *Connect to the network*, *Dynamic color*.
- WikiDex (wikidex.net) · API de MediaWiki. Datos y textos bajo licencia **CC BY-SA 3.0**. Las imágenes y marcas Pokémon pertenecen a sus titulares y se usan con fines educativos.
