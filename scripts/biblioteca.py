#!/usr/bin/env python3
"""Hace que la biblioteca sea la pantalla de inicio."""
import pathlib, re, shutil, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
shutil.copy(pathlib.Path(__file__).with_name("LibraryActivity.java"), app / "java/com/winlator")
m = app / "AndroidManifest.xml"
t = m.read_text()
filtro = re.search(r"\s*<intent-filter>(?:(?!</intent-filter>).)*category\.LAUNCHER.*?</intent-filter>", t, re.S)
if not filtro:
    sys.exit("No se encontró la pantalla de inicio")
t = t.replace(filtro[0], "")
nueva = f'''<activity android:name="com.winlator.LibraryActivity"
            android:theme="@style/AppThemeDark"
            android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboard|keyboardHidden"
            android:exported="true">{filtro[0]}
        </activity>
        <activity android:name="com.winlator.MainActivity"'''
m.write_text(t.replace('<activity android:name="com.winlator.MainActivity"', nueva, 1))

# Permite que la biblioteca haga la instalación inicial
i = app / "java/com/winlator/xenvironment/RootFSInstaller.java"
t = i.read_text()
for metodo in ("install", "installIfNeeded"):
    t, n = re.subn(rf"void {metodo}\(final MainActivity activity\)",
                   f"void {metodo}(final androidx.appcompat.app.AppCompatActivity activity)", t)
    if n != 1:
        sys.exit("El instalador cambió")
i.write_text(t)

# Nunca se inicia el escritorio de Windows
x = app / "java/com/winlator/XServerDisplayActivity.java"
t, n = re.subn(r"String desktopName = [^;]*;", 'String desktopName = "nogui";', x.read_text())
if n != 1:
    sys.exit("No se encontró el escritorio")
x.write_text(t)

# Pantalla completa sin estirar: 720p con la misma proporción que el teléfono
PANTALLA = '''
            if (getIntent().hasExtra("exec_path")) {
                int a = AppUtils.getScreenWidth(), b = AppUtils.getScreenHeight();
                int ancho = 720 * Math.max(a, b) / Math.min(a, b);
                screenInfo = new ScreenInfo((ancho - ancho % 2) + "x720");
            }'''
t, n = re.subn(r"screenInfo = resolveScreenInfo\(container\.getScreenSize\(\)\);",
               lambda m: m[0] + PANTALLA, x.read_text())
if n != 1:
    sys.exit("No se encontró la resolución")
x.write_text(t)
