package mx.edu.tesoem.pokedex;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Modelo de un Pokémon de la Pokédex Nacional (dato obtenido de WikiDex).
 * Es inmutable. Además de número, nombre y tipos guarda una "clave de búsqueda"
 * (nombre sin acentos ni mayúsculas) para filtrar rápido sin recalcularla.
 */
public class Pokemon {

    private final int numero;
    private final String nombre;
    private final List<String> tipos;
    private final String claveBusqueda;

    public Pokemon(int numero, String nombre, List<String> tipos) {
        this.numero = numero;
        this.nombre = nombre;
        this.tipos = Collections.unmodifiableList(new ArrayList<>(tipos));
        this.claveBusqueda = normalizar(nombre);
    }

    /** Elemento de la posición 0 del Spinner ("Selecciona un Pokémon"). */
    public static Pokemon marcador(String texto) {
        return new Pokemon(0, texto, Collections.emptyList());
    }

    public boolean esMarcador() {
        return numero == 0;
    }

    public int getNumero() {
        return numero;
    }

    public String getNombre() {
        return nombre;
    }

    public List<String> getTipos() {
        return tipos;
    }

    public String getClaveBusqueda() {
        return claveBusqueda;
    }

    /** Número con cuatro dígitos, como en WikiDex: #0025. */
    public String getNumeroFormateado() {
        return String.format(Locale.ROOT, "#%04d", numero);
    }

    /** Minúsculas y sin acentos: "Pokémon" -> "pokemon". */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String descompuesto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return descompuesto.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
