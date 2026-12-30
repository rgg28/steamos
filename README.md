# PocketLinux 0.5.0

PocketLinux es un proyecto Android independiente para ejecutar
aplicaciones Linux x86_64 sobre dispositivos ARM64.

No está basado en Winlator, DroidDeck ni GameNative.

## Arquitectura

Android ARM64
    |
    +-- PRoot (compilado para Android)
    |
    +-- Debian ARM64 / glibc
          |
          +-- Box64
          |     |
          |     +-- Aplicaciones Linux x86_64
          |     +-- Steam
          |
          +-- Wine x86_64
          |
          +-- Proton (administrado por Steam)

## Componentes

- Debian ARM64.
- PRoot y su loader.
- Box64 ARM64 con Dynarec.
- Wine x86_64.
- Steam para Linux x86_64.
- Preparación para integrar Proton.
- Preparación para integrar Vulkan y controladores gráficos.

## Instalación

1. Compilar el proyecto mediante GitHub Actions.
2. Descargar el APK generado como artefacto.
3. Instalar PocketLinux en Android.
4. Abrir la aplicación.
5. Pulsar "Instalar entorno Linux".

La aplicación descarga Debian ARM64 y prepara sus componentes.

## Directorios

Los archivos del entorno se almacenan en:

    files/pocketlinux/
        bin/
        debian/
        tmp/

Los binarios Android se incorporan al APK desde:

    app/src/main/assets/runtime/

## Estado

| Componente | Estado |
|---|---|
| Interfaz Android simplificada | Implementada |
| Descarga de Debian ARM64 | Implementada |
| Extracción del rootfs | Implementada |
| PRoot Android | Compilación configurada |
| Loader y bibliotecas PRoot | Compilación configurada |
| Box64 ARM64 | Compilación configurada |
| Dynarec ARM64 | Habilitado |
| Instalación de Steam | Configurada |
| Instalación de Wine x86_64 | Configurada |
| Proton | Pendiente de integración y pruebas |
| Turnip | Pendiente |
| DXVK | Pendiente |
| VKD3D-Proton | Pendiente |
| Servidor gráfico Android | Pendiente |
| Biblioteca de juegos del almacenamiento | Pendiente de integración |

## Limitaciones

La instalación de los paquetes no garantiza que Steam pueda mostrar
su interfaz ni ejecutar juegos.

Para ello todavía se necesita integrar un servidor gráfico compatible
con Android, un puente Vulkan funcional y las capas de traducción
gráfica correspondientes.

El acceso directo a la biblioteca del almacenamiento compartido
también necesita integración de permisos y montaje.

## Compilación

El workflow:

    .github/workflows/build-android.yml

genera el APK de depuración y lo publica como artefacto de GitHub Actions.
