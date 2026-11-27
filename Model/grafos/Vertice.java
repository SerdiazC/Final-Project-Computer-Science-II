package Model.grafos;

/**
 * Vértice de un grafo: nombre visible y posición en el lienzo.
 * Equivale al "VerticeVisual" del proyecto de Python, sin la parte de Qt.
 */
public class Vertice {

    /** Identificador único del vértice dentro de su grafo. */
    private final String nombre;
    /** Coordenada horizontal en el lienzo. */
    private double x;
    /** Coordenada vertical en el lienzo. */
    private double y;

    public Vertice(String nombre, double x, double y) {
        this.nombre = nombre;
        this.x = x;
        this.y = y;
    }

    public String getNombre() {
        return nombre;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
