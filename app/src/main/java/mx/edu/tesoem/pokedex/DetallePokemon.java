package mx.edu.tesoem.pokedex;

/** Información del artículo de WikiDex que muestra la ficha flotante. */
public class DetallePokemon {

    private final String titulo;
    private final String descripcion;
    private final String urlImagen;   // puede ser null
    private final String urlPagina;

    public DetallePokemon(String titulo, String descripcion,
                          String urlImagen, String urlPagina) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.urlImagen = urlImagen;
        this.urlPagina = urlPagina;
    }

    public String getTitulo() { return titulo; }

    public String getDescripcion() { return descripcion; }

    public String getUrlImagen() { return urlImagen; }

    public String getUrlPagina() { return urlPagina; }
}
