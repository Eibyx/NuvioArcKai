# Subtítulos de carpetas con sus fuentes (Kai)

Rama `kai/subtitle-folders`, creada desde `ccr-60b9fe86-mp2dal` (la base de la pre-release `1.1.0-nt.stable-kai.1`):
`main` solo tiene el workflow (PR #1) y no tiene TeraBox, Google Drive ni AniList, de los que depende esta función.

## Decisiones tomadas (la opción más conservadora en cada caso)

| Punto | Decisión |
|---|---|
| Rama base | `ccr-60b9fe86-mp2dal` en vez de `main` (ver arriba). El PR va hacia `main` y no se fusiona. |
| Integración | Los subtítulos de carpeta son `Subtitle` normales (`file://` en la caché, id `kai-lib-…`). Reutilizan el menú, la selección automática diferida (`deferredAutoAddonSubtitle`), `attachAddonSubtitleViaMediaReload`/`toSubtitleConfiguration`, el retardo, AutoSync y `subtitleTimeShiftUs`. No hay ruta paralela. |
| Idioma | Etiqueta en el nombre (`.es.ass`, `[Español]`), luego `Language:` de `[Script Info]`; si no hay ninguna, se toma el idioma preferido del usuario (son sus propias carpetas). |
| Límite de fuentes | 32 MB por subtítulo (no 40) y 25 MB por archivo: durante la recarga del medio, `AssHandler` guarda las copias Java pendientes hasta crear la pista y luego libass las copia en nativo, así que el pico es el doble. |
| Selección de fuentes en la nube | Se descargan primero las que por nombre de archivo parecen usadas y se para cuando todas las familias usadas están cubiertas (y sus negritas/cursivas); máximo 80 MB descargados por carpeta. Las fuentes se guardan en la caché LRU y se reutilizan. |
| Sin fecha de modificación | TeraBox y Drive dan `mtime`; SAF y archivos también. La clave de caché es `hash(raíz + id + tamaño + mtime)`. |
| Índice nombre→archivo | En memoria por proceso (clave = archivo en caché); leer la tabla `name` de un archivo ya en caché solo lee la cabecera. |
| Explorador | Uno propio (mismos componentes de Ajustes) en vez de `CloudFolderBrowser`, que añade carpetas al índice de vídeos de la cuenta; así ese índice no cambia. |
| libass desactivado | El subtítulo se carga igual; el menú muestra «Activa libass para ver las fuentes de este subtítulo» y solo al pulsarlo se cambia el ajuste. |

## Lo que se comprobó en el código (evidencia)

- **`format.id`**: en `lib-exoplayer-release.aar` (Media3 1.8.0 de Nuvio), `DefaultMediaSourceFactory.createMediaSource` crea el
  `Format` del sidecar con `setId(subtitleConfiguration.id)` y llama a `subtitleParserFactory.create(format)` dentro de la
  fábrica de extractores (lambda `lambda$createMediaSource$0`, en el hilo de carga). El id llega igual que lo pone
  `toSubtitleConfiguration` (`nuvio-addon-sub:<id>:<hash>`). Por si un grupo de pistas lo prefija (`1:`), el registro también
  empareja por sufijo (`LibraryFontRegistryTest`).
- **Orden de eventos**: `AssSubtitleParserFactory.create` → `AssHandler.createTrack` → `fontStore.flush` (javap del AAR de libass).
  `setMediaSource` notifica `onMediaItemTransition` (que borra las fuentes) en el hilo de la app antes de `prepare()`, y el
  parser se crea después, al cargar. Las fuentes se añaden en `CompatAssSubtitleParserFactory.create` antes de
  `delegate.create`, así que quedan pendientes y se vuelcan justo al crear la pista. Un `Player.Listener` registrado después de
  `assHandler.init(player)` deja un aviso en el log si una transición llega menos de 2 s después de crear un parser con fuentes
  de carpeta (carrera teórica). No se vuelven a añadir allí: quedarían en memoria sin pista que las use.
- **Fuentes tardías**: con pistas ya creadas (MKV con ASS propio) `addFont` va directo a `Ass.addFont`; libass, al renderizar
  cada fotograma, compara `library->num_fontdata` con las fuentes que conoce y carga las nuevas
  (`ass_update_embedded_fonts`). Es el mismo mecanismo que ya usan los adjuntos MKV. NO VERIFICADO en el televisor.
- **mpv**: `libmpv.so` de `mpv-android-lib 0.1.12` es `mpv v0.41.0-174`. En esa versión cada decodificador de subtítulos crea su
  propia biblioteca libass al iniciarse (`sd_ass` → `mp_ass_init` → `ass_set_fonts_dir`), y libass lee entero cada archivo del
  directorio. Estrategia (a): `sub-fonts-dir` apunta a `noBackupFilesDir/mpv-sub-fonts-active/` con las fuentes incluidas
  (enlaces duros, o copias) más las del subtítulo que se va a añadir; se reescribe (archivo temporal + renombrado) antes de cada
  `sub-add`. El ASS se pasa como ruta local sin reescribir. `sub-ass-override=no` y `sub-font` no cambian.

## Permisos añadidos al manifest

- `READ_EXTERNAL_STORAGE` con `maxSdkVersion="32"`: solo para leer archivos en Android 7–10 cuando el televisor no tiene
  selector de documentos; se pide solo al elegir esa opción. `requestLegacyExternalStorage="true"` para Android 10.
- `MANAGE_EXTERNAL_STORAGE`: en Android 11+ los `.ass`/`.ttf` no son multimedia y el permiso anterior no los alcanza. Solo se
  pide si el usuario elige «Acceso a todos los archivos» y la pantalla de ajustes existe (si no, se muestra el comando adb).
  La app no se distribuye en Google Play, así que la política de Play sobre este permiso no aplica.
- `<queries>` para `OPEN_DOCUMENT_TREE` y `MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`, necesarios para que `resolveActivity`
  diga la verdad en Android 11+.

## Licencias

Todo el código es nuevo (GPL-3.0 como Arc). No se copió nada de `SubtitleFontDirectory.kt` (AGPL-3.0) de NuvioMobileKai ni de
NuvioTvLiteOG.

## Lista de comprobación para el TCL (NO VERIFICADO)

1. ExoPlayer + libass: un episodio con su `.ass` y dos fuentes en la carpeta; las fuentes se ven (no la predeterminada).
2. MPV: lo mismo; cambiar a otro subtítulo de carpeta y volver; las fuentes siguen bien.
3. TeraBox: carpeta raíz `Subtítulos` elegida desde Ajustes; el episodio aparece como «Español · TeraBox · N fuentes».
4. Google Drive: igual, «Español · Drive».
5. USB: selector de documentos (o permiso / acceso a todos los archivos, según el televisor); desconectar el USB y abrir un
   episodio → «USB no conectado» en el menú, sin errores.
6. «Enviar desde el celular»: escanear el QR, elegir la carpeta, ver «Archivos recibidos: N»; el episodio la usa.
7. Fuente que falta: quitar una fuente usada → aviso «Faltan fuentes: …» una sola vez.
8. libass desactivado: el subtítulo se carga; el menú ofrece activar libass.
9. Cambio de episodio (siguiente episodio y elegir otro): el subtítulo y las fuentes son las del nuevo episodio.
10. Memoria: episodio con 30 MB de fuentes en un TCL de 1 GB; reproducir 20 min sin cierres.
11. «Buscar en mis carpetas…» y «Vincular carpeta…»: elegir a mano, salir y volver; se recuerda.

## Pre-release publicada

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.1.0-nt.stable-kai.2 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43063720015 (commit `baf7c18`).

| Comprobación (APK descargado de la release) | Resultado |
|---|---|
| SHA-256 del APK | `347a457c092d2e10b3524eb5cb3470204c8508386ed335a976e567dd8cc40702` (coincide con `SHA256SUMS.txt`) |
| Firma | v2 válida, el mismo certificado que kai.1: `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb` |
| aapt2 | `com.eibyx.nuvioarckai`, versionCode 2, versionName `1.1.0-nt.stable-kai.2`, native-code `armeabi-v7a` |
| Bibliotecas | solo `lib/armeabi-v7a/`; `libasskt.so` y `libmpv.so` presentes |
| Release | pre-release, tres assets, `<!-- nuvio-fork-version-code: 2 -->` |

Ejecuciones previas: `43044293410` falló por `SettingsSearchTest` (filas nuevas sin indexar; corregido en `2d59f2e` sin tocar la
prueba); `43052003525` falló dos veces porque el runner no resolvía `security.ubuntu.com` al instalar Chromium con apt
(corregido en `baf7c18`: Chromium sin apt salvo que el render lo necesite). `HomeEnrichmentRetryTest` es inestable (carrera
en la propia prueba) y no falló en la ejecución publicada.

## kai.3: correcciones tras la prueba en la TV

| Problema | Causa encontrada | Cambio |
|---|---|---|
| Se congela al cargar el subtítulo después de empezar | Algunas selecciones automáticas (idioma principal, forzados, respaldo de addon) llamaban a `selectAddonSubtitle` directamente; con ASS + libass eso recarga el medio en plena reproducción | Todas pasan por `autoPickAddonSubtitle` → `autoSelectAddonSubtitleDeferringReload`; una recarga durante la reproducción (o un rebuffer tras la primera imagen) espera a la siguiente pausa |
| El subtítulo de la carpeta tiene que llegar antes | La búsqueda empezaba en el reproductor | `SubtitleLibraryService.prefetch` desde `StreamScreenViewModel.loadStreams` (como `SubtitleLibraryPrefetch` de NuvioMobileKai); el reproductor toma ese resultado y lo espera hasta 8 s para meterlo en el primer `MediaItem` |
| El subtítulo seleccionado se cambia/apaga solo | AutoSync puede sustituir el subtítulo elegido por otro «mejor sincronizado» | AutoSync no actúa sobre subtítulos de carpeta; cada cambio de selección queda en el diagnóstico con su causa (usuario / automático) |
| «El decodificador no responde» a los ~20 s | `StartupWatchdogDecision` disparaba si el búfer no crecía en 20 s | `patientStart`: mientras no esté READY espera hasta 80 s (techo de servidores lentos); READY sin imagen sigue avisando |
| Pasa a MPV sin explicación | Con el motor en Automático, cualquier anime va a MPV (`resolveAutoInternalPlayerEngine`) | Motivo guardado y mostrado (aviso breve + Información del stream + diagnóstico); también cambios manuales y tras error |
| Aviso de fuentes que faltan | — | Eliminado; solo diagnóstico/log |

### Pre-release kai.3 publicada

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.1.0-nt.stable-kai.3 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43238346876 (commit `53b8173`), en verde a la primera.
APK descargado y verificado: SHA-256 `fa699f9bb0ea6293782988b50fa9d9ce1dc50495d8e09454671e213b7183c567` (coincide con
`SHA256SUMS.txt`), firma v2 con el mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`,
`com.eibyx.nuvioarckai` versionCode 3 / `1.1.0-nt.stable-kai.3`, solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes.

### Pre-release kai.4 publicada

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.1.0-nt.stable-kai.4 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43255870230 (commit `fcc4058`). Las ejecuciones 43250118102 y 43253419275 se
cancelaron a propósito (antes de publicar) para incluir el visor de registros y el arreglo de Hi10P.
APK verificado: SHA-256 `b496dfccdf4f2d8915c879402da4cc17e397df4ea9f2a6d10b9fcdc35619cede` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 4 /
`1.1.0-nt.stable-kai.4`, solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes.

### Pre-release kai.5 publicada

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.1.0-nt.stable-kai.5 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43429178931 (commit `64bc3ae`), intento 2. En el intento 1 falló
`MetaRepositoryNotFoundClassificationTest › transport failure does not poison the negative cache after recovery`
(línea 46, también en el reintento automático); pasa en local 3/3 y en el intento 2. No se cambió ninguna prueba.
Queda pendiente averiguar por qué falla a veces en CI.
APK verificado: SHA-256 `4283c778fd4f2165f5bb2747e6054ba7711ecc06a9a6482d59d634c17dd3f9fa` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 5 /
`1.1.0-nt.stable-kai.5`, solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes.

### Pre-release kai.6 publicada

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.1.0-nt.stable-kai.6 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43458369067 (commit `29e07ac`). Las ejecuciones 43453617704 y 43455437525 se
cancelaron a propósito (antes de publicar) para incluir los IDs de TMDB en disco y el arreglo del bucle de foco del inicio.
APK verificado: SHA-256 `5590c0ee5a9747d8658639224ae337f609fe545496ac631a682ed7106414d7fe` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 6 /
`1.1.0-nt.stable-kai.6`, solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes.

### Pre-release 1.2.0-kai.1 publicada (base Nuvio Arc 1.2.0-arc.1)

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.2.0-kai.1 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43784568460 (rama `kai/arc-1.2.0`, commit `16a64aa7`). La ejecución
43781063506 falló por una carrera real en `MetaRepositoryImpl` (consultas compartidas que quedaban «en curso»), arreglada en
`16a64aa7` con prueba nueva que falla sin el arreglo.
APK verificado: SHA-256 `9ade379683aa560f9dce2c5a82136a3a0e07c0fe7023b829fb1a7988b4f773e4` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 7 / `1.2.0-kai.1`,
solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes.

### Release 1.2.0 publicada (release normal, no pre-release, a petición del usuario)

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.2.0 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/43805163784 (rama `kai/arc-1.2.0`, commit `d8e58013`, `prerelease=false`).
APK verificado: SHA-256 `2deafe78bc4598b0a67e7e8bb8091d8b2d61c26a005f8ade39e14c014f56a9a2` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 8 / `1.2.0`,
solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes. Mismo código que 1.2.0-kai.1 salvo el nombre de versión.

### Release 1.2.1 publicada (release normal, no pre-release)

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.2.1 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/44551212187 (rama `kai/arc-1.2.0-arc3`, commit `dc36de16`, `prerelease=false`).
La ejecución 44547909941 falló antes de compilar: Maven Central no devolvió `gson 2.10.1` (dependencia del plugin
foojay-resolver de Gradle); fallo de red pasajero, sin cambios en el código, la siguiente ejecución pasó.
APK verificado: SHA-256 `a72dd1238aff1a6dbe73c297d608c5e67f0ddf9bac08ca49e52eeb52f40953e7` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 9 / `1.2.1`,
solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes. Contiene Arc 1.2.0-arc.3, elección 1/2/3 conexiones tras la
prueba de red, TV en vivo (Reshaped) y estilo Nuvio KE. NO VERIFICADO en el televisor.

### Release 1.2.2 publicada (release normal, no pre-release)

https://github.com/Eibyx/NuvioArcKai/releases/tag/1.2.2 — ejecución
https://github.com/Eibyx/NuvioArcKai/actions/runs/44566819076 (rama `kai/arc-1.2.0-arc3`, commit `bfe05098`, `prerelease=false`).
La ejecución 44564446590 (commit `a1dc2313`) se canceló a propósito para incluir la barra de KE y la prueba de red por servicio.
APK verificado: SHA-256 `eac948cb3d727a10300239d1675b8727b326bdfa00d626f51901e7147b4d96b1` (coincide con `SHA256SUMS.txt`),
mismo certificado `b5f906aecd445cf51d6abfcc1276b40eb2a2c29739efeacc1d73fc88bd940feb`, versionCode 10 / `1.2.2`,
solo `armeabi-v7a`, `libasskt.so` y `libmpv.so` presentes. NO VERIFICADO en el televisor.

## Release 1.2.3 (versionCode 11)
- https://github.com/Eibyx/NuvioArcKai/releases/tag/1.2.3 — run 47371777383, rama kai/arc-1.2.0-arc4.
- Base Arc 1.2.0-arc.4. APK solo armeabi-v7a, firma b5f906ae…0feb (misma que kai.1), libasskt y libmpv presentes.
- SHA-256 APK: 895de4eb8d504d6b86ca2a8bd60b5d5305207cd9e689b58328cb7cc81bb0113c.
- libxml2.so retirada de la línea base nativa con aprobación del usuario (mpv-android-lib 0.2.2 no la trae ni la necesita).
