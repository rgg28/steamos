#!/usr/bin/env python3
"""Agrega la unidad F: (carpeta Juegos). No quita componentes."""
import pathlib, re, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
c = app / "java/com/winlator/container/Container.java"
texto = c.read_text()

def cambiar(patron, funcion):
    global texto
    texto, n = re.subn(patron, funcion, texto)
    if n != 1:
        sys.exit(f"El código de origen cambió, no se encontró: {patron}")

# F: apunta a /storage/emulated/0/Juegos: se juega desde ahí, sin copiar.
cambiar(r'(DEFAULT_DRIVES = [^;]*);', r'\1 + "F:/storage/emulated/0/JuegosG:/storage";')
c.write_text(texto)
