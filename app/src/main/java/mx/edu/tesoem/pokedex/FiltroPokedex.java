package mx.edu.tesoem.pokedex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * MEJORA 2 · Lógica de filtrado (Java puro, sin Android, por eso se puede probar
 * con pruebas unitarias).
 *
 * Un Pokémon coincide si cumple AMBAS condiciones:
 *  - texto: el nombre contiene el texto (sin acentos ni mayúsculas) o el número
 *           coincide ("25", "#25", "0025");
 *  - tipo:  tiene el tipo elegido (o no se eligió ninguno).
 */
public final class FiltroPokedex {

    private FiltroPokedex() {
    }

    public static List<Pokemon> filtrar(List<Pokemon> todos, String texto, String tipo) {
        String clave = Pokemon.normalizar(texto);
        String numero = clave.startsWith("#") ? clave.substring(1) : clave;
        boolean soloDigitos = !numero.isEmpty() && numero.chars().allMatch(Character::isDigit);
        String tipoClave = tipo == null ? null : Pokemon.normalizar(tipo);

        List<Pokemon> resultado = new ArrayList<>();
        for (Pokemon p : todos) {
            if (tipoClave != null && !tieneTipo(p, tipoClave)) {
                continue;
            }
            if (!clave.isEmpty()) {
                boolean porNombre = p.getClaveBusqueda().contains(clave);
                boolean porNumero = soloDigitos && coincideNumero(p, numero);
                if (!porNombre && !porNumero) {
                    continue;
                }
            }
            resultado.add(p);
        }
        return resultado;
    }

    /** Tipos distintos presentes en los datos, en orden alfabético: llena el Spinner de tipos. */
    public static List<String> tiposDisponibles(List<Pokemon> todos) {
        TreeSet<String> tipos = new TreeSet<>(java.text.Collator.getInstance(Locale.forLanguageTag("es-MX")));
        for (Pokemon p : todos) {
            tipos.addAll(p.getTipos());
        }
        return Collections.unmodifiableList(new ArrayList<>(tipos));
    }

    private static boolean tieneTipo(Pokemon p, String tipoClave) {
        for (String t : p.getTipos()) {
            if (Pokemon.normalizar(t).equals(tipoClave)) {
                return true;
            }
        }
        return false;
    }

    private static boolean coincideNumero(Pokemon p, String digitos) {
        try {
            return Integer.parseInt(digitos) == p.getNumero();
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
