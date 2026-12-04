package mx.edu.tesoem.pokedex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

public class WikiDexParserTest {

    // Fragmento real de la página "Lista de Pokémon de la primera generación"
    private static final String WIKITEXTO =
            "{| class=\"tabla\"\n! Nº\n! Imagen\n! Nombre\n! Tipo\n! Japonés\n"
            + "|-\n| 0025\n<noinclude>| {{I|Pikachu|HOME}}</noinclude>\n| [[Pikachu]]\n"
            + "| {{t2|Eléctrico}}\n| ピカチュウ\n"
            + "|-\n| rowspan=\"2\" | 0019\n<noinclude>| {{I|Rattata|HOME}}</noinclude>\n"
            + "| [[Rattata]]\n| {{t2|Normal}}\n| コラッタ\n"
            + "|-\n<noinclude>| {{I|Rattata de Alola|HOME}}</noinclude>\n"
            + "| [[Rattata de Alola]]\n| {{t2|Siniestro}} {{t2|Normal}}\n| アローラコラッタ\n"
            + "|-\n| 0001\n| [[Bulbasaur]]\n| {{t2|Planta}} {{t2|Veneno}}\n| フシギダネ\n|}";

    @Test
    public void extraeNumeroNombreYTipos() {
        Map<Integer, Pokemon> r = new TreeMap<>();
        WikiDexParser.extraerPokemon(WIKITEXTO, r);

        assertEquals(3, r.size());
        assertEquals("Pikachu", r.get(25).getNombre());
        assertEquals(Arrays.asList("Eléctrico"), r.get(25).getTipos());
        assertEquals(Arrays.asList("Planta", "Veneno"), r.get(1).getTipos());
    }

    @Test
    public void ignoraFormasRegionalesSinNumero() {
        Map<Integer, Pokemon> r = new TreeMap<>();
        WikiDexParser.extraerPokemon(WIKITEXTO, r);
        r.values().forEach(p -> assertFalse(p.getNombre().contains("Alola")));
    }
}
