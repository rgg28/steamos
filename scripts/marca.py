#!/usr/bin/env python3
"""Cambia nombre, icono, logo y colores."""
import pathlib, re, sys

res = pathlib.Path(sys.argv[1]) / "app/src/main/res"
nombre = sys.argv[2].strip()
if not re.fullmatch(r"[\w ]{1,30}", nombre):
    sys.exit("Nombre: hasta 30 letras, números o espacios")

for f in res.glob("values*/strings.xml"):
    # Solo el texto visible, no los identificadores
    f.write_text(re.sub(r">[^<]*<", lambda m: m[0].replace("Winlator", nombre), f.read_text()))

colores = {"0288d1": "7c4dff", "607d8b": "5e548e", "455a64": "3d3566",
           "505963": "2a2440", "3f474f": "1d1830", "56677a": "5e548e",
           "37424f": "322b4d", "1b1e21": "100d1a", "2d3238": "1d1830"}
estilos = res / "values/styles.xml"
t = estilos.read_text()
for viejo, nuevo in colores.items():
    t = t.replace("#" + viejo, "#" + nuevo)
estilos.write_text(t)

for patron in ("*/ic_launcher*.png", "*/logo.*"):
    for f in res.glob(patron):
        f.unlink()

NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
def vector(tam):
    return f'''<vector {NS} android:width="{tam}dp" android:height="{tam}dp"
    android:viewportWidth="108" android:viewportHeight="108">
  <path android:strokeColor="#b39dff" android:strokeWidth="7" android:pathData="M54,26a28,28 0,1 1,-0.1 0z"/>
  <path android:fillColor="#ffffff" android:pathData="M46,40L70,54L46,68z"/>
</vector>'''

(res / "drawable").mkdir(exist_ok=True)
(res / "drawable/logo.xml").write_text(vector(96))
(res / "drawable/ic_launcher_foreground.xml").write_text(vector(108))
(res / "drawable/ic_launcher_monochrome.xml").write_text(vector(108))
(res / "drawable/marca_fondo.xml").write_text(
    f'<shape {NS}><solid android:color="#1d1830"/></shape>')
icono = f'''<adaptive-icon {NS}>
  <background android:drawable="@drawable/marca_fondo"/>
  <foreground android:drawable="@drawable/ic_launcher_foreground"/>
  <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>'''
for n in ("ic_launcher", "ic_launcher_round"):
    (res / f"mipmap-anydpi-v26/{n}.xml").write_text(icono)
