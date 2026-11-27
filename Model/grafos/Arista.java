package Model.grafos;

/**
 * Arista de un grafo. El nombre actúa como identificador (en el editor de
 * Python las claves de operación son (nombre, par de vértices)).
 */
public class Arista {

    /** Nombre/etiqueta de la arista (e0, e1, ...). */
    private final String nombre;
    /** Nombre del vértice de origen. */
    private String origen;
    /** Nombre del vértice de destino. */
    private String destino;
    /** Peso de la arista (1 por defecto). */
    private double peso;

    public Arista(String nombre, String origen, String destino, double peso) {
        this.nombre = nombre;
        this.origen = origen;
        this.destino = destino;
        this.peso = peso;
    }

    public String getNombre() {
        return nombre;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public double getPeso() {
        return peso;
    }

    public void setPeso(double peso) {
        this.peso = peso;
    }

    /** @return par canónico de extremos, usado como clave en las operaciones. */
    public String clave() {
        return emenos(origen, destino);
    }

    /** @return par ordenado de extremos en sentido origen-destino. */
    public String claveDirigida() {
        return origen + "\u2192" + destino;
    }

    private static String emenos(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }

    /** Determina si dos vértices son los extremos de esta arista (ambos sentidos). */
    public boolean conecta(String a, String b) {
        return (origen.equals(a) && destino.equals(b))
                || (origen.equals(b) && destino.equals(a));
    }

    @Override
    public String toString() {
        return nombre + "(" + origen + "," + destino + ")";
    }
}
