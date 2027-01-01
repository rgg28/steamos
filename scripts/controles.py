#!/usr/bin/env python3
"""Integra el perfil táctil vertical y lo activa al abrir WoW."""
import pathlib, shutil, sys

app = pathlib.Path(sys.argv[1]) / "app/src/main"
shutil.copy(pathlib.Path(__file__).with_name("controls-21.icp"),
            app / "assets/inputcontrols/profiles")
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
                int a = AppUtils.getScreenWidth(), b = AppUtils.getScreenHeight();
                int alto = 720 * Math.max(a, b) / Math.min(a, b);
                screenInfo = new ScreenInfo("720x" + (alto - alto % 2));
            }
            ''', antes=True)

insertar("if (MainActivity.DEBUG_MODE) rootView.addView", '''if (esWow) {
            java.io.File destino = ControlsProfile.getProfileFile(this, 21);
            inputControlsManager.getProfiles();
            if (!destino.isFile()) {
                FileUtils.copy(this, "inputcontrols/profiles/controls-21.icp", destino);
                inputControlsManager.loadProfiles(false);
            }
            ControlsProfile perfil = inputControlsManager.getProfile(21);
            if (perfil != null) inputControlsView.post(() -> showInputControls(perfil));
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
