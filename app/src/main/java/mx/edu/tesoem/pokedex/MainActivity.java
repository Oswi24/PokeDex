package mx.edu.tesoem.pokedex;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.util.LruCache;

import com.google.android.material.R.attr;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla única de la Pokédex.
 *
 * MEJORA 1 (interfaz): barra superior, tarjeta de estado, chips de tipo en la ficha.
 * MEJORA 2 (filtros):  búsqueda en vivo + Spinner de tipos llenado con los datos.
 * MEJORA 3 (caché):    lista y fichas guardadas en disco; imágenes en memoria.
 */
public class MainActivity extends AppCompatActivity {

    private WikiDexCliente cliente;
    private CacheLocal cache;
    private LruCache<String, Bitmap> cacheImagenes;

    /** Todos los Pokémon descargados (o leídos de la caché). */
    private final List<Pokemon> todos = new ArrayList<>();
    /** Los que cumplen los filtros actuales (sin el marcador). */
    private final List<Pokemon> coincidencias = new ArrayList<>();

    private Spinner spinnerPokemon;
    private Spinner spinnerTipo;
    private TextInputEditText campoBusqueda;
    private TextView textoEstado;
    private TextView textoResultados;
    private LinearProgressIndicator progreso;
    private MaterialButton botonReintentar;

    private boolean cargando = false;
    private PopupWindow ficha;
    private int solicitudFicha = 0; // descarta respuestas de fichas ya cerradas

    // ------------------------------------------------------------------ Ciclo de vida
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View raiz = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets b = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
        });

        cliente = new WikiDexCliente();
        cache = new CacheLocal(this);
        int kb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        cacheImagenes = new LruCache<String, Bitmap>(kb) {
            @Override
            protected int sizeOf(String clave, Bitmap imagen) {
                return imagen.getByteCount() / 1024;
            }
        };

        spinnerPokemon = findViewById(R.id.spinnerPokemon);
        spinnerTipo = findViewById(R.id.spinnerTipo);
        campoBusqueda = findViewById(R.id.campoBusqueda);
        textoEstado = findViewById(R.id.textoEstado);
        textoResultados = findViewById(R.id.textoResultados);
        progreso = findViewById(R.id.progreso);
        botonReintentar = findViewById(R.id.botonReintentar);

        configurarBarra();
        configurarFiltros();
        configurarSpinners();

        llenarSpinnerTipos();
        aplicarFiltros();
        cargarPokedex(false);
    }

    @Override
    protected void onDestroy() {
        cerrarFicha();
        cliente.cerrar();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ Configuración
    private void configurarBarra() {
        MaterialToolbar barra = findViewById(R.id.toolbar);
        barra.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.accion_recargar) {
                cargarPokedex(true);
                return true;
            } else if (id == R.id.accion_limpiar_cache) {
                int n = cache.limpiar();
                Snackbar.make(spinnerPokemon, getString(R.string.cache_limpiada, n),
                        Snackbar.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
        botonReintentar.setOnClickListener(v -> cargarPokedex(true));
    }

    private void configurarFiltros() {
        campoBusqueda.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                aplicarFiltros(); // filtrado en vivo mientras se escribe
            }
        });
        campoBusqueda.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                buscar();
                return true;
            }
            return false;
        });
        findViewById(R.id.botonBuscar).setOnClickListener(v -> buscar());
        findViewById(R.id.botonLimpiar).setOnClickListener(v -> {
            campoBusqueda.setText("");
            spinnerTipo.setSelection(0);
        });
    }

    private void configurarSpinners() {
        spinnerPokemon.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> padre, View vista, int pos, long id) {
                Pokemon p = (Pokemon) padre.getItemAtPosition(pos);
                if (p != null && !p.esMarcador()) {
                    mostrarFicha(p);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> padre) {
            }
        });
        spinnerTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> padre, View vista, int pos, long id) {
                aplicarFiltros();
            }

            @Override
            public void onNothingSelected(AdapterView<?> padre) {
            }
        });
    }

    // ------------------------------------------------------------------ Datos + caché (mejora 3)
    /**
     * @param forzar true = ignorar la caché y descargar de nuevo (botón Recargar).
     */
    private void cargarPokedex(boolean forzar) {
        CacheLocal.ListaGuardada guardada = cache.leerLista();
        if (guardada != null && !forzar) {
            mostrarLista(guardada.pokemon);
            if (!guardada.vencida()) {
                textoEstado.setText(getString(R.string.estado_cache,
                        guardada.pokemon.size(), hace(guardada.guardadoEn)));
                return; // datos vigentes: no se toca la red
            }
            textoEstado.setText(getString(R.string.estado_cache_actualizando,
                    guardada.pokemon.size(), hace(guardada.guardadoEn)));
        } else {
            textoEstado.setText(R.string.estado_descargando);
        }
        descargarLista(guardada);
    }

    /** @param respaldo lista guardada (o null) que se conserva si la descarga falla. */
    private void descargarLista(CacheLocal.ListaGuardada respaldo) {
        setCargando(true);
        cliente.obtenerPokedex(new WikiDexCliente.Respuesta<List<Pokemon>>() {
            @Override
            public void exito(List<Pokemon> lista) {
                cliente.ejecutarEnFondo(() -> cache.guardarLista(lista));
                mostrarLista(lista);
                setCargando(false);
                textoEstado.setText(getString(R.string.estado_actualizado, lista.size()));
            }

            @Override
            public void error(Exception causa) {
                setCargando(false);
                if (respaldo != null) {
                    textoEstado.setText(getString(R.string.estado_sin_conexion,
                            respaldo.pokemon.size(), hace(respaldo.guardadoEn)));
                } else {
                    textoEstado.setText(getString(R.string.estado_error, mensaje(causa)));
                    botonReintentar.setVisibility(View.VISIBLE);
                    aplicarFiltros();
                }
            }
        });
    }

    private void setCargando(boolean valor) {
        cargando = valor;
        progreso.setVisibility(valor ? View.VISIBLE : View.GONE);
        if (valor) {
            botonReintentar.setVisibility(View.GONE);
        }
        if (todos.isEmpty()) {
            aplicarFiltros(); // actualiza el texto del marcador ("Cargando…")
        }
    }

    private void mostrarLista(List<Pokemon> lista) {
        todos.clear();
        todos.addAll(lista);
        llenarSpinnerTipos();
        aplicarFiltros();
    }

    // ------------------------------------------------------------------ Filtros (mejora 2)
    /** Llena el Spinner de tipos con los tipos que existen en los datos. */
    private void llenarSpinnerTipos() {
        String previo = tipoSeleccionado();
        List<String> nombres = new ArrayList<>();
        nombres.add(getString(R.string.todos_los_tipos));
        nombres.addAll(FiltroPokedex.tiposDisponibles(todos));

        ArrayAdapter<String> adaptador =
                new ArrayAdapter<>(this, R.layout.item_spinner_seleccion, nombres);
        adaptador.setDropDownViewResource(R.layout.item_spinner_tipo_lista);
        spinnerTipo.setAdapter(adaptador);
        int indice = previo == null ? 0 : Math.max(0, nombres.indexOf(previo));
        spinnerTipo.setSelection(indice, false);
        spinnerTipo.setEnabled(nombres.size() > 1);
    }

    /** Devuelve el tipo elegido o null si está en "Todos los tipos". */
    private String tipoSeleccionado() {
        if (spinnerTipo.getAdapter() == null || spinnerTipo.getSelectedItemPosition() <= 0) {
            return null;
        }
        return (String) spinnerTipo.getSelectedItem();
    }

    /** Recalcula las coincidencias y vuelve a llenar el Spinner de Pokémon. */
    private void aplicarFiltros() {
        String texto = campoBusqueda.getText() == null ? "" : campoBusqueda.getText().toString();
        coincidencias.clear();
        coincidencias.addAll(FiltroPokedex.filtrar(todos, texto, tipoSeleccionado()));

        String guia;
        if (todos.isEmpty()) {
            guia = getString(cargando ? R.string.cargando : R.string.sin_datos);
        } else if (coincidencias.isEmpty()) {
            guia = getString(R.string.sin_resultados);
        } else {
            guia = getString(R.string.selecciona_pokemon);
        }
        List<Pokemon> items = new ArrayList<>();
        items.add(Pokemon.marcador(guia));
        items.addAll(coincidencias);
        // setAdapter reinicia la selección en la posición 0 (el marcador, que se ignora)
        spinnerPokemon.setAdapter(new PokemonSpinnerAdapter(this, items));
        spinnerPokemon.setEnabled(!coincidencias.isEmpty());

        int n = coincidencias.size();
        textoResultados.setText(todos.isEmpty() ? ""
                : getResources().getQuantityString(R.plurals.resultados, n, n));
    }

    /** Botón Buscar: selecciona la mejor coincidencia en el Spinner y abre su ficha. */
    private void buscar() {
        ocultarTeclado();
        if (coincidencias.isEmpty()) {
            Snackbar.make(spinnerPokemon, todos.isEmpty()
                    ? R.string.espera_carga : R.string.sin_resultados, Snackbar.LENGTH_SHORT).show();
            return;
        }
        String consulta = Pokemon.normalizar(
                campoBusqueda.getText() == null ? "" : campoBusqueda.getText().toString());
        Pokemon elegido = coincidencias.get(0);
        for (Pokemon p : coincidencias) {
            if (p.getClaveBusqueda().equals(consulta)) { // nombre exacto tiene prioridad
                elegido = p;
                break;
            }
        }
        int posicion = coincidencias.indexOf(elegido) + 1; // +1 por el marcador
        if (spinnerPokemon.getSelectedItemPosition() == posicion) {
            mostrarFicha(elegido);
        } else {
            spinnerPokemon.setSelection(posicion); // dispara OnItemSelected → ficha
        }
    }

    // ------------------------------------------------------------------ Ficha flotante
    private static class FichaVista {
        TextView descripcion;
        ImageView imagen;
        MaterialButton abrir;
    }

    private void mostrarFicha(Pokemon p) {
        cerrarFicha();
        final int idSolicitud = ++solicitudFicha;

        View vista = getLayoutInflater().inflate(R.layout.popup_pokemon, null);
        FichaVista f = new FichaVista();
        f.descripcion = vista.findViewById(R.id.fichaDescripcion);
        f.imagen = vista.findViewById(R.id.fichaImagen);
        f.abrir = vista.findViewById(R.id.fichaAbrir);
        ((TextView) vista.findViewById(R.id.fichaNumero)).setText(p.getNumeroFormateado());
        ((TextView) vista.findViewById(R.id.fichaNombre)).setText(p.getNombre());
        agregarChips((ChipGroup) vista.findViewById(R.id.fichaTipos), p.getTipos());
        f.descripcion.setText(R.string.cargando_descripcion);
        f.abrir.setEnabled(false);

        int margen = getResources().getDimensionPixelSize(R.dimen.margen_ficha);
        int maximo = getResources().getDimensionPixelSize(R.dimen.ancho_maximo_ficha);
        int ancho = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * margen, maximo);

        ficha = new PopupWindow(vista, ancho, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        ficha.setBackgroundDrawable(ContextCompat.getDrawable(this, R.drawable.bg_ficha_flotante));
        ficha.setOutsideTouchable(true); // un toque fuera de la ficha la cierra
        ficha.setElevation(getResources().getDimension(R.dimen.elevacion_ficha));
        ficha.setOnDismissListener(() -> {
            ficha = null;
            spinnerPokemon.setSelection(0, false); // permite abrir de nuevo el mismo Pokémon
        });
        vista.findViewById(R.id.fichaCerrar).setOnClickListener(v -> {
            if (ficha != null) {
                ficha.dismiss();
            }
        });
        ficha.showAtLocation(findViewById(R.id.main), Gravity.CENTER, 0, 0);

        // Mejora 3: primero la caché en disco; si no hay, WikiDex
        DetallePokemon guardado = cache.leerDetalle(p.getNombre());
        if (guardado != null) {
            rellenarFicha(f, idSolicitud, guardado);
            return;
        }
        cliente.obtenerDetalle(p.getNombre(), new WikiDexCliente.Respuesta<DetallePokemon>() {
            @Override
            public void exito(DetallePokemon d) {
                cliente.ejecutarEnFondo(() -> cache.guardarDetalle(p.getNombre(), d));
                rellenarFicha(f, idSolicitud, d);
            }

            @Override
            public void error(Exception causa) {
                if (fichaVigente(idSolicitud)) {
                    f.descripcion.setText(getString(R.string.error_detalle, mensaje(causa)));
                }
            }
        });
    }

    private boolean fichaVigente(int idSolicitud) {
        return idSolicitud == solicitudFicha && ficha != null && !isFinishing();
    }

    private void rellenarFicha(FichaVista f, int idSolicitud, DetallePokemon d) {
        if (!fichaVigente(idSolicitud)) {
            return;
        }
        f.descripcion.setText(d.getDescripcion().isEmpty()
                ? getString(R.string.sin_descripcion) : d.getDescripcion());
        f.abrir.setEnabled(true);
        f.abrir.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(d.getUrlPagina())));
            } catch (ActivityNotFoundException e) {
                Snackbar.make(spinnerPokemon, R.string.sin_navegador, Snackbar.LENGTH_SHORT).show();
            }
        });
        String url = d.getUrlImagen();
        if (url == null) {
            return;
        }
        Bitmap enMemoria = cacheImagenes.get(url);
        if (enMemoria != null) {
            f.imagen.setImageBitmap(enMemoria);
            return;
        }
        cliente.descargarImagen(url, new WikiDexCliente.Respuesta<Bitmap>() {
            @Override
            public void exito(Bitmap imagen) {
                cacheImagenes.put(url, imagen);
                if (fichaVigente(idSolicitud)) {
                    f.imagen.setImageBitmap(imagen);
                }
            }

            @Override
            public void error(Exception causa) {
                // se queda el icono de imagen por defecto
            }
        });
    }

    /** Mejora 1: chips de tipo con roles de color del tema (cambian con Material You). */
    private void agregarChips(ChipGroup grupo, List<String> tipos) {
        grupo.removeAllViews();
        int[] fondos = {attr.colorSecondaryContainer, attr.colorTertiaryContainer};
        int[] textos = {attr.colorOnSecondaryContainer, attr.colorOnTertiaryContainer};
        for (int i = 0; i < tipos.size(); i++) {
            Chip chip = new Chip(this);
            chip.setText(tipos.get(i));
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setChipStrokeWidth(0f);
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    MaterialColors.getColor(grupo, fondos[i % 2])));
            chip.setTextColor(MaterialColors.getColor(grupo, textos[i % 2]));
            grupo.addView(chip);
        }
    }

    private void cerrarFicha() {
        if (ficha != null) {
            ficha.setOnDismissListener(null);
            if (ficha.isShowing()) {
                ficha.dismiss();
            }
            ficha = null;
        }
        solicitudFicha++;
    }

    // ------------------------------------------------------------------ Utilidades
    private void ocultarTeclado() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(campoBusqueda.getWindowToken(), 0);
        }
        campoBusqueda.clearFocus();
    }

    private String hace(long momento) {
        long ahora = System.currentTimeMillis();
        if (ahora - momento < DateUtils.MINUTE_IN_MILLIS) {
            return getString(R.string.hace_un_momento);
        }
        return DateUtils.getRelativeTimeSpanString(momento, ahora, DateUtils.MINUTE_IN_MILLIS)
                .toString();
    }

    private String mensaje(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
