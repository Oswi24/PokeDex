package mx.edu.tesoem.pokedex;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente de la API de MediaWiki de WikiDex (https://www.wikidex.net/api.php).
 * Basado en la práctica P_Spinner_pokedex del profesor: la red se usa en hilos de
 * fondo (ExecutorService) y el resultado vuelve al hilo principal (Handler).
 */
public class WikiDexCliente {

    private static final String API = "https://www.wikidex.net/api.php";
    private static final String AGENTE = "PokedexTESOEM/1.0 (Android; practica escolar)";
    private static final int TIEMPO_ESPERA_MS = 15_000;

    /** Resultado de una petición; siempre se entrega en el hilo principal. */
    public interface Respuesta<T> {
        void exito(T resultado);

        void error(Exception causa);
    }

    private interface Tarea<T> {
        T ejecutar() throws Exception;
    }

    private final ExecutorService hilos = Executors.newFixedThreadPool(2);
    private final Handler hiloPrincipal = new Handler(Looper.getMainLooper());

    // ------------------------------------------------------------------ Lista
    public void obtenerPokedex(Respuesta<List<Pokemon>> respuesta) {
        ejecutar(() -> {
            String url = API + "?action=query&format=json&formatversion=2"
                    + "&generator=templates&titles=" + codificar("Lista de Pokémon")
                    + "&gtlnamespace=0&gtllimit=50"
                    + "&prop=revisions&rvprop=content&rvslots=main";
            JSONArray paginas = new JSONObject(descargarTexto(url))
                    .getJSONObject("query").getJSONArray("pages");

            TreeMap<Integer, Pokemon> porNumero = new TreeMap<>();
            for (int i = 0; i < paginas.length(); i++) {
                JSONArray revisiones = paginas.getJSONObject(i).optJSONArray("revisions");
                if (revisiones == null) {
                    continue;
                }
                String wikitexto = revisiones.getJSONObject(0)
                        .getJSONObject("slots").getJSONObject("main").getString("content");
                WikiDexParser.extraerPokemon(wikitexto, porNumero);
            }
            if (porNumero.isEmpty()) {
                throw new IOException("WikiDex no devolvió ningún Pokémon");
            }
            return new ArrayList<>(porNumero.values());
        }, respuesta);
    }

    // ------------------------------------------------------------------ Detalle
    public void obtenerDetalle(String titulo, Respuesta<DetallePokemon> respuesta) {
        ejecutar(() -> {
            String url = API + "?action=query&format=json&formatversion=2&redirects=1"
                    + "&prop=" + codificar("extracts|pageimages|info")
                    + "&exintro=1&explaintext=1&exsentences=4"
                    + "&piprop=thumbnail&pithumbsize=480&inprop=url"
                    + "&titles=" + codificar(titulo);
            JSONObject pagina = new JSONObject(descargarTexto(url))
                    .getJSONObject("query").getJSONArray("pages").getJSONObject(0);
            if (pagina.optBoolean("missing")) {
                throw new IOException("WikiDex no tiene el artículo «" + titulo + "»");
            }
            JSONObject miniatura = pagina.optJSONObject("thumbnail");
            return new DetallePokemon(
                    pagina.getString("title"),
                    pagina.optString("extract", "").trim(),
                    miniatura != null ? miniatura.getString("source") : null,
                    pagina.optString("fullurl", "https://www.wikidex.net/"));
        }, respuesta);
    }

    public void descargarImagen(String url, Respuesta<Bitmap> respuesta) {
        ejecutar(() -> {
            HttpURLConnection conexion = abrir(url);
            try (InputStream entrada = conexion.getInputStream()) {
                Bitmap imagen = BitmapFactory.decodeStream(entrada);
                if (imagen == null) {
                    throw new IOException("La imagen no se pudo decodificar");
                }
                return imagen;
            } finally {
                conexion.disconnect();
            }
        }, respuesta);
    }

    /** Ejecuta trabajo de disco (guardar caché) fuera del hilo principal. */
    public void ejecutarEnFondo(Runnable trabajo) {
        if (!hilos.isShutdown()) {
            hilos.execute(trabajo);
        }
    }

    public void cerrar() {
        hilos.shutdownNow();
        hiloPrincipal.removeCallbacksAndMessages(null);
    }

    // ------------------------------------------------------------------ HTTP
    private <T> void ejecutar(Tarea<T> tarea, Respuesta<T> respuesta) {
        if (hilos.isShutdown()) {
            return;
        }
        hilos.execute(() -> {
            try {
                T resultado = tarea.ejecutar();
                hiloPrincipal.post(() -> respuesta.exito(resultado));
            } catch (Exception causa) {
                hiloPrincipal.post(() -> respuesta.error(causa));
            }
        });
    }

    private static String descargarTexto(String url) throws IOException {
        HttpURLConnection conexion = abrir(url);
        try {
            int codigo = conexion.getResponseCode();
            if (codigo != HttpURLConnection.HTTP_OK) {
                throw new IOException("WikiDex respondió HTTP " + codigo);
            }
            try (BufferedReader lector = new BufferedReader(
                    new InputStreamReader(conexion.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder texto = new StringBuilder();
                char[] bufer = new char[8192];
                int leidos;
                while ((leidos = lector.read(bufer)) != -1) {
                    texto.append(bufer, 0, leidos);
                }
                return texto.toString();
            }
        } finally {
            conexion.disconnect();
        }
    }

    private static HttpURLConnection abrir(String url) throws IOException {
        HttpURLConnection conexion = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conexion.setConnectTimeout(TIEMPO_ESPERA_MS);
        conexion.setReadTimeout(TIEMPO_ESPERA_MS);
        conexion.setRequestProperty("User-Agent", AGENTE);
        return conexion;
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
