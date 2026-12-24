<div align="center">

<img src="docs/capturas/portada.webp" alt="Nuvio Modern" width="720" />

# Nuvio Modern

**Tus series, películas y anime en la TV, con un diseño moderno y pensada para televisores con poca memoria.**

Android TV 7.0 o superior · `armeabi-v7a` · Español e inglés · GPL-3.0

[**⬇️ Descargar el APK**](../../releases) · [Qué tiene](#qué-tiene) · [Capturas](#capturas) · [Instalar](#instalar) · [Créditos](#créditos)

</div>

---

Nuvio Modern es una versión propia de [NuvioTV](https://github.com/NuvioMedia/NuvioTV) para Android TV. Parte de [NuvioTV Lite](https://github.com/hackerslash/NuvioTV-Lite), que gasta poca memoria, y le suma una interfaz nueva, conexión con AniList, tus nubes y herramientas para ver anime con subtítulos de fansub.

Entra con tu cuenta de Nuvio y aparecen tus perfiles, tus complementos, tu biblioteca y lo que estabas viendo. Se instala aparte: no reemplaza a otra versión de Nuvio que ya tengas.

> [!NOTE]
> La app no trae ni aloja películas ni series. Muestra lo que ofrecen los complementos, servidores y cuentas que tú conectes.

## Capturas

*Los títulos y las imágenes de las capturas son inventados.*

| Inicio | Ficha de una serie |
| :---: | :---: |
| ![Inicio con la imagen a pantalla completa](docs/capturas/inicio.webp) | ![Ficha con notas, botones y episodios](docs/capturas/ficha.webp) |
| **Menú que aparece al subir** | **Tema claro** |
| ![Menú de arriba abierto](docs/capturas/menu.webp) | ![Inicio en tema claro](docs/capturas/inicio-claro.webp) |
| **Elegir la fuente** | **Cambiar logo, fondo y póster** |
| ![Lista de fuentes con la mejor para la TV marcada](docs/capturas/fuentes.webp) | ![Selector de imágenes de un título](docs/capturas/arte.webp) |

### Reproductor

| Viendo | En pausa |
| :---: | :---: |
| ![Controles del reproductor](docs/capturas/reproductor.webp) | ![Pausa con logo y resumen del episodio](docs/capturas/pausa.webp) |
| **Episodios sin salir del video** | **Subtítulos** |
| ![Lista de episodios dentro del reproductor](docs/capturas/episodios.webp) | ![Panel de subtítulos](docs/capturas/subtitulos.webp) |

### Lo demás

| Página de cada actor | Ajustes explicados |
| :---: | :---: |
| ![Filmografía de una actriz](docs/capturas/actor.webp) | ![Ajustes de reproducción](docs/capturas/ajustes.webp) |
| **Temas y estilos** | **Complementos** |
| ![Apariencia: tema, estilo y color](docs/capturas/apariencia.webp) | ![Complementos instalados](docs/capturas/complementos.webp) |

## Qué tiene

### 🎨 Diseño
- La imagen de cada título llena toda la pantalla, y los colores de la app cambian con ella.
- El menú se esconde y aparece solo cuando subes con el control.
- Tema oscuro, claro o según la hora, con tres estilos: **Normal**, **Glass** y **Gradiente**.
- Colores a elegir para la línea de selección, los botones y las barras.
- Cambia el **logo, el fondo y el póster** de cualquier título.
- Pon **tu propia letra** (`.ttf` u `.otf`) en toda la app.

### 📺 Fichas
- Notas de IMDb, Trakt, TMDB, Rotten Tomatoes, MyAnimeList y otros sitios bajo el logo, y la nota de cada episodio en una tabla.
- El logo y el fondo se quedan fijos mientras bajas por los episodios, el elenco y los títulos parecidos.
- Página de cada actor con biografía, filmografía y fotos.

### ▶️ Reproductor
- Dos motores, **ExoPlayer** y **mpv**. Si la TV no puede decodificar un formato, la app pasa sola a mpv.
- **Saltar intro, resumen y créditos**, marcados en la barra.
- Varios toques seguidos hacen un solo salto, y ves cuánto avanzas.
- Episodios, capítulos, fuentes, audio, velocidad y ajuste de pantalla sin salir del video.
- Modo noche, volumen extra y voces más fuertes.
- En pausa, el logo y el resumen del episodio.

### 💬 Subtítulos y anime
- Subtítulos **ASS** de fansub con sus letras, colores, carteles y karaoke.
- **Mis carpetas de subtítulos:** la app busca el del episodio en Google Drive, TeraBox, WebDAV, la memoria de la TV o un USB, junto con sus fuentes.
- Envía subtítulos y letras **desde el celular** con un código QR.
- Sincronización con el audio del video.

### 🔗 Tus cuentas
- **Seguimiento:** AniList, Trakt, Simkl y MDBList.
- **Nubes:** Google Drive, TeraBox y WebDAV, que también sirve para una carpeta de tu celular.
- **Servidores:** Plex, Jellyfin y Emby.
- **Servicios debrid:** TorBox, Real-Debrid y Premiumize.
- **Usenet** con tu propio proveedor ([cómo se configura](docs/BUILT_IN_USENET.md)).
- **Pegar un enlace** y verlo, desde el celular o con el teclado de la TV.

### ⚡ Para TVs con poca memoria
- Ajusta cuánta memoria usan el video y las imágenes según la RAM de la TV.
- Mientras ves un video, el inicio deja de buscar datos por detrás.
- La lista de fuentes marca **la mejor para tu TV** según tu velocidad de internet, que se mide desde la misma app.
- El registro para diagnosticar fallos oculta tus enlaces y claves.

## Instalar

1. Abre las [**versiones publicadas**](../../releases) y descarga `NuvioModern-armeabi-v7a.apk` de la más nueva que empiece con `modern-`.
2. Pásalo a la TV con un USB o una app para enviar archivos.
3. Ábrelo en la TV y permite instalar aplicaciones de ese origen.
4. Entra con tu cuenta de Nuvio desde el celular, con el código que sale en pantalla.

Para actualizar, instala la versión nueva encima: no pierdes tu cuenta ni tus ajustes. La app también busca versiones nuevas en **Ajustes → Acerca de**.

Cada versión trae un archivo `SHA256SUMS.txt` para comprobar que el APK está completo.

## Compilar

Necesitas JDK 17 o superior y el SDK de Android. Copia `local.example.properties` como `local.properties` y pon tus propias claves: el repositorio no incluye ninguna.

```bash
./gradlew :app:assembleLiteRelease -PkaiEdition=2 -PkaiVersionName=3.1.8 -PkaiVersionCode=18
```

Las versiones publicadas salen de [este flujo de GitHub Actions](.github/workflows/kai-release-armv7.yml), que pasa las pruebas, compila, firma y revisa el APK.

## Créditos

- [NuvioTV](https://github.com/NuvioMedia/NuvioTV), la app original de Tapframe y colaboradores.
- [NuvioTV Lite](https://github.com/hackerslash/NuvioTV-Lite), de hackerslash, la base ligera de este proyecto.
- ExoPlayer (Media3), mpv, libass y las demás bibliotecas, con sus licencias en **Ajustes → Acerca de**.

Es un proyecto independiente, sin relación oficial con Nuvio. Los nombres y logos de servicios pertenecen a sus dueños.

## Licencia

[GPL-3.0](LICENSE). Puedes usar, estudiar, modificar y compartir el código si mantienes la misma licencia.
