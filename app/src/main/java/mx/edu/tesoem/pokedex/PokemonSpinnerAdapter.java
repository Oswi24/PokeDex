package mx.edu.tesoem.pokedex;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.R.attr;
import com.google.android.material.color.MaterialColors;

import java.util.List;

/**
 * Adaptador del Spinner de Pokémon. getView() dibuja el elemento elegido (Spinner
 * cerrado) y getDropDownView() cada fila de la lista desplegable. La posición 0
 * es siempre el "marcador" (texto guía) y no se puede elegir.
 */
public class PokemonSpinnerAdapter extends ArrayAdapter<Pokemon> {

    private final LayoutInflater inflador;

    public PokemonSpinnerAdapter(@NonNull Context contexto, @NonNull List<Pokemon> pokemon) {
        super(contexto, R.layout.item_spinner_seleccion, pokemon);
        inflador = LayoutInflater.from(contexto);
    }

    @NonNull
    @Override
    public View getView(int posicion, View reciclada, @NonNull ViewGroup padre) {
        TextView texto = (TextView) (reciclada != null
                ? reciclada
                : inflador.inflate(R.layout.item_spinner_seleccion, padre, false));
        Pokemon p = getItem(posicion);
        if (p == null || p.esMarcador()) {
            texto.setText(p != null ? p.getNombre() : "");
            texto.setTextColor(MaterialColors.getColor(texto, attr.colorOnSurfaceVariant));
        } else {
            texto.setText(getContext().getString(R.string.formato_seleccion,
                    p.getNumeroFormateado(), p.getNombre()));
            texto.setTextColor(MaterialColors.getColor(texto, attr.colorOnSurface));
        }
        return texto;
    }

    @Override
    public View getDropDownView(int posicion, View reciclada, @NonNull ViewGroup padre) {
        View fila = reciclada;
        FilaHolder h;
        if (fila == null) {
            fila = inflador.inflate(R.layout.item_spinner_lista, padre, false);
            h = new FilaHolder(fila);
            fila.setTag(h);
        } else {
            h = (FilaHolder) fila.getTag();
        }
        Pokemon p = getItem(posicion);
        if (p == null || p.esMarcador()) {
            h.numero.setText("");
            h.nombre.setText(p != null ? p.getNombre() : "");
            h.tipos.setVisibility(View.GONE);
        } else {
            h.numero.setText(p.getNumeroFormateado());
            h.nombre.setText(p.getNombre());
            h.tipos.setText(String.join(" · ", p.getTipos()));
            h.tipos.setVisibility(View.VISIBLE);
        }
        return fila;
    }

    @Override
    public boolean isEnabled(int posicion) {
        return posicion != 0;
    }

    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    private static class FilaHolder {
        final TextView numero, nombre, tipos;

        FilaHolder(View fila) {
            numero = fila.findViewById(R.id.textoNumeroFila);
            nombre = fila.findViewById(R.id.textoNombreFila);
            tipos = fila.findViewById(R.id.textoTiposFila);
        }
    }
}
