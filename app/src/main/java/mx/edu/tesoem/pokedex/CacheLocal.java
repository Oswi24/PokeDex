package mx.edu.tesoem.pokedex;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * MEJORA 3 · Caché en disco de los datos obtenidos de WikiDex.
 *
 * Guarda en archivos JSON (carpeta privada de la app):
 *  - la lista completa de Pokémon (vigencia de 24 horas);
 *  - la ficha de cada Pokémon consultado (vigencia de 7 días).
 *
 * La antigüedad de un dato se calcula con la fecha de modificación del archivo.
 * Estrategia "stale-while-revalidate": con datos guardados la app muestra la lista
 * al instante; si ya vencieron, además los actualiza en segundo plano; si no hay
 * red, sigue funcionando con lo guardado.
 */
public class CacheLocal {

    public static final long VIGENCIA_LISTA_MS = 24L * 60 * 60 * 1000;
    public static final long VIGENCIA_DETALLE_MS = 7L * 24 * 60 * 60 * 1000;

    private static final String ARCHIVO_LISTA = "pokedex_lista.json";

    private final File carpetaLista;
    private final File carpetaDetalles;

    /** Lista leída del disco junto con el momento en que se guardó. */
    public static class ListaGuardada {
        public final List<Pokemon> pokemon;
        public final long guardadoEn;

        ListaGuardada(List<Pokemon> pokemon, long guardadoEn) {
            this.pokemon = pokemon;
            this.guardadoEn = guardadoEn;
        }

        public boolean vencida() {
            return System.currentTimeMillis() - guardadoEn > VIGENCIA_LISTA_MS;
        }
    }

    public CacheLocal(Context contexto) {
        File base = new File(contexto.getFilesDir(), "cache_pokedex");
        carpetaLista = base;
        carpetaDetalles = new File(base, "detalles");
        //noinspection ResultOfMethodCallIgnored
        carpetaDetalles.mkdirs();
    }

    // ------------------------------------------------------------------ Lista
    public void guardarLista(List<Pokemon> lista) {
        try {
            JSONArray arreglo = new JSONArray();
            for (Pokemon p : lista) {
                JSONObject o = new JSONObject();
                o.put("n", p.getNumero());
                o.put("nombre", p.getNombre());
                o.put("tipos", new JSONArray(p.getTipos()));
                arreglo.put(o);
            }
            escribir(new File(carpetaLista, ARCHIVO_LISTA), arreglo.toString());
        } catch (Exception ignorada) {
            // Si no se puede guardar, la app simplemente seguirá sin caché
        }
    }

    /** Devuelve la lista guardada o null si no existe o está dañada. */
    public ListaGuardada leerLista() {
        File archivo = new File(carpetaLista, ARCHIVO_LISTA);
        if (!archivo.exists()) {
            return null;
        }
        try {
            JSONArray arreglo = new JSONArray(leer(archivo));
            List<Pokemon> lista = new ArrayList<>(arreglo.length());
            for (int i = 0; i < arreglo.length(); i++) {
                JSONObject o = arreglo.getJSONObject(i);
                JSONArray t = o.getJSONArray("tipos");
                List<String> tipos = new ArrayList<>();
                for (int j = 0; j < t.length(); j++) {
                    tipos.add(t.getString(j));
                }
                lista.add(new Pokemon(o.getInt("n"), o.getString("nombre"), tipos));
            }
            if (lista.isEmpty()) {
                return null;
            }
            return new ListaGuardada(lista, archivo.lastModified());
        } catch (Exception dañado) {
            //noinspection ResultOfMethodCallIgnored
            archivo.delete();
            return null;
        }
    }

    // ------------------------------------------------------------------ Detalle
    public void guardarDetalle(String titulo, DetallePokemon d) {
        try {
            JSONObject o = new JSONObject();
            o.put("titulo", d.getTitulo());
            o.put("descripcion", d.getDescripcion());
            o.put("urlImagen", d.getUrlImagen() == null ? JSONObject.NULL : d.getUrlImagen());
            o.put("urlPagina", d.getUrlPagina());
            escribir(archivoDetalle(titulo), o.toString());
        } catch (Exception ignorada) {
            // sin caché de esa ficha
        }
    }

    /** Ficha guardada y vigente (menos de 7 días) o null. */
    public DetallePokemon leerDetalle(String titulo) {
        File archivo = archivoDetalle(titulo);
        if (!archivo.exists()
                || System.currentTimeMillis() - archivo.lastModified() > VIGENCIA_DETALLE_MS) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(leer(archivo));
            return new DetallePokemon(
                    o.getString("titulo"),
                    o.getString("descripcion"),
                    o.isNull("urlImagen") ? null : o.getString("urlImagen"),
                    o.getString("urlPagina"));
        } catch (Exception dañado) {
            //noinspection ResultOfMethodCallIgnored
            archivo.delete();
            return null;
        }
    }

    // ------------------------------------------------------------------ Limpieza
    /** Borra todo lo guardado. Devuelve cuántos archivos se eliminaron. */
    public int limpiar() {
        int borrados = 0;
        File lista = new File(carpetaLista, ARCHIVO_LISTA);
        if (lista.delete()) {
            borrados++;
        }
        File[] fichas = carpetaDetalles.listFiles();
        if (fichas != null) {
            for (File f : fichas) {
                if (f.delete()) {
                    borrados++;
                }
            }
        }
        return borrados;
    }

    // ------------------------------------------------------------------ Archivos
    private File archivoDetalle(String titulo) {
        // hashCode evita caracteres raros en el nombre de archivo (♀, ♂, :, etc.)
        return new File(carpetaDetalles, Integer.toHexString(titulo.hashCode()) + ".json");
    }

    /** Escribe en un archivo temporal y lo renombra: nunca queda un JSON a medias. */
    private static void escribir(File destino, String texto) throws IOException {
        File temporal = new File(destino.getPath() + ".tmp");
        try (FileOutputStream salida = new FileOutputStream(temporal)) {
            salida.write(texto.getBytes(StandardCharsets.UTF_8));
        }
        if (!temporal.renameTo(destino)) {
            throw new IOException("No se pudo renombrar " + temporal);
        }
    }

    private static String leer(File archivo) throws IOException {
        return new String(Files.readAllBytes(archivo.toPath()), StandardCharsets.UTF_8);
    }
}
