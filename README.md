# Portal (Android arm64)

El nombre se elige al ejecutar el workflow. Basado en [winlator-app](https://github.com/brunodev85/winlator-app) (LGPL-2.1) con sus
componentes precompilados (Wine, Box64, DXVK, Turnip), quitando los opcionales.

## Uso
1. Crea un repositorio en GitHub y sube estos archivos (incluida `.github`).
2. Actions → **APK liviano** → Run workflow → elige el perfil.
3. Descarga el artefacto, descomprime e instala el APK.

## Juegos sin copiar
- Da el permiso de almacenamiento y crea un contenedor nuevo.
- Pon cada juego en `Juegos/` (unidad **F:**) o en Descargas (**D:**).
- Abre el `.exe` desde el explorador y crea un acceso directo.
- Para una microSD, agrega otra unidad en los ajustes del contenedor.

## Perfiles
- **compatible**: quita DirectMusic, DirectPlay, DirectShow, VC++ 2005 y los códecs WM.
- **minimo**: además quita el DirectX nativo (unos 31 MB). Algunos juegos pueden fallar.

## Notas
- Usa el mismo identificador que Winlator oficial: no pueden convivir. Si ya lo tienes,
  respalda tus datos antes de desinstalarlo.
- La caché de la firma puede expirar; en ese caso habrá que reinstalar.

## Biblioteca
La app abre en una cuadrícula con tus juegos de `Juegos/<nombre>/`. Añade `portada.jpg`
(vertical) en cada carpeta. "Ajustes" abre las pantallas técnicas originales.
Los juegos usan el primer contenedor.
