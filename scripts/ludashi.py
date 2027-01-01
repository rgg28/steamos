#!/usr/bin/env python3
"""Aplica la configuración de Portal para WoW sobre Winlator Ludashi."""
import pathlib, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
base = pathlib.Path(__file__).with_name("controles.py").read_text()

# El mismo perfil de controles que usa Portal.
inicio = base.index("import json\ndef el(")
exec(base[inicio:base.index('x = app / "java/com/winlator/XServerDisplayActivity.java"')])

def cambiar(ruta, viejo, nuevo):
    f = app / ruta
    t = f.read_bytes().decode()
    if t.count(viejo) != 1:
        sys.exit("El código de Ludashi cambió: " + viejo)
    f.write_bytes(t.replace(viejo, nuevo).encode())

# La misma resolución y el mismo Config.wtf que Portal.
ayuda = base[base.index("    // Misma proporción que el teléfono"):]
resolucion = ayuda[:ayuda.index("    @Override")]
config = ayuda[ayuda.index("    private void configurar"):ayuda.index("\n}\n\'\'\')")]
config = config.replace("private void configurar(File juego)",
                        "static void configurar(android.app.Activity actividad, File juego)")
config = config.replace("resolucion(this)", "resolucion(actividad)")
config = config.replace("private static void poner", "static void poner")
(app / "java/com/winlator/cmod/WowPortal.java").write_text("""package com.winlator.cmod;

import android.util.DisplayMetrics;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

class WowPortal {
""" + resolucion + config + """

    // Convierte la ruta del acceso directo (F: o D:) en una ruta de Android.
    static File carpetaDelJuego(String ruta) {
        String limpia = ruta.replace("\\"", "").replace('\\\\', '/').replaceAll("/+", "/");
        int f = limpia.toLowerCase().indexOf("f:/");
        int d = limpia.toLowerCase().indexOf("d:/");
        File raiz = android.os.Environment.getExternalStorageDirectory();
        if (f >= 0) return new File(raiz, limpia.substring(f + 3)).getParentFile();
        if (d >= 0) return new File(raiz, "Download/" + limpia.substring(d + 3)).getParentFile();
        return new File(limpia).getParentFile();
    }
}
""")

x = "java/com/winlator/cmod/XServerDisplayActivity.java"

# Evita mezclar bibliotecas Zink con Freedreno/Gladio en el LD_LIBRARY_PATH.
cambiar(x, """            com.winlator.cmod.contents.OpenGLDriverManager.ensureZinkFallback(this, imageFs.getLibDir());
            File directory = new com.winlator.cmod.contents.OpenGLDriverManager(this).resolve(selectedDriver, version);""",
"""            com.winlator.cmod.contents.OpenGLDriverManager manager =
                    new com.winlator.cmod.contents.OpenGLDriverManager(this);
            if ("zink".equals(selectedDriver)) {
                com.winlator.cmod.contents.OpenGLDriverManager.ensureZinkFallback(this, imageFs.getLibDir());
            } else {
                // El fallback Zink global puede satisfacer dependencias Gallium
                // de Freedreno con bibliotecas de otra compilación de Mesa.
                File zink = manager.resolve("zink",
                        com.winlator.cmod.contents.OpenGLDriverManager.BUNDLED).getCanonicalFile();
                String[] aliases = {
                    "libGL.so", "libGL.so.1", "libGL.so.1.5.0",
                    "libglapi.so", "libglapi.so.0", "libglapi.so.0.0.0",
                    "libgallium-24.3.0.so"
                };
                for (String name : aliases) {
                    File alias = new File(imageFs.getLibDir(), name);
                    if (java.nio.file.Files.isSymbolicLink(alias.toPath())) {
                        File target = alias.getCanonicalFile();
                        if (zink.equals(target.getParentFile())) {
                            java.nio.file.Files.deleteIfExists(alias.toPath());
                        }
                    }
                }
            }
            File directory = manager.resolve(selectedDriver, version);""")
ancla = "inputControlsManager = new InputControlsManager(this);"
cambiar(x, ancla, '''boolean esWow = shortcut != null && getExecutable().toLowerCase().startsWith("wow");
        if (esWow) {
            screenSize = WowPortal.resolucion(this);
            File juego = WowPortal.carpetaDelJuego(shortcut.path);
            if (juego != null && juego.isDirectory()) WowPortal.configurar(this, juego);
        }
        ''' + ancla)

ancla = "AppUtils.observeSoftKeyboardVisibility(drawerLayout, renderer::setScreenOffsetYRelativeToCursor);"
cambiar(x, ancla, '''if (shortcut != null && getExecutable().toLowerCase().startsWith("wow")) {
            File destino = ControlsProfile.getProfileFile(this, 22);
            inputControlsManager.getProfiles();
            if (!destino.isFile()) {
                FileUtils.copy(this, "inputcontrols/profiles/controls-22.icp", destino);
                inputControlsManager.loadProfiles(false);
            }
            ControlsProfile perfil = inputControlsManager.getProfile(22);
            if (perfil != null) {
                inputControlsView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                    if (r - l != or - ol || b - t != ob - ot) v.postDelayed(() -> {
                        perfil.loadElements(inputControlsView);
                        v.invalidate();
                    }, 300);
                });
                inputControlsView.post(() -> showInputControls(perfil));
            }
        }

        ''' + ancla)

# El nombre, icono y colores los pone marca.py.

# --- La biblioteca de Portal como pantalla de inicio ---
import re

lib = pathlib.Path(__file__).with_name("LibraryActivity.java").read_text()

def adaptar(viejo, nuevo):
    global lib
    if lib.count(viejo) != 1:
        sys.exit("LibraryActivity.java cambió: " + viejo)
    lib = lib.replace(viejo, nuevo)

def bloque(desde, hasta, nuevo):
    global lib
    a, b = lib.index(desde), lib.index(hasta)
    lib = lib[:a] + nuevo + lib[b:]

adaptar("package com.winlator;", "package com.winlator.cmod;")
adaptar("import com.winlator.container.ContainerManager;", """import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.ExeIconExtractor;
import com.winlator.cmod.core.WineInfo;
import java.io.PrintWriter;""")
adaptar("import com.winlator.xenvironment.RootFS;", "import com.winlator.cmod.xenvironment.ImageFs;")
adaptar("import com.winlator.xenvironment.RootFSInstaller;", "import com.winlator.cmod.xenvironment.ImageFsInstaller;")
adaptar("private static boolean instalando;", "private boolean instalando;")

# La primera vez, Ludashi instala sus componentes y después se vuelve acá.
bloque("    private void preparar() {", "    private void cargar() {", """    private void preparar() {
        JUEGOS.mkdirs();
        if (!instalando && !sistemaListo()) {
            instalando = true;
            startActivity(new Intent(this, MainActivity.class));
        }
        cargar();
    }

    private boolean sistemaListo() {
        ImageFs imageFs = ImageFs.find(this);
        return imageFs.isValid() && imageFs.getVersion() >= ImageFsInstaller.LATEST_VERSION;
    }

""")

adaptar("if (!iconos.containsKey(exe.getPath())) iconos.put(exe.getPath(), com.winlator.win32.PEParser.extractIcon(exe));",
        """if (!iconos.containsKey(exe.getPath())) {
            File png = new File(getCacheDir(), "icono" + exe.getPath().hashCode() + ".png");
            if (!png.isFile()) ExeIconExtractor.extractIcon(exe, png);
            iconos.put(exe.getPath(), BitmapFactory.decodeFile(png.getPath()));
        }""")

# WoW tiene su contenedor; todos nacen arm64ec con FEXCore.
bloque("        conContenedor(id -> lanzar(exe, id));", "    private TextView texto(", """        conContenedor(exe.getName().toLowerCase().startsWith("wow"), c -> lanzar(exe, c));
    }

    private void conContenedor(boolean wow, java.util.function.Consumer<Container> accion) {
        ContainerManager manager = new ContainerManager(this);
        for (Container c : manager.getContainers()) {
            if (c.getName().equals("WoW vertical") == wow) {
                accion.accept(c);
                return;
            }
        }
        if (creando) return;
        creando = true;
        aviso.setText("Preparando Windows por primera vez\\u2026");
        JSONObject datos = new JSONObject();
        try {
            datos.put("name", wow ? "WoW vertical" : "Juegos");
            if (wow) datos.put("screenSize", "720x1600");
            datos.put("wineVersion", WineInfo.MAIN_WINE_VERSION.identifier());
            datos.put("emulator", "FEXCore");
        }
        catch (org.json.JSONException e) {}
        ContentsManager contenidos = new ContentsManager(this);
        contenidos.syncContents();
        manager.createContainerAsync(datos, contenidos, contenedor -> {
            creando = false;
            if (contenedor != null) accion.accept(contenedor);
            else aviso.setText("No se pudo preparar el sistema.");
        });
    }

    private void lanzar(File exe, Container c) {
        // Sin estas versiones Ludashi se cierra. También repara contenedores ya creados.
        if (c.getBox64Version() == null) c.setBox64Version(com.winlator.cmod.core.DefaultVersion.WOWBOX64);
        if (c.getFEXCoreVersion() == null) c.setFEXCoreVersion(com.winlator.cmod.core.DefaultVersion.FEXCORE);
        // Prueba A/B de WoW: fuerza WineD3D para aislar DXVK/Turnip.
        // No cambia Proton, Box64, Turnip ni la resolución del contenedor.
        c.setDXWrapper("wined3d");
        if (c.getDXWrapperConfig().isEmpty()) {
            c.setDXWrapperConfig(Container.DEFAULT_DXWRAPPERCONFIG);
        }
        c.saveData();
        File acceso = new File(getCacheDir(), "portal.desktop");
        try (PrintWriter w = new PrintWriter(acceso)) {
            w.println("[Desktop Entry]");
            w.println("Name=" + exe.getName());
            w.println("Exec=env WINEPREFIX=\\"" + ImageFs.find(this).wineprefix + "\\" wine \\"" + exe.getPath() + "\\"");
            w.println("Type=Application");
            w.println("container_id:" + c.id);
        }
        catch (java.io.IOException e) {
            Toast.makeText(this, "No se pudo abrir el juego", Toast.LENGTH_LONG).show();
            return;
        }
        boolean wow = exe.getName().toLowerCase().startsWith("wow");
        Intent intent = new Intent(this, wow ? WowActivity.class : XServerDisplayActivity.class);
        intent.putExtra("container_id", c.id);
        intent.putExtra("shortcut_path", acceso.getPath());
        startActivity(intent);
    }

""")
(app / "java/com/winlator/cmod/LibraryActivity.java").write_text(lib)

# Pantalla declarada en vertical: WoW no pasa por horizontal.
(app / "java/com/winlator/cmod/WowActivity.java").write_text("""package com.winlator.cmod;

public class WowActivity extends XServerDisplayActivity {
}
""")

m = app / "AndroidManifest.xml"
t = m.read_text()
filtro = re.search(r'\s*<intent-filter>\s*<action android:name="android.intent.action.MAIN"/>\s*'
                   r'<category android:name="android.intent.category.LAUNCHER"/>\s*</intent-filter>', t)
if not filtro:
    sys.exit("No se encontró la pantalla de inicio de Ludashi")
t = t.replace(filtro[0], "")
juego = re.search(r'<activity\s+android:name="com.winlator.cmod.XServerDisplayActivity".*?/>', t, re.S)
if not juego:
    sys.exit("No se encontró la pantalla de juego")
vertical = (juego[0].replace("XServerDisplayActivity", "WowActivity")
            .replace("sensorLandscape", "portrait")
            .replace('android:exported="true"', 'android:exported="false"'))
inicio = ('<activity android:name="com.winlator.cmod.LibraryActivity"\n'
          '            android:theme="@style/AppThemeFullscreen"\n'
          '            android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboard|keyboardHidden"\n'
          '            android:exported="true">' + filtro[0] + '\n        </activity>\n\n        ')
m.write_text(t.replace(juego[0], inicio + vertical + "\n\n        " + juego[0]))


# La notificación vuelve a la misma pantalla de juego.
cambiar(x, "Intent notificationIntent = new Intent(this, XServerDisplayActivity.class);",
        "Intent notificationIntent = new Intent(this, getClass());")

# Al terminar la instalación inicial se vuelve a la biblioteca, no a Ludashi.
cambiar("java/com/winlator/cmod/OnboardingActivity.java",
        "startActivity(new Intent(this, MainActivity.class));\n        overridePendingTransition(0, 0);",
        "startActivity(new Intent(this, LibraryActivity.class)\n"
        "                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));\n"
        "        overridePendingTransition(0, 0);")

# Ludashi trae el nombre escrito en el manifiesto, fuera de los textos que cambia marca.py.
cambiar("AndroidManifest.xml", 'android:label="Winlator Ludashi"', 'android:label="Portal"')

# Registro en Juegos/portal-log.txt para saber por qué se cierra.
cambiar("java/com/winlator/cmod/WowPortal.java", "class WowPortal {", """class WowPortal {
    static synchronized void registrar(String linea) {
        File f = new File(android.os.Environment.getExternalStorageDirectory(), "Juegos/portal-log.txt");
        try (java.io.FileWriter w = new java.io.FileWriter(f, true)) {
            w.write(linea + "\\n");
        }
        catch (java.io.IOException e) {
            android.util.Log.w("Portal", "No se pudo escribir el registro", e);
        }
    }

    static void registrarRed(String linea) {
        registrar("WINE-NET: " + linea);
    }
""")
cambiar("java/com/winlator/cmod/WowActivity.java", "public class WowActivity extends XServerDisplayActivity {\n",
        """public class WowActivity extends XServerDisplayActivity {
    @Override
    public void onCreate(android.os.Bundle estado) {
        new java.io.File(android.os.Environment.getExternalStorageDirectory(), "Juegos/portal-log.txt").delete();
        WowPortal.registrar("Abriendo WoW en " + android.os.Build.MODEL);
        Thread.UncaughtExceptionHandler anterior = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) -> {
            WowPortal.registrar("ERROR DE LA APP: " + android.util.Log.getStackTraceString(error));
            if (anterior != null) anterior.uncaughtException(hilo, error);
        });
        super.onCreate(estado);
    }
""")
cambiar(x, "        if (overrideEnvVars != null) {\n            envVars.putAll(overrideEnvVars);\n            overrideEnvVars.clear();\n        }", "        if (overrideEnvVars != null) {\n            envVars.putAll(overrideEnvVars);\n            overrideEnvVars.clear();\n        }\n        if (this instanceof WowActivity) {\n            envVars.put(\"WINEDEBUG\", \"+timestamp,+winsock,+seh\");\n            WowPortal.registrar(\"Diagnóstico de red activo: WINEDEBUG=+timestamp,+winsock,+seh\");\n        }")

cambiar(x, "ProcessHelper.removeAllDebugCallbacks();", """ProcessHelper.removeAllDebugCallbacks();
        if (this instanceof WowActivity) ProcessHelper.addDebugCallback(linea -> {
            String lower = linea.toLowerCase(java.util.Locale.ROOT);
            if (lower.contains("winsock") || lower.contains("wsa") ||
                    lower.contains("socket") || lower.contains("connect") ||
                    lower.contains("connection") || lower.contains("recv") ||
                    lower.contains("send") || lower.contains("shutdown") ||
                    lower.contains("reset") || lower.contains("timed out") ||
                    lower.contains("seh") || lower.contains("exception")) {
                WowPortal.registrarRed(linea);
            }
        });""")
cambiar(x, "guestProgramLauncherComponent.setTerminationCallback((status) -> runOnUiThread(this::exit));",
        """guestProgramLauncherComponent.setTerminationCallback((status) -> runOnUiThread(() -> {
            if (this instanceof WowActivity) WowPortal.registrar("Windows terminó con código " + status);
            exit();
        }));""")
