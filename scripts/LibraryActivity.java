package com.winlator;

import android.Manifest;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.winlator.container.ContainerManager;
import com.winlator.xenvironment.RootFS;
import com.winlator.xenvironment.RootFSInstaller;
import org.json.JSONObject;
import java.io.File;
import java.util.*;

public class LibraryActivity extends AppCompatActivity {
    private static final File JUEGOS = new File(Environment.getExternalStorageDirectory(), "Juegos");
    private GridLayout rejilla;
    private TextView aviso;
    private String filtro = "";
    private static boolean instalando;
    private boolean creando;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(0xff121620);
        raiz.setFitsSystemWindows(true);

        LinearLayout barra = new LinearLayout(this);
        barra.setPadding(dp(16), dp(10), dp(16), dp(10));
        barra.setBackgroundColor(0xff1b2130);
        TextView titulo = texto("BIBLIOTECA", 20, Color.WHITE);
        barra.addView(titulo);
        EditText buscar = new EditText(this);
        buscar.setHint("Buscar");
        buscar.setSingleLine();
        buscar.setTextColor(Color.WHITE);
        buscar.setHintTextColor(0xff8a93a6);
        LinearLayout.LayoutParams ancho = new LinearLayout.LayoutParams(0, -2, 1);
        ancho.setMargins(dp(16), 0, dp(16), 0);
        barra.addView(buscar, ancho);
        Button agregar = new Button(this);
        agregar.setText("+ Agregar");
        agregar.setOnClickListener(v -> {
            if (tienePermiso()) explorar(Environment.getExternalStorageDirectory());
        });
        barra.addView(agregar);
        titulo.setOnLongClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            return true;
        });
        raiz.addView(barra);

        aviso = texto("", 14, 0xff8a93a6);
        aviso.setPadding(dp(16), dp(12), dp(16), 0);
        raiz.addView(aviso);
        ScrollView scroll = new ScrollView(this);
        rejilla = new GridLayout(this);
        scroll.addView(rejilla);
        raiz.addView(scroll);
        setContentView(raiz);

        buscar.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                filtro = s.toString().toLowerCase();
                cargar();
            }
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tienePermiso()) preparar();
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(codigo, permisos, resultados);
        if (tienePermiso(false)) preparar();
        else aviso.setText("Sin permiso de almacenamiento no puedo ver tus juegos. Actívalo en los ajustes de Android.");
    }

    private boolean tienePermiso() {
        return tienePermiso(true);
    }

    private boolean tienePermiso(boolean pedir) {
        String permiso = Manifest.permission.WRITE_EXTERNAL_STORAGE;
        if (checkSelfPermission(permiso) == PackageManager.PERMISSION_GRANTED) return true;
        if (pedir && !instalando) requestPermissions(new String[]{permiso, Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        return false;
    }

    private void preparar() {
        JUEGOS.mkdirs();
        if (!instalando && !sistemaListo()) {
            instalando = true;
            RootFSInstaller.installIfNeeded(this);
        }
        cargar();
    }

    private boolean sistemaListo() {
        RootFS rootFS = RootFS.find(this);
        return rootFS.isValid() && rootFS.getVersion() >= RootFSInstaller.LATEST_VERSION;
    }

    private void cargar() {
        rejilla.removeAllViews();
        int anchoPantalla = getResources().getDisplayMetrics().widthPixels;
        int columnas = Math.max(2, anchoPantalla / dp(140));
        int w = anchoPantalla / columnas - dp(12);
        rejilla.setColumnCount(columnas);

        Set<File> carpetas = new TreeSet<>((a, b) -> {
            int r = a.getName().compareToIgnoreCase(b.getName());
            return r != 0 ? r : a.compareTo(b);
        });
        File[] enJuegos = JUEGOS.listFiles(File::isDirectory);
        if (enJuegos != null) carpetas.addAll(Arrays.asList(enJuegos));
        for (String ruta : agregados()) carpetas.add(new File(ruta));

        aviso.setText(carpetas.isEmpty() ? "Toca + Agregar y elige el .exe de un juego." : "Toca para jugar. Mantén pulsado para cambiar o quitar.");
        for (File carpeta : carpetas) {
            if (carpeta.getName().toLowerCase().contains(filtro)) agregar(carpeta, w);
        }
    }

    private Set<String> agregados() {
        return new HashSet<>(getPreferences(MODE_PRIVATE).getStringSet("agregados", new HashSet<>()));
    }

    private void explorar(File dir) {
        List<File> opciones = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        File[] hijos = dir.listFiles(f -> f.isDirectory() || f.getName().toLowerCase().endsWith(".exe"));
        if (hijos != null) {
            Arrays.sort(hijos);
            for (File f : hijos) {
                opciones.add(f);
                nombres.add(f.isDirectory() ? f.getName() + "/" : f.getName());
            }
        }
        File padre = dir.getParentFile();
        if (padre != null && padre.canRead()) {
            opciones.add(0, padre);
            nombres.add(0, "../ (subir)");
        }
        // La primera ruta es la memoria interna; las demás son microSD o USB
        File[] unidades = getExternalFilesDirs(null);
        for (int i = 1; i < unidades.length; i++) {
            if (unidades[i] == null) continue;
            String raiz = unidades[i].getPath().split("/Android/")[0];
            opciones.add(new File(raiz));
            nombres.add("Tarjeta o USB: " + raiz);
        }
        new AlertDialog.Builder(this).setTitle(dir.getPath())
            .setItems(nombres.toArray(new String[0]), (d, i) -> {
                File elegido = opciones.get(i);
                if (elegido.isDirectory()) explorar(elegido);
                else guardar(elegido);
            })
            .setNegativeButton("Cancelar", null).show();
    }

    private void guardar(File exe) {
        String carpeta = exe.getParent();
        Set<String> lista = agregados();
        lista.add(carpeta);
        getPreferences(MODE_PRIVATE).edit().putStringSet("agregados", lista).putString(carpeta, exe.getPath()).apply();
        cargar();
    }

    private void agregar(File carpeta, int w) {
        FrameLayout tarjeta = new FrameLayout(this);
        GradientDrawable fondo = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xff32426b, 0xff1b2130});
        tarjeta.setBackground(fondo);

        Bitmap portada = null;
        for (String n : new String[]{"portada.jpg", "portada.png"}) {
            File f = new File(carpeta, n);
            if (!f.isFile()) continue;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            portada = BitmapFactory.decodeFile(f.getPath(), o);
            break;
        }
        if (portada != null) {
            ImageView imagen = new ImageView(this);
            imagen.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imagen.setImageBitmap(portada);
            tarjeta.addView(imagen, -1, -1);
        }
        else {
            LinearLayout caja = new LinearLayout(this);
            caja.setOrientation(LinearLayout.VERTICAL);
            caja.setGravity(Gravity.CENTER);
            Bitmap icono = iconoDe(carpeta);
            if (icono != null) {
                ImageView imagen = new ImageView(this);
                imagen.setImageBitmap(icono);
                caja.addView(imagen, w / 2, w / 2);
            }
            TextView nombre = texto(carpeta.getName(), 14, Color.WHITE);
            nombre.setGravity(Gravity.CENTER);
            nombre.setPadding(dp(6), dp(8), dp(6), 0);
            caja.addView(nombre, -1, -2);
            tarjeta.addView(caja, -1, -1);
        }
        tarjeta.setContentDescription(carpeta.getName());
        tarjeta.setFocusable(true);
        tarjeta.setOnClickListener(v -> abrir(carpeta, false));
        tarjeta.setOnLongClickListener(v -> {
            abrir(carpeta, true);
            return true;
        });
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = w;
        p.height = w * 3 / 2;
        p.setMargins(dp(6), dp(6), dp(6), dp(6));
        rejilla.addView(tarjeta, p);
    }

    private final Map<String, Bitmap> iconos = new HashMap<>();

    private Bitmap iconoDe(File carpeta) {
        File exe = new File(getPreferences(MODE_PRIVATE).getString(carpeta.getPath(), ""));
        if (!exe.isFile()) {
            List<File> exes = new ArrayList<>();
            buscarExe(carpeta, 3, exes);
            for (File f : exes) {
                if (!f.getName().toLowerCase().matches(".*(unins|setup|redist|crash|dxweb|vc_).*")) {
                    exe = f;
                    break;
                }
            }
        }
        if (!exe.isFile()) return null;
        if (!iconos.containsKey(exe.getPath())) iconos.put(exe.getPath(), com.winlator.win32.PEParser.extractIcon(exe));
        return iconos.get(exe.getPath());
    }

    private void abrir(File carpeta, boolean elegir) {
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        File guardado = new File(prefs.getString(carpeta.getPath(), ""));
        if (!elegir && guardado.isFile()) {
            jugar(guardado);
            return;
        }
        List<File> exes = new ArrayList<>();
        buscarExe(carpeta, 3, exes);
        if (exes.isEmpty() && !agregados().contains(carpeta.getPath())) {
            Toast.makeText(this, "No hay ningún .exe", Toast.LENGTH_LONG).show();
            return;
        }
        String[] nombres = new String[exes.size()];
        for (int i = 0; i < nombres.length; i++) nombres[i] = exes.get(i).getPath().substring(carpeta.getPath().length() + 1);
        new AlertDialog.Builder(this).setTitle("¿Qué archivo abre el juego?")
            .setItems(nombres, (d, i) -> {
                prefs.edit().putString(carpeta.getPath(), exes.get(i).getPath()).apply();
                jugar(exes.get(i));
            })
            .setNeutralButton(agregados().contains(carpeta.getPath()) ? "Quitar" : null, (d, i) -> {
                Set<String> lista = agregados();
                lista.remove(carpeta.getPath());
                prefs.edit().putStringSet("agregados", lista).remove(carpeta.getPath()).apply();
                cargar();
            }).show();
    }

    private void buscarExe(File dir, int niveles, List<File> salida) {
        File[] hijos = dir.listFiles();
        if (hijos == null) return;
        for (File f : hijos) {
            if (f.isDirectory() && niveles > 1) buscarExe(f, niveles - 1, salida);
            else if (f.getName().toLowerCase().endsWith(".exe")) salida.add(f);
        }
    }

    private void jugar(File exe) {
        if (!sistemaListo()) {
            Toast.makeText(this, "Aún se está instalando. Si falló, cierra y abre la app.", Toast.LENGTH_LONG).show();
            return;
        }
        conContenedor(id -> lanzar(exe, id));
    }

    private void conContenedor(java.util.function.Consumer<Integer> accion) {
        ContainerManager manager = new ContainerManager(this);
        if (!manager.getContainers().isEmpty()) {
            accion.accept(manager.getContainers().get(0).id);
            return;
        }
        if (creando) return;
        creando = true;
        aviso.setText("Preparando Windows por primera vez…");
        JSONObject datos = new JSONObject();
        try {
            datos.put("name", "Juegos");
        }
        catch (org.json.JSONException e) {}
        manager.createContainerAsync(datos, contenedor -> {
            creando = false;
            if (contenedor != null) accion.accept(contenedor.id);
            else aviso.setText("No se pudo preparar el sistema.");
        });
    }

    private void lanzar(File exe, int id) {
        Intent intent = new Intent(this, XServerDisplayActivity.class);
        intent.putExtra("container_id", id);
        intent.putExtra("exec_path", exe.getPath());
        startActivity(intent);
    }

    private TextView texto(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
