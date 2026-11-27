package Model.grafos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import Model.grafos.UtilGrafos.UnionFind;

/** Circuitos, árbol de expansión y conjuntos de corte (comunes a matrices y árboles). */
public final class AlgoritmosCircuitos {

    private AlgoritmosCircuitos() {
    }

    /** Información del árbol de expansión calculado con Kruskal. */
    public static class ArbolExpansion {
        public final List<Integer> ramas = new ArrayList<>();
        public final List<Integer> cuerdas = new ArrayList<>();
        public final List<Arista> aristasArbol = new ArrayList<>();
        public double pesoTotal;
        public boolean conexo;
    }

    /** Árbol de expansión mínimo o máximo mediante Kruskal. */
    public static ArbolExpansion expansion(Grafo grafo, boolean minimo) {
        ArbolExpansion resultado = new ArbolExpansion();
        String[] nombres = grafo.nombres();
        UnionFind uf = new UnionFind(nombres.length);
        Map<String, Integer> indice = new LinkedHashMap<>();
        for (int i = 0; i < nombres.length; i++) {
            indice.put(nombres[i], i);
        }

        List<Integer> orden = new ArrayList<>();
        for (int i = 0; i < grafo.numeroAristas(); i++) {
            Arista a = grafo.getAristas().get(i);
            if (!a.getOrigen().equals(a.getDestino())) {
                orden.add(i);
            }
        }
        orden.sort((i, j) -> {
            double pi = grafo.getAristas().get(i).getPeso();
            double pj = grafo.getAristas().get(j).getPeso();
            int comparacion = Double.compare(pi, pj);
            if (comparacion == 0) {
                comparacion = grafo.getAristas().get(i).getNombre()
                        .compareTo(grafo.getAristas().get(j).getNombre());
            }
            return minimo ? comparacion : -comparacion;
        });

        Set<String> vistos = new LinkedHashSet<>();
        for (int i : orden) {
            Arista a = grafo.getAristas().get(i);
            String clave = a.clave();
            if (vistos.contains(clave)) {
                resultado.cuerdas.add(i);
                continue;
            }
            vistos.add(clave);
            int u = indice.get(a.getOrigen());
            int v = indice.get(a.getDestino());
            if (uf.unir(u, v)) {
                resultado.ramas.add(i);
                resultado.aristasArbol.add(a);
                resultado.pesoTotal += a.getPeso();
            } else {
                resultado.cuerdas.add(i);
            }
        }
        resultado.conexo = resultado.ramas.size() == Math.max(0, nombres.length - 1);
        return resultado;
    }

    /** Busca todos los circuitos simples del grafo (DFS, sin repetir aristas). */
    public static List<List<Integer>> circuitos(Grafo grafo) {
        List<List<Integer>> resultado = new ArrayList<>();
        Set<String> deduplicados = new LinkedHashSet<>();
        String[] nombres = grafo.nombres();
        for (String inicio : nombres) {
            List<Integer> camino = new ArrayList<>();
            Set<String> visitados = new LinkedHashSet<>();
            visitados.add(inicio);
            dfsCircuitos(grafo, inicio, inicio, camino, visitados,
                    resultado, deduplicados);
        }
        resultado.sort(Comparator.comparingInt(List::size));
        return resultado;
    }

    private static void dfsCircuitos(Grafo grafo, String actual, String inicio,
            List<Integer> camino, Set<String> visitados,
            List<List<Integer>> resultado, Set<String> deduplicados) {
        if (camino.size() > grafo.numeroVertices()) {
            return;
        }
        for (int i = 0; i < grafo.numeroAristas(); i++) {
            Arista a = grafo.getAristas().get(i);
            String otro = null;
            if (a.getOrigen().equals(actual)) {
                otro = a.getDestino();
            } else if (a.getDestino().equals(actual)) {
                otro = a.getOrigen();
            }
            if (otro == null || camino.contains(i)) {
                continue;
            }
            if (otro.equals(inicio)) {
                if (camino.size() + 1 >= 2) {
                    List<Integer> copia = new ArrayList<>(camino);
                    copia.add(i);
                    List<Integer> clave = new ArrayList<>(copia);
                    Collections.sort(clave);
                    if (deduplicados.add(clave.toString())) {
                        resultado.add(copia);
                    }
                }
            } else if (!visitados.contains(otro)) {
                visitados.add(otro);
                camino.add(i);
                dfsCircuitos(grafo, otro, inicio, camino, visitados,
                        resultado, deduplicados);
                camino.remove(camino.size() - 1);
                visitados.remove(otro);
            }
        }
    }

    /** Circuitos fundamentales: camino único del árbol más la cuerda. */
    public static List<List<Integer>> circuitosFundamentales(Grafo grafo,
            List<Integer> ramas, List<Integer> cuerdas) {
        List<List<Integer>> resultado = new ArrayList<>();
        Set<String> nombres = new LinkedHashSet<>(grafo.getVertices().keySet());
        List<Arista> arbol = new ArrayList<>();
        for (int i : ramas) {
            arbol.add(grafo.getAristas().get(i));
        }
        for (int i : cuerdas) {
            Arista cuerda = grafo.getAristas().get(i);
            List<String> camino = UtilGrafos.bfsCamino(cuerda.getOrigen(),
                    cuerda.getDestino(), arbol, nombres);
            if (camino.isEmpty()) {
                continue;
            }
            List<Integer> circuito = new ArrayList<>();
            for (int k = 0; k + 1 < camino.size(); k++) {
                for (int j : ramas) {
                    Arista a = grafo.getAristas().get(j);
                    if (a.conecta(camino.get(k), camino.get(k + 1))) {
                        circuito.add(j);
                        break;
                    }
                }
            }
            circuito.add(i);
            resultado.add(circuito);
        }
        return resultado;
    }

    /** Conjuntos de corte minimales de tamaño 1..maxTamaraño. */
    public static List<List<Integer>> cortes(Grafo grafo, int maxTamano) {
        List<List<Integer>> cortes = new ArrayList<>();
        Set<String> nombres = new LinkedHashSet<>(grafo.getVertices().keySet());
        int limite = Math.min(maxTamano, grafo.numeroAristas());
        for (int tamaño = 1; tamaño <= limite; tamaño++) {
            for (int[] combinacion : UtilGrafos.combinaciones(
                    grafo.numeroAristas(), tamaño)) {
                List<Integer> eliminadas = new ArrayList<>();
                for (int indice : combinacion) {
                    eliminadas.add(indice);
                }
                if (esCorte(grafo, nombres, eliminadas)
                        && esMinimal(grafo, nombres, eliminadas, cortes)) {
                    cortes.add(eliminadas);
                }
            }
        }
        return cortes;
    }

    private static boolean esCorte(Grafo grafo, Set<String> nombres,
            List<Integer> eliminadas) {
        List<Arista> restantes = new ArrayList<>();
        for (int i = 0; i < grafo.numeroAristas(); i++) {
            if (!eliminadas.contains(i)) {
                restantes.add(grafo.getAristas().get(i));
            }
        }
        return !UtilGrafos.esConexo(nombres, restantes);
    }

    private static boolean esMinimal(Grafo grafo, Set<String> nombres,
            List<Integer> candidato, List<List<Integer>> anteriores) {
        for (List<Integer> corte : anteriores) {
            if (corte.size() < candidato.size()
                    && candidato.containsAll(corte)) {
                return false;
            }
        }
        return true;
    }

    /** Cortes fundamentales: una por cada rama del árbol de expansión. */
    public static List<List<Integer>> cortesFundamentales(Grafo grafo,
            List<Integer> ramas) {
        List<List<Integer>> resultado = new ArrayList<>();
        Set<String> nombres = new LinkedHashSet<>(grafo.getVertices().keySet());
        for (int rama : ramas) {
            Arista eliminada = grafo.getAristas().get(rama);
            List<Arista> restantes = new ArrayList<>();
            for (int i = 0; i < grafo.numeroAristas(); i++) {
                if (i != rama) {
                    restantes.add(grafo.getAristas().get(i));
                }
            }
            Set<String> componente = UtilGrafos.componente(
                    eliminada.getOrigen(), nombres, restantes);
            List<Integer> corte = new ArrayList<>();
            for (int i = 0; i < grafo.numeroAristas(); i++) {
                Arista a = grafo.getAristas().get(i);
                boolean dentro = componente.contains(a.getOrigen());
                boolean fuera = componente.contains(a.getDestino());
                if (dentro != fuera) {
                    corte.add(i);
                }
            }
            if (!corte.isEmpty()) {
                resultado.add(corte);
            }
        }
        return resultado;
    }

    /** Matriz binaria de un conjunto de circuitos/cortes vs. las aristas. */
    public static Matriz matrizConjuntos(String titulo,
            List<List<Integer>> conjuntos, Grafo grafo) {
        String[] filas = new String[conjuntos.size()];
        for (int i = 0; i < conjuntos.size(); i++) {
            filas[i] = titulo.startsWith("CC") ? "CC" + (i + 1) : "C" + (i + 1);
        }
        String[] columnas = new String[grafo.numeroAristas()];
        for (int i = 0; i < columnas.length; i++) {
            columnas[i] = grafo.getAristas().get(i).getNombre();
        }
        String[][] valores = new String[conjuntos.size()][columnas.length];
        for (int i = 0; i < conjuntos.size(); i++) {
            for (int j = 0; j < columnas.length; j++) {
                valores[i][j] = conjuntos.get(i).contains(j) ? "1" : "0";
            }
        }
        return new Matriz(titulo, filas, columnas, valores);
    }
}
