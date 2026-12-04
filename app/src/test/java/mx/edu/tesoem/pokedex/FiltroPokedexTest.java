package mx.edu.tesoem.pokedex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class FiltroPokedexTest {

    private final List<Pokemon> datos = Arrays.asList(
            new Pokemon(1, "Bulbasaur", Arrays.asList("Planta", "Veneno")),
            new Pokemon(25, "Pikachu", Arrays.asList("Eléctrico")),
            new Pokemon(26, "Raichu", Arrays.asList("Eléctrico")),
            new Pokemon(122, "Mr. Mime", Arrays.asList("Psíquico", "Hada")));

    @Test
    public void sinFiltrosDevuelveTodos() {
        assertEquals(4, FiltroPokedex.filtrar(datos, "", null).size());
    }

    @Test
    public void buscaPorParteDelNombreSinAcentosNiMayusculas() {
        List<Pokemon> r = FiltroPokedex.filtrar(datos, "CHU", null);
        assertEquals(2, r.size()); // Pikachu y Raichu
    }

    @Test
    public void buscaPorNumeroConOSinAlmohadilla() {
        assertEquals("Pikachu", FiltroPokedex.filtrar(datos, "25", null).get(0).getNombre());
        assertEquals("Pikachu", FiltroPokedex.filtrar(datos, "#0025", null).get(0).getNombre());
    }

    @Test
    public void filtraPorTipoIgnorandoAcentos() {
        assertEquals(2, FiltroPokedex.filtrar(datos, "", "electrico").size());
        assertEquals(1, FiltroPokedex.filtrar(datos, "", "Psíquico").size());
    }

    @Test
    public void combinaTextoYTipo() {
        List<Pokemon> r = FiltroPokedex.filtrar(datos, "rai", "Eléctrico");
        assertEquals(1, r.size());
        assertEquals("Raichu", r.get(0).getNombre());
        assertTrue(FiltroPokedex.filtrar(datos, "rai", "Planta").isEmpty());
    }

    @Test
    public void tiposDisponiblesSinRepetidosYOrdenados() {
        List<String> tipos = FiltroPokedex.tiposDisponibles(datos);
        assertEquals(Arrays.asList("Eléctrico", "Hada", "Planta", "Psíquico", "Veneno"), tipos);
    }
}
