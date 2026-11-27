package Model.grafos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Grafo simple con vértices identificados por nombre y aristas etiquetadas.
 * Sustituye al búfer GRAFO_RAM y al ModeloGrafoInterno del proyecto Python.
 */
public class Grafo {

    /** Vértices en orden de inserción. */
    private final LinkedHashMap<String, Vertice> vertices = new LinkedHashMap<>();
    /** Aristas en orden de inserción. */
    private final List<Arista> aristas = new ArrayList<>();
    /** true cuando las aristas se interpretan en sentido origen -> destino. */
    private boolean dirigido;

    public Grafo() {
        this(false);
    }

    public Grafo(boolean dirigido) {
        this.dirigido = dirigido;
    }

    public boolean isDirigido() {
        return dirigido;
    }

    public void setDirigido(boolean dirigido) {
        this.dirigido = dirigido;
    }

    public Map<String, Vertice> getVertices() {
        return vertices;
    }

    public List<Arista> getAristas() {
        return aristas;
    }

    public int numeroVertices() {
        return vertices.size();
    }

    public int numeroAristas() {
        return aristas.size();
    }

    public boolean contieneVertice(String nombre) {
        return vertices.containsKey(nombre);
    }

    public Vertice vertice(String nombre) {
        return vertices.get(nombre);
    }

    public boolean agregarVertice(String nombre, double x, double y) {
        if (nombre == null || nombre.isBlank() || vertices.containsKey(nombre)) {
            return false;
        }
        vertices.put(nombre, new Vertice(nombre, x, y));
        return true;
    }

    /** Genera vértices numerados desde 1, ubicados en círculo. */
    public int generarVertices(int cantidad) {
        return generarVertices(cantidad, "numeros");
    }

    /**
     * Genera vértices con nombres numéricos (1, 2, 3...) o por letras
     * (A, B, C...; después de Z continúa con AA, AB, ...) y los ubica en círculo.
     */
    public int generarVertices(int cantidad, String tipo) {
        boolean letras = "letras".equalsIgnoreCase(tipo);
        int creados = 0;
        int inicio = vertices.size() + 1;
        for (int i = 0; i < cantidad; i++) {
            int indice = inicio + i;
            String nombre = letras ? nombreLetra(indice) : String.valueOf(indice);
            if (agregarVertice(nombre, 50 + creados * 60, 50 + creados * 60)) {
                creados++;
            }
        }
        disponerEnCirculo();
        return creados;
    }

    /** Convierte un índice 1-based en A, B, ..., Z, AA, AB, ... */
    private static String nombreLetra(int indice) {
        StringBuilder nombre = new StringBuilder();
        int valor = indice;
        while (valor > 0) {
            valor--;
            nombre.insert(0, (char) ('A' + (valor % 26)));
            valor /= 26;
        }
        return nombre.toString();
    }

    public boolean eliminarVertice(String nombre) {
        if (!vertices.containsKey(nombre)) {
            return false;
        }
        vertices.remove(nombre);
        aristas.removeIf(a -> a.getOrigen().equals(nombre)
                || a.getDestino().equals(nombre));
        return true;
    }

    public boolean agregarArista(String nombre, String origen, String destino,
            double peso) {
        if (nombre == null || nombre.isBlank()
                || !vertices.containsKey(origen)
                || !vertices.containsKey(destino)) {
            return false;
        }
        aristas.add(new Arista(nombre, origen, destino, peso));
        return true;
    }

    public boolean eliminarArista(String nombre) {
        return aristas.removeIf(a -> a.getNombre().equals(nombre));
    }

    public Arista arista(String nombre) {
        for (Arista a : aristas) {
            if (a.getNombre().equals(nombre)) {
                return a;
            }
        }
        return null;
    }

    public void limpiar() {
        vertices.clear();
        aristas.clear();
    }

    /** @return copia independiente (para no destruir el grafo al operar). */
    public Grafo copia() {
        Grafo copia = new Grafo(dirigido);
        for (Vertice v : vertices.values()) {
            copia.vertices.put(v.getNombre(),
                    new Vertice(v.getNombre(), v.getX(), v.getY()));
        }
        for (Arista a : aristas) {
            copia.aristas.add(new Arista(a.getNombre(), a.getOrigen(),
                    a.getDestino(), a.getPeso()));
        }
        return copia;
    }

    /** @return nombres de los vértices vecinos, respetando la dirección. */
    public List<String> vecinos(String nombre) {
        List<String> resultado = new ArrayList<>();
        for (Arista a : aristas) {
            if (a.getOrigen().equals(nombre)) {
                resultado.add(a.getDestino());
            } else if (!dirigido && a.getDestino().equals(nombre)) {
                resultado.add(a.getOrigen());
            }
        }
        return resultado;
    }

    /** @return true si existe arista entre dos vértices (ambos sentidos). */
    public boolean hayArista(String a, String b) {
        for (Arista arista : aristas) {
            if (arista.conecta(a, b)) {
                return true;
            }
        }
        return false;
    }

    /** @return conjunto de pares canónicos de aristas, para operaciones. */
    public Set<String> clavesAristas() {
        Set<String> claves = new LinkedHashSet<>();
        for (Arista a : aristas) {
            claves.add(a.clave());
        }
        return claves;
    }

    /** @return índice de la arista por nombre, o -1. */
    public int indiceArista(String nombre) {
        for (int i = 0; i < aristas.size(); i++) {
            if (aristas.get(i).getNombre().equals(nombre)) {
                return i;
            }
        }
        return -1;
    }

    /** @return matriz de adyacencia 0/1 con los vértices en orden de inserción. */
    public int[][] matrizAdyacencia() {
        String[] nombres = vertices.keySet().toArray(new String[0]);
        int[][] matriz = new int[nombres.length][nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            for (int j = 0; j < nombres.length; j++) {
                if (hayArista(nombres[i], nombres[j])) {
                    matriz[i][j] = 1;
                }
            }
        }
        return matriz;
    }

    public String[] nombres() {
        return vertices.keySet().toArray(new String[0]);
    }

    /** Reubica los vértices en círculo (útil para grafos resultado). */
    public void disponerEnCirculo() {
        int n = vertices.size();
        int i = 0;
        for (Vertice v : vertices.values()) {
            double angulo = 2 * Math.PI * i / Math.max(n, 1) - Math.PI / 2;
            v.setX(Math.round(220 + 160 * Math.cos(angulo)));
            v.setY(Math.round(220 + 160 * Math.sin(angulo)));
            i++;
        }
    }

    /** Reubica los vértices en malla (productos de grafos). */
    public void disponerEnMalla() {
        int i = 0;
        for (Vertice v : vertices.values()) {
            v.setX(60 + (i % 6) * 140);
            v.setY(60 + (i / 6) * 120);
            i++;
        }
    }
}
