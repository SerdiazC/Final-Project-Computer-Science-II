package Model.grafos;

import java.util.ArrayList;
import java.util.List;

/** Paso documentado de un algoritmo de grafos (para el panel de proceso). */
public class PasoGrafo {

    private final int numero;
    private final String descripcion;
    private final List<String> vertices = new ArrayList<>();
    private final List<Integer> aristas = new ArrayList<>();

    public PasoGrafo(int numero, String descripcion) {
        this.numero = numero;
        this.descripcion = descripcion;
    }

    public PasoGrafo conVertice(String nombre) {
        vertices.add(nombre);
        return this;
    }

    public PasoGrafo conArista(int indice) {
        aristas.add(indice);
        return this;
    }

    public int getNumero() {
        return numero;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public List<String> getVertices() {
        return vertices;
    }

    public List<Integer> getAristas() {
        return aristas;
    }
}
