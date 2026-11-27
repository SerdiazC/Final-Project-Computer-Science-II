package Model.grafos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import Model.grafos.UtilGrafos.UnionFind;

/**
 * Algoritmos de rutas cortas: Dijkstra, Bellman-Ford y Floyd-Warshall.
 * Portados de los controladores del módulo de grafos de CienciasII-master.
 */
public final class AlgoritmosRutas {

    private AlgoritmosRutas() {
    }

    // ------------------------------------------------------------------
    // DIJKSTRA
    // ------------------------------------------------------------------

    /** Ejecuta Dijkstra desde un vértice y reconstruye la ruta al destino. */
    public static ResultadoGrafo dijkstra(Grafo grafo, String origen,
            String destino) {
        String[] nombres = grafo.nombres();
        if (!grafo.contieneVertice(origen)) {
            return ResultadoGrafo.informacion("Dijkstra",
                    "Error: vértice origen inválido.");
        }
        Map<String, Double> distancias = new HashMap<>();
        Map<String, String> predecesores = new HashMap<>();
        Map<String, List<String>> caminos = new LinkedHashMap<>();
        for (String nombre : nombres) {
            distancias.put(nombre, Double.POSITIVE_INFINITY);
            caminos.put(nombre, new ArrayList<>());
        }
        distancias.put(origen, 0.0);
        caminos.put(origen, new ArrayList<>(Arrays.asList(origen)));

        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Dijkstra desde " + origen,
                "Rutas mínimas desde " + origen + " calculadas con Dijkstra.");
        resultado.paso(new PasoGrafo(++contador[0],
                "Inicio desde vértice " + origen + ". Distancias iniciales: "
                + formatearDistancias(nombres, distancias)));

        // Cola de prioridad con el orden de inserción como desempate.
        PriorityQueue<String> cola = new PriorityQueue<>(Comparator
                .comparingDouble((String v) -> distancias.get(v))
                .thenComparing(v -> Arrays.asList(nombres).indexOf(v)));
        cola.add(origen);
        Set<String> visitados = new java.util.LinkedHashSet<>();

        boolean pesosNegativos = false;
        for (Arista a : grafo.getAristas()) {
            if (a.getPeso() < 0) {
                pesosNegativos = true;
            }
        }

        while (!cola.isEmpty()) {
            String actual = cola.poll();
            if (visitados.contains(actual)) {
                continue;
            }
            visitados.add(actual);
            for (Arista arista : grafo.getAristas()) {
                if (!arista.getOrigen().equals(actual)) {
                    continue;
                }
                String vecino = arista.getDestino();
                double nueva = distancias.get(actual) + arista.getPeso();
                List<String> camino = new ArrayList<>(
                        caminos.get(actual));
                camino.add(vecino);
                if (nueva < distancias.get(vecino)) {
                    distancias.put(vecino, nueva);
                    predecesores.put(vecino, actual);
                    caminos.put(vecino, camino);
                    cola.add(vecino);
                    resultado.paso(new PasoGrafo(++contador[0],
                            "Actualizar " + vecino + " desde " + actual
                            + " con peso " + UtilGrafos.numero(arista.getPeso())
                            + " → distancia " + UtilGrafos.numero(nueva)
                            + "; ruta " + UtilGrafos.unir(camino, " → "))
                            .conVertice(actual).conVertice(vecino)
                            .conArista(grafo.indiceArista(arista.getNombre())));
                } else if (Math.abs(nueva - distancias.get(vecino)) < 1e-9
                        && !visitados.contains(vecino)) {
                    resultado.paso(new PasoGrafo(++contador[0],
                            "Camino alternativo " + UtilGrafos.unir(camino, " → ")
                            + " con distancia " + UtilGrafos.numero(nueva)
                            + " (no mejora).").conVertice(vecino));
                } else if (visitados.contains(vecino)) {
                    resultado.paso(new PasoGrafo(++contador[0],
                            "Camino adicional hacia " + vecino
                            + " (ya visitado): " + UtilGrafos.numero(nueva)));
                }
            }
        }

        resultado.paso(new PasoGrafo(++contador[0], "=== RESULTADO FINAL === "
                + formatearDistancias(nombres, distancias)));
        resultado.linea("Distancias mínimas desde " + origen + ":");
        for (String nombre : nombres) {
            List<String> camino = caminos.get(nombre);
            String texto = camino.isEmpty() ? "sin ruta"
                    : UtilGrafos.unir(camino, " → ");
            resultado.linea(nombre + ": " + UtilGrafos.numero(distancias.get(nombre))
                    + "  (" + texto + ")");
            if (distancias.get(nombre) < Double.POSITIVE_INFINITY) {
                resultado.resaltarVertice(nombre);
            }
        }
        if (destino != null && grafo.contieneVertice(destino)) {
            List<String> camino = caminos.get(destino);
            resultado.linea("Ruta a " + destino + ": "
                    + (camino.isEmpty() ? "no alcanzable"
                            : UtilGrafos.unir(camino, " → ")));
            camino.forEach(resultado::resaltarVertice);
            for (int i = 0; i + 1 < camino.size(); i++) {
                for (Arista a : grafo.getAristas()) {
                    if (a.conecta(camino.get(i), camino.get(i + 1))) {
                        resultado.resaltarArista(grafo.indiceArista(a.getNombre()));
                        break;
                    }
                }
            }
        }
        if (pesosNegativos) {
            resultado.linea("Advertencia: Dijkstra requiere pesos no negativos.");
        }
        return resultado;
    }

    private static String formatearDistancias(String[] nombres,
            Map<String, Double> distancias) {
        List<String> piezas = new ArrayList<>();
        for (String nombre : nombres) {
            piezas.add(nombre + ":" + UtilGrafos.numero(distancias.get(nombre)));
        }
        return "{" + UtilGrafos.unir(piezas, ", ") + "}";
    }

    // ------------------------------------------------------------------
    // BELLMAN-FORD
    // ------------------------------------------------------------------

    /** Bellman-Ford con relajación clásica y detección de ciclo negativo. */
    public static ResultadoGrafo bellmanFord(Grafo grafo, String origen,
            String destino) {
        if (!grafo.contieneVertice(origen)) {
            return ResultadoGrafo.informacion("Bellman-Ford",
                    "Error: vértice origen inválido.");
        }
        String[] nombres = grafo.nombres();
        int n = nombres.length;
        Map<String, Double> distancias = new HashMap<>();
        Map<String, String> predecesores = new HashMap<>();
        for (String nombre : nombres) {
            distancias.put(nombre, Double.POSITIVE_INFINITY);
        }
        distancias.put(origen, 0.0);

        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Bellman-Ford desde " + origen,
                "Algoritmo de Bellman-Ford ejecutado.");
        resultado.paso(new PasoGrafo(++contador[0],
                "Iteración 0 (inicial): "
                + formatearDistancias(nombres, distancias)));

        for (int iteracion = 1; iteracion <= n - 1; iteracion++) {
            int cambios = 0;
            for (Arista a : aristasRelajables(grafo)) {
                double desde = distancias.get(a.getOrigen());
                if (desde == Double.POSITIVE_INFINITY) {
                    continue;
                }
                double candidato = desde + a.getPeso();
                if (candidato < distancias.get(a.getDestino())) {
                    distancias.put(a.getDestino(), candidato);
                    predecesores.put(a.getDestino(), a.getOrigen());
                    cambios++;
                    resultado.paso(new PasoGrafo(++contador[0],
                            "Iteración " + iteracion + ": " + a.getOrigen()
                            + " + " + UtilGrafos.numero(a.getPeso()) + " → "
                            + a.getDestino() + " = " + UtilGrafos.numero(candidato))
                            .conVertice(a.getDestino())
                            .conArista(grafo.indiceArista(a.getNombre())));
                }
            }
            resultado.linea("Iteración " + iteracion + ": "
                    + formatearDistancias(nombres, distancias)
                    + " (" + cambios + " mejoras)");
            if (cambios == 0) {
                break;
            }
        }

        boolean cicloNegativo = false;
        for (Arista a : aristasRelajables(grafo)) {
            double desde = distancias.get(a.getOrigen());
            if (desde != Double.POSITIVE_INFINITY
                    && desde + a.getPeso() < distancias.get(a.getDestino())) {
                cicloNegativo = true;
                resultado.paso(new PasoGrafo(++contador[0],
                        "Ciclo de peso negativo detectado en " + a.getNombre()));
                break;
            }
        }

        resultado.linea("Resultado final: "
                + formatearDistancias(nombres, distancias));
        resultado.linea("Ciclo negativo: " + (cicloNegativo ? "sí" : "no"));
        resultado.linea("Rutas mínimas desde " + origen + ":");
        for (String nombre : nombres) {
            List<String> camino = cicloNegativo ? new ArrayList<>()
                    : reconstruir(predecesores, origen, nombre);
            String texto = camino.isEmpty() ? "sin ruta"
                    : UtilGrafos.unir(camino, " → ");
            resultado.linea(nombre + ": " + UtilGrafos.numero(distancias.get(nombre))
                    + "  (" + texto + ")");
        }
        for (String nombre : nombres) {
            if (distancias.get(nombre) < Double.POSITIVE_INFINITY) {
                resultado.resaltarVertice(nombre);
            }
        }
        if (destino != null && grafo.contieneVertice(destino)) {
            List<String> camino = reconstruir(predecesores, origen, destino);
            resultado.linea("Ruta a " + destino + ": "
                    + (camino.isEmpty() ? "-" : UtilGrafos.unir(camino, " ← ")));
            camino.forEach(resultado::resaltarVertice);
        }
        if (cicloNegativo) {
            resultado.linea("No existe una distancia mínima bien definida "
                    + "para los vértices afectados por el ciclo negativo.");
        }
        resultado.setMensaje(cicloNegativo
                ? "Bellman-Ford terminó: se detectó un ciclo de peso negativo."
                : "Rutas mínimas desde " + origen
                        + " calculadas con Bellman-Ford.");
        return resultado;
    }

    /** Devuelve las aristas en ambos sentidos cuando el grafo no es dirigido. */
    private static List<Arista> aristasRelajables(Grafo grafo) {
        List<Arista> resultado = new ArrayList<>();
        for (Arista a : grafo.getAristas()) {
            resultado.add(a);
            if (!grafo.isDirigido()) {
                resultado.add(new Arista(a.getNombre(), a.getDestino(),
                        a.getOrigen(), a.getPeso()));
            }
        }
        return resultado;
    }

    private static List<String> reconstruir(Map<String, String> predecesores,
            String origen, String destino) {
        List<String> camino = new ArrayList<>();
        String actual = destino;
        int guardia = 0;
        while (actual != null && guardia++ < 1000) {
            camino.add(0, actual);
            if (actual.equals(origen)) {
                break;
            }
            actual = predecesores.get(actual);
        }
        if (camino.isEmpty() || !camino.get(0).equals(origen)) {
            return new ArrayList<>();
        }
        return camino;
    }

    // ------------------------------------------------------------------
    // FLOYD-WARSHALL
    // ------------------------------------------------------------------

    /** Floyd-Warshall con matrices por iteración y selección de intermedio. */
    public static ResultadoGrafo floydWarshall(Grafo grafo, int seleccionado) {
        String[] nombres = grafo.nombres();
        int n = nombres.length;
        double[][] distancias = new double[n][n];
        boolean[][] alcance = new boolean[n][n];
        int[][] siguiente = new int[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(distancias[i], Double.POSITIVE_INFINITY);
            Arrays.fill(siguiente[i], -1);
            distancias[i][i] = 0;
            alcance[i][i] = true;
            siguiente[i][i] = i;
        }
        Map<String, Integer> indice = new HashMap<>();
        for (int i = 0; i < n; i++) {
            indice.put(nombres[i], i);
        }
        for (Arista a : grafo.getAristas()) {
            Integer i = indice.get(a.getOrigen());
            Integer j = indice.get(a.getDestino());
            if (i == null || j == null) {
                continue;
            }
            alcance[i][j] = true;
            if (!grafo.isDirigido()) {
                alcance[j][i] = true;
            }
            if (a.getPeso() < distancias[i][j]) {
                distancias[i][j] = a.getPeso();
                siguiente[i][j] = j;
            }
            if (!grafo.isDirigido() && a.getPeso() < distancias[j][i]) {
                distancias[j][i] = a.getPeso();
                siguiente[j][i] = i;
            }
        }

        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("matrices",
                "Floyd-Warshall",
                "Rutas mínimas entre todos los pares calculadas.");
        resultado.paso(new PasoGrafo(++contador[0], "Matriz Inicial"));
        resultado.matriz(matrizDistancias(nombres, distancias, "Iteración 0"));
        double[][][] instantaneas = new double[n + 1][][];
        instantaneas[0] = UtilGrafos.copiarDouble(distancias);

        for (int k = 0; k < n; k++) {
            int cambios = 0;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (alcance[i][k] && alcance[k][j]) {
                        double candidato = distancias[i][k] + distancias[k][j];
                        if (candidato < distancias[i][j]) {
                            distancias[i][j] = candidato;
                            alcance[i][j] = true;
                            siguiente[i][j] = siguiente[i][k];
                            cambios++;
                        }
                    }
                }
            }
            instantaneas[k + 1] = UtilGrafos.copiarDouble(distancias);
            resultado.paso(new PasoGrafo(++contador[0],
                    "Usando " + nombres[k] + " como intermediario: "
                    + cambios + " distancias mejoradas.")
                    .conVertice(nombres[k]));
            resultado.linea("k=" + (k + 1) + " (" + nombres[k] + "): "
                    + cambios + " mejoras");
        }

        int elegida = Math.max(0, Math.min(seleccionado, n));
        resultado.matriz(matrizDistancias(nombres, instantaneas[elegida],
                "Usando " + (elegida == 0 ? "ningún intermediario"
                        : nombres[elegida - 1]) + " como intermediario"));
        if (elegida != n) {
            resultado.matriz(matrizDistancias(nombres, instantaneas[n],
                    "Matriz Final"));
        }
        resultado.linea("Rutas mínimas entre pares (distancia):");
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j || distancias[i][j] == Double.POSITIVE_INFINITY) {
                    continue;
                }
                List<String> camino = rutaFloyd(nombres, siguiente, i, j);
                resultado.linea(nombres[i] + " → " + nombres[j] + ": "
                        + UtilGrafos.numero(distancias[i][j]) + "  ("
                        + UtilGrafos.unir(camino, " → ") + ")");
            }
        }
        boolean fuertementeConexo = true;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (!alcance[i][j]) {
                    fuertementeConexo = false;
                }
            }
        }
        resultado.linea("Grafo fuertemente conexo: "
                + (fuertementeConexo ? "sí" : "no"));
        return resultado;
    }

    /** Reconstruye la ruta mínima de Floyd-Warshall con la matriz siguiente. */
    private static List<String> rutaFloyd(String[] nombres, int[][] siguiente,
            int origen, int destino) {
        List<String> camino = new ArrayList<>();
        if (siguiente[origen][destino] < 0) {
            return camino;
        }
        camino.add(nombres[origen]);
        int actual = origen;
        while (actual != destino) {
            actual = siguiente[actual][destino];
            if (actual < 0 || camino.size() > nombres.length) {
                return new ArrayList<>();
            }
            camino.add(nombres[actual]);
        }
        return camino;
    }

    private static Matriz matrizDistancias(String[] nombres, double[][] valores,
            String titulo) {
        String[][] texto = new String[valores.length][valores.length];
        for (int i = 0; i < valores.length; i++) {
            for (int j = 0; j < valores[i].length; j++) {
                texto[i][j] = UtilGrafos.numero(valores[i][j]);
            }
        }
        return new Matriz(titulo, nombres, nombres, texto);
    }
}
