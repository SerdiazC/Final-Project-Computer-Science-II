package Model.grafos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Utilidades compartidas por los algoritmos de grafos. */
public final class UtilGrafos {

    private UtilGrafos() {
    }

    /** Unión-encontrar con compresión de caminos y unión por rango. */
    public static class UnionFind {
        private final int[] padre;
        private final int[] rango;

        public UnionFind(int n) {
            padre = new int[n];
            rango = new int[n];
            for (int i = 0; i < n; i++) {
                padre[i] = i;
            }
        }

        public int encontrar(int x) {
            if (padre[x] != x) {
                padre[x] = encontrar(padre[x]);
            }
            return padre[x];
        }

        public boolean unir(int a, int b) {
            int ra = encontrar(a);
            int rb = encontrar(b);
            if (ra == rb) {
                return false;
            }
            if (rango[ra] < rango[rb]) {
                padre[ra] = rb;
            } else if (rango[ra] > rango[rb]) {
                padre[rb] = ra;
            } else {
                padre[rb] = ra;
                rango[ra]++;
            }
            return true;
        }
    }

    /** Formaliza un número para mostrarlo sin el sufijo ".0". */
    public static String numero(double valor) {
        if (Double.isInfinite(valor)) {
            return "inf";
        }
        if (Double.isNaN(valor)) {
            return "—";
        }
        if (Math.abs(valor - Math.rint(valor)) < 1e-9) {
            return String.valueOf((long) Math.rint(valor));
        }
        return String.valueOf(Math.round(valor * 1000.0) / 1000.0);
    }

    /** Devuelve la lista de vértices de un camino BFS entre dos vértices. */
    public static List<String> bfsCamino(String inicio, String fin,
            List<Arista> aristas, Set<String> nombres) {
        Map<String, String> previo = new HashMap<>();
        Deque<String> cola = new ArrayDeque<>();
        Set<String> visitados = new LinkedHashSet<>();
        cola.add(inicio);
        visitados.add(inicio);
        while (!cola.isEmpty()) {
            String actual = cola.poll();
            if (actual.equals(fin)) {
                break;
            }
            for (Arista a : aristas) {
                String otro = null;
                if (a.getOrigen().equals(actual) && nombres.contains(a.getDestino())) {
                    otro = a.getDestino();
                } else if (a.getDestino().equals(actual)
                        && nombres.contains(a.getOrigen())) {
                    otro = a.getOrigen();
                }
                if (otro != null && !visitados.contains(otro)) {
                    visitados.add(otro);
                    previo.put(otro, actual);
                    cola.add(otro);
                }
            }
        }
        if (!visitados.contains(fin)) {
            return new ArrayList<>();
        }
        List<String> camino = new ArrayList<>();
        String actual = fin;
        while (actual != null) {
            camino.add(0, actual);
            actual = previo.get(actual);
        }
        return camino;
    }

    /** Comprueba conexidad sobre un conjunto de vértices y aristas. */
    public static boolean esConexo(Set<String> nombres, List<Arista> aristas) {
        if (nombres.size() <= 1) {
            return true;
        }
        if (aristas.isEmpty()) {
            return false;
        }
        String inicio = nombres.iterator().next();
        Set<String> visitados = new LinkedHashSet<>();
        Deque<String> cola = new ArrayDeque<>();
        cola.add(inicio);
        visitados.add(inicio);
        while (!cola.isEmpty()) {
            String actual = cola.poll();
            for (Arista a : aristas) {
                String otro = null;
                if (a.getOrigen().equals(actual)) {
                    otro = a.getDestino();
                } else if (a.getDestino().equals(actual)) {
                    otro = a.getOrigen();
                }
                if (otro != null && nombres.contains(otro)
                        && !visitados.contains(otro)) {
                    visitados.add(otro);
                    cola.add(otro);
                }
            }
        }
        return visitados.size() == nombres.size();
    }

    /** Componente alcanzable desde un vértice usando las aristas dadas. */
    public static Set<String> componente(String inicio, Set<String> nombres,
            List<Arista> aristas) {
        Set<String> alcanzables = new LinkedHashSet<>();
        Deque<String> cola = new ArrayDeque<>();
        cola.add(inicio);
        alcanzables.add(inicio);
        while (!cola.isEmpty()) {
            String actual = cola.poll();
            for (Arista a : aristas) {
                String otro = null;
                if (a.getOrigen().equals(actual)) {
                    otro = a.getDestino();
                } else if (a.getDestino().equals(actual)) {
                    otro = a.getOrigen();
                }
                if (otro != null && nombres.contains(otro)
                        && !alcanzables.contains(otro)) {
                    alcanzables.add(otro);
                    cola.add(otro);
                }
            }
        }
        return alcanzables;
    }

    /** Genera todas las combinaciones de índices de tamaño k. */
    public static List<int[]> combinaciones(int total, int k) {
        List<int[]> resultado = new ArrayList<>();
        int[] actual = new int[k];
        combinar(0, 0, total, k, actual, resultado);
        return resultado;
    }

    private static void combinar(int inicio, int profundidad, int total, int k,
            int[] actual, List<int[]> resultado) {
        if (profundidad == k) {
            resultado.add(Arrays.copyOf(actual, k));
            return;
        }
        for (int i = inicio; i <= total - (k - profundidad); i++) {
            actual[profundidad] = i;
            combinar(i + 1, profundidad + 1, total, k, actual, resultado);
        }
    }

    /** Une una lista de nombres con el separador indicado. */
    public static String unir(List<String> valores, String separador) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < valores.size(); i++) {
            if (i > 0) {
                texto.append(separador);
            }
            texto.append(valores.get(i));
        }
        return texto.toString();
    }

    /** Copia una matriz bidimensional de enteros. */
    public static int[][] copiar(int[][] original) {
        int[][] copia = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            copia[i] = Arrays.copyOf(original[i], original[i].length);
        }
        return copia;
    }

    /** Copia una matriz bidimensional de booleanos. */
    public static boolean[][] copiarBoolean(boolean[][] original) {
        boolean[][] copia = new boolean[original.length][];
        for (int i = 0; i < original.length; i++) {
            copia[i] = Arrays.copyOf(original[i], original[i].length);
        }
        return copia;
    }

    /** Copia una matriz bidimensional de doubles. */
    public static double[][] copiarDouble(double[][] original) {
        double[][] copia = new double[original.length][];
        for (int i = 0; i < original.length; i++) {
            copia[i] = Arrays.copyOf(original[i], original[i].length);
        }
        return copia;
    }
}
