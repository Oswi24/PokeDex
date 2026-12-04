package mx.edu.tesoem.pokedex;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte el wikitexto de las tablas "Lista de Pokémon de la … generación" de
 * WikiDex en objetos Pokemon. Java puro: se prueba con JUnit sin emulador.
 */
public final class WikiDexParser {

    // Fila de la tabla:  | 0025   o   | rowspan="2" | 0019
    private static final Pattern NUMERO = Pattern.compile(
            "^\\|(?:[^|\\n]*\\|)?\\s*(\\d{4})\\s*$", Pattern.MULTILINE);
    // Celda del nombre:  | [[Pikachu]]
    private static final Pattern NOMBRE = Pattern.compile(
            "^\\|(?:[^|\\n\\[]*\\|)?\\s*\\[\\[([^\\]|]+)", Pattern.MULTILINE);
    // Plantilla de tipo:  {{t2|Eléctrico}}
    private static final Pattern TIPO = Pattern.compile("\\{\\{t2\\|([^}|]+)\\}\\}");

    private WikiDexParser() {
    }

    /** Agrega a "destino" (clave = número nacional) cada especie encontrada en el wikitexto. */
    public static void extraerPokemon(String wikitexto, Map<Integer, Pokemon> destino) {
        for (String fila : wikitexto.split("\n\\|-")) {
            Matcher numero = NUMERO.matcher(fila);
            Matcher nombre = NOMBRE.matcher(fila);
            if (!numero.find() || !nombre.find()) {
                continue; // encabezado o forma regional (sin número propio)
            }
            List<String> tipos = new ArrayList<>();
            Matcher tipo = TIPO.matcher(fila);
            while (tipo.find()) {
                tipos.add(tipo.group(1).trim());
            }
            int n = Integer.parseInt(numero.group(1));
            destino.put(n, new Pokemon(n, nombre.group(1).trim(), tipos));
        }
    }
}
