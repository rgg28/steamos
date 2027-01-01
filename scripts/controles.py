#!/usr/bin/env python3
"""Integra el perfil táctil vertical y lo activa al abrir WoW."""
import pathlib, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
import json
def el(teclas, x, y, texto="", tipo="BUTTON", forma="CIRCLE", escala=1):
    return dict(type=tipo, shape=forma, bindings=(teclas + ["NONE"] * 4)[:4], scale=escala,
                x=x, y=y, toggleSwitch=False, text=texto, iconId=0)
E = [el(["KEY_W", "KEY_D", "KEY_S", "KEY_A"], .22, .84, tipo="STICK", escala=1.15)]
for k, x, y, e in [(1,.85,.90,1.35), (2,.67,.93,1.05), (3,.66,.85,1.05), (4,.82,.81,1.05), (5,.49,.90,.9), (6,.86,.745,.9)]:
    E.append(el([f"KEY_{k}"], x, y, str(k), escala=e))
E += [el(["KEY_TAB"], .66, .765, "Apuntar"), el(["KEY_SPACE"], .34, .955, "Saltar", escala=.9),
      el(["MOUSE_RIGHT_BUTTON"], .12, .955, "Usar", escala=.9),
      el(["KEY_SHIFT", "KEY_1"], .38, .14, "Pag 1", escala=.75), el(["KEY_SHIFT", "KEY_2"], .62, .14, "Pag 2", escala=.75)]
for k, t, x in [("KEY_ESC","Menu",.14), ("KEY_L","Misiones",.38), ("KEY_ENTER","Chat",.62), ("KEY_M","Mapa",.86)]:
    E.append(el([k], x, .21, t, forma="RECT", escala=.8))
(app / "assets/inputcontrols/profiles/controls-22.icp").write_text(
    json.dumps(dict(id=22, name="WoW vertical", cursorSpeed=1, elements=E)))
x = app / "java/com/winlator/XServerDisplayActivity.java"
t = x.read_text()

def insertar(ancla, codigo, antes=False):
    global t
    if t.count(ancla) != 1:
        sys.exit("El código de origen cambió: " + ancla)
    t = t.replace(ancla, codigo + ancla if antes else ancla + codigo)

# Wow.exe, Wow-64.exe, etc. Los demás juegos no cambian.
insertar("this.graphicsDriver = GraphicsDrivers.parseIdentifiers(graphicsDriver);", '''String rutaJuego = getIntent().getStringExtra("exec_path");
            esWow = rutaJuego != null && FileUtils.getName(rutaJuego).toLowerCase().startsWith("wow");
            if (esWow) {
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                screenInfo = new ScreenInfo(WowActivity.resolucion(this));
            }
            ''', antes=True)

insertar("if (MainActivity.DEBUG_MODE) rootView.addView", '''if (esWow) {
            java.io.File destino = ControlsProfile.getProfileFile(this, 22);
            inputControlsManager.getProfiles();
            if (!destino.isFile()) {
                FileUtils.copy(this, "inputcontrols/profiles/controls-22.icp", destino);
                inputControlsManager.loadProfiles(false);
            }
            ControlsProfile perfil = inputControlsManager.getProfile(22);
            if (perfil != null) {
                // Recalcular posiciones cuando el giro a vertical cambia el tamaño.
                inputControlsView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                    if (r - l != or - ol || b - t != ob - ot) v.postDelayed(() -> {
                        perfil.loadElements(inputControlsView);
                        v.invalidate();
                    }, 300);
                });
                inputControlsView.post(() -> showInputControls(perfil));
            }
        }

        ''', antes=True)

insertar("@Override\n    public void onCreate(Bundle savedInstanceState)", "private boolean esWow;\n\n    ", antes=True)
x.write_text(t)

# WoW usa su propio contenedor vertical; los demás juegos usan otro.
x = app / "java/com/winlator/LibraryActivity.java"
t = x.read_text()

def cambiar(viejo, nuevo):
    global t
    if t.count(viejo) != 1:
        sys.exit("La biblioteca cambió: " + viejo)
    t = t.replace(viejo, nuevo)

cambiar("conContenedor(id -> lanzar(exe, id));",
        'conContenedor(exe.getName().toLowerCase().startsWith("wow"), id -> lanzar(exe, id));')
cambiar("private void conContenedor(java.util.function.Consumer<Integer> accion) {",
        '''private void conContenedor(java.util.function.Consumer<Integer> accion) {
        conContenedor(false, accion);
    }

    private void conContenedor(boolean wow, java.util.function.Consumer<Integer> accion) {''')
cambiar('''if (!manager.getContainers().isEmpty()) {
            accion.accept(manager.getContainers().get(0).id);
            return;
        }''', '''for (com.winlator.container.Container c : manager.getContainers()) {
            if (c.getName().equals("WoW vertical") == wow) {
                accion.accept(c.id);
                return;
            }
        }''')
cambiar('datos.put("name", "Juegos");', '''datos.put("name", wow ? "WoW vertical" : "Juegos");
            if (wow) datos.put("screenSize", "720x1600");''')
x.write_text(t)

# Pantalla aparte, declarada en vertical: WoW ya no arranca en horizontal.
(app / "java/com/winlator/WowActivity.java").write_text('''package com.winlator;

import android.os.Bundle;
import android.util.DisplayMetrics;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class WowActivity extends XServerDisplayActivity {
    // Misma proporción que el teléfono: llena la pantalla sin estirar.
    static String resolucion(android.app.Activity actividad) {
        DisplayMetrics m = new DisplayMetrics();
        actividad.getWindowManager().getDefaultDisplay().getRealMetrics(m);
        int ancho = Math.min(m.widthPixels, m.heightPixels);
        int alto = 720 * Math.max(m.widthPixels, m.heightPixels) / ancho;
        return "720x" + (alto - alto % 2);
    }

    @Override
    public void onCreate(Bundle estado) {
        String exe = getIntent().getStringExtra("exec_path");
        if (exe != null) configurar(new File(exe).getParentFile());
        super.onCreate(estado);
    }

    private void configurar(File juego) {
        try {
            File carpeta = new File(juego, "WTF");
            carpeta.mkdirs();
            File config = new File(carpeta, "Config.wtf");
            List<String> lineas = new ArrayList<>();
            if (config.isFile()) lineas = Files.readAllLines(config.toPath(), StandardCharsets.ISO_8859_1);
            poner(lineas, "gxWindow", "1");
            poner(lineas, "gxMaximize", "1");
            poner(lineas, "gxResolution", resolucion(this));
            poner(lineas, "useUiScale", "1");
            poner(lineas, "uiScale", "0.64");
            // Gráficos bajos solo la primera vez; después mandan tus ajustes.
            File marca = new File(carpeta, "vertical.listo");
            if (!marca.exists()) {
                poner(lineas, "gxApi", "d3d9");
                poner(lineas, "graphicsQuality", "1");
            }
            Files.write(config.toPath(), lineas, StandardCharsets.ISO_8859_1);
            marca.createNewFile();
        }
        catch (java.io.IOException e) {
            android.util.Log.w("WowActivity", "No se pudo escribir Config.wtf", e);
        }
    }

    private static void poner(List<String> lineas, String clave, String valor) {
        lineas.removeIf(l -> l.startsWith("SET " + clave + " "));
        lineas.add("SET " + clave + " " + (char)34 + valor + (char)34);
    }
}
''')

def editar(ruta, viejo, nuevo):
    f = app / ruta
    texto = f.read_text()
    if texto.count(viejo) != 1:
        sys.exit("El código de origen cambió: " + viejo)
    f.write_text(texto.replace(viejo, nuevo))

editar("AndroidManifest.xml", '<activity android:name="com.winlator.XServerDisplayActivity"',
       '''<activity android:name="com.winlator.WowActivity"
            android:exported="false"
            android:theme="@style/AppThemeFullscreenDark"
            android:supportsPictureInPicture="true"
            android:launchMode="singleTask"
            android:configChanges="keyboard|keyboardHidden|orientation|screenSize|screenLayout|smallestScreenSize|density|navigation"
            android:screenOrientation="portrait" />

        <activity android:name="com.winlator.XServerDisplayActivity"''')
editar("java/com/winlator/LibraryActivity.java", "new Intent(this, XServerDisplayActivity.class)",
       'new Intent(this, exe.getName().toLowerCase().startsWith("wow") ? WowActivity.class : XServerDisplayActivity.class)')
# La notificación debe volver a la misma pantalla.
editar("java/com/winlator/services/ForegroundService.java",
       "containerActive ? XServerDisplayActivity.class : MainActivity.class",
       "containerActive ? (com.winlator.WowActivity.activo ? com.winlator.WowActivity.class : XServerDisplayActivity.class) : MainActivity.class")
editar("java/com/winlator/WowActivity.java", "public class WowActivity extends XServerDisplayActivity {",
       '''public class WowActivity extends XServerDisplayActivity {
    public static boolean activo;

    @Override
    protected void onDestroy() {
        activo = false;
        super.onDestroy();
    }
''')
editar("java/com/winlator/WowActivity.java", "super.onCreate(estado);", "activo = true;\n        super.onCreate(estado);")
