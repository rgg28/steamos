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
            android:clearTaskOnLaunch="true"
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

# WebView2: la variable va en el código porque su valor tiene espacios
t, n = re.subn(r"envVars\.putAll\(container\.getEnvVars\(\)\);",
               lambda m: m[0] + '\n            envVars.put("WEBVIEW2_ADDITIONAL_BROWSER_ARGUMENTS", "--no-sandbox --disable-gpu");',
               x.read_text())
if n != 1:
    sys.exit("No se encontraron las variables de entorno")
x.write_text(t)

# Vuelve a la biblioteca cuando WebView2 termina de instalarse
VIGILANTE = r'''
        if (getIntent().getBooleanExtra("cerrar_al_instalar", false)) {
            final java.io.File prefijo = new java.io.File(container.getRootDir(), ".wine");
            new Thread(() -> {
                boolean primera = true;
                while (!isDestroyed()) {
                    boolean archivos = false, registro = false;
                    java.io.File[] versiones = new java.io.File(prefijo, "drive_c/Program Files (x86)/Microsoft/EdgeWebView/Application").listFiles();
                    if (versiones != null) {
                        for (java.io.File v : versiones) archivos |= new java.io.File(v, "msedgewebview2.exe").isFile();
                    }
                    try (java.io.BufferedReader lector = new java.io.BufferedReader(new java.io.FileReader(new java.io.File(prefijo, "system.reg")))) {
                        String linea;
                        while ((linea = lector.readLine()) != null) registro |= linea.contains("F3017226-FE2A-4295-8BDF-00C3A9A7E4C5");
                    }
                    catch (java.io.IOException e) {}
                    try {
                        if (archivos && registro) {
                            // Si ya estaba al empezar (reinstalación), no se cierra solo
                            if (!primera) {
                                Thread.sleep(15000);
                                runOnUiThread(this::exit);
                            }
                            return;
                        }
                        primera = false;
                        Thread.sleep(5000);
                    }
                    catch (InterruptedException e) {
                        return;
                    }
                }
            }).start();
        }'''
t, n = re.subn(r"guestProgramLauncherComponent\.setTerminationCallback\([^\n]*;", lambda m: m[0] + VIGILANTE, x.read_text())
if n != 1:
    sys.exit("No se encontró el cierre de sesión")
x.write_text(t)
