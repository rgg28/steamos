#!/usr/bin/env python3
"""Recorta componentes opcionales de winlator-app y agrega la unidad F:."""
import pathlib, re, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
minimo = len(sys.argv) > 2 and sys.argv[2] == "minimo"

quitar = ["directmusic", "directplay", "directshow", "vcrun2005", "wmdecoder"]
if minimo:
    quitar.append("direct3d")

for nombre in quitar:
    (app / "assets/wincomponents" / f"{nombre}.tzst").unlink()

c = app / "java/com/winlator/container/Container.java"
texto = c.read_text()

def cambiar(patron, funcion):
    global texto
    texto, n = re.subn(patron, funcion, texto)
    if n != 1:
        sys.exit(f"El código de origen cambió, no se encontró: {patron}")

def apagar(m):
    valor = m.group(0)
    for nombre in quitar:
        valor = valor.replace(f"{nombre}=1", f"{nombre}=0")
    return valor

cambiar(r'DEFAULT_WINCOMPONENTS = "[^"]*"', apagar)
# F: apunta a /storage/emulated/0/Juegos: se juega desde ahí, sin copiar.
cambiar(r'(DEFAULT_DRIVES = [^;]*);', r'\1 + "F:/storage/emulated/0/Juegos";')
c.write_text(texto)
