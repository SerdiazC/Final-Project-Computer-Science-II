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
                "Se calculó la ruta más corta desde " + origen
                + " a cada vértice. La distancia es la suma de pesos de la ruta.");
        resultado.paso(new PasoGrafo(++contador[0],
                "Partimos de " + origen + ": su distancia es 0 porque ya estamos allí. "
                + "Los demás vértices comienzan sin ruta, hasta que se encuentre un camino."));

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

        resultado.paso(new PasoGrafo(++contador[0],
                resumenRutas(nombres, distancias, caminos, origen)));
        for (String linea : lineasExplicativas(nombres, distancias, caminos,
                origen)) {
            resultado.linea(linea);
        }
        for (String nombre : nombres) {
            if (distancias.get(nombre) < Double.POSITIVE_INFINITY) {
                resultado.resaltarVertice(nombre);
            }
        }
        if (destino != null && grafo.contieneVertice(destino)) {
            List<String> camino = caminos.get(destino);
            resultado.linea("Ruta más corta hasta " + destino + ": "
                    + (camino.isEmpty() ? "no hay forma de llegar desde " + origen
                            : UtilGrafos.unir(camino, " → ") + " (distancia "
                                    + UtilGrafos.numero(distancias.get(destino)) + ")"));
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
            resultado.linea("Advertencia: este grafo tiene aristas con peso negativo. "
                    + "Dijkstra solo garantiza el resultado con pesos de cero en adelante; "
                    + "use Bellman-Ford para estar seguro.");
        }
        return resultado;
    }

    /** Resumen del resultado final escrito para alguien que no conoce el algoritmo. */
    private static String resumenRutas(String[] nombres,
            Map<String, Double> distancias,
            Map<String, List<String>> caminos, String origen) {
        List<String> partes = new ArrayList<>();
        for (String nombre : nombres) {
            double distancia = distancias.get(nombre);
            if (nombre.equals(origen)) {
                partes.add(nombre + " = punto de partida (distancia 0)");
            } else if (Double.isInfinite(distancia)) {
                partes.add(nombre + " = sin ruta desde " + origen);
            } else {
                partes.add(nombre + " = " + UtilGrafos.numero(distancia)
                        + " (ruta " + UtilGrafos.unir(caminos.get(nombre), " → ") + ")");
            }
        }
        return "Resultado final: desde " + origen + ", " + UtilGrafos.unir(partes, "; ")
                + ". La distancia es la suma de los pesos de la ruta más corta.";
    }

    /** Explica en texto sencillo qué significa cada distancia calculada. */
    private static List<String> lineasExplicativas(String[] nombres,
            Map<String, Double> distancias,
            Map<String, List<String>> caminos, String origen) {
        List<String> lineas = new ArrayList<>();
        lineas.add("Cómo leer este resultado:");
        lineas.add("- La distancia es la menor suma de pesos de las aristas desde "
                + origen + " hasta ese vértice.");
        lineas.add("- La ruta es la secuencia de vértices que se recorre para lograrla.");
        lineas.add("- Sin ruta significa que no existe ningún camino desde " + origen + ".");
        for (String nombre : nombres) {
            double distancia = distancias.get(nombre);
            if (nombre.equals(origen)) {
                lineas.add(nombre + ": es el punto de partida; distancia 0, no hace falta recorrer nada.");
            } else if (Double.isInfinite(distancia)) {
                lineas.add(nombre + ": sin ruta; es imposible llegar desde " + origen + ".");
            } else {
                lineas.add(nombre + ": distancia mínima " + UtilGrafos.numero(distancia)
                        + "; ruta " + UtilGrafos.unir(caminos.get(nombre), " → ") + ".");
            }
        }
        return lineas;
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
        Map<String, List<String>> caminos = new HashMap<>();
        for (String nombre : nombres) {
            distancias.put(nombre, Double.POSITIVE_INFINITY);
        }
        distancias.put(origen, 0.0);

        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Bellman-Ford desde " + origen,
                "Se revisaron las conexiones para encontrar la ruta más corta desde "
                + origen + " a cada vértice.");
        resultado.paso(new PasoGrafo(++contador[0],
                "Partimos de " + origen + " con distancia 0. Los demás vértices están sin ruta "
                + "hasta que una conexión permita mejorarlos."));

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
                    + (cambios == 0
                            ? "ninguna distancia mejoró, así que el proceso terminó."
                            : cambios + (cambios == 1
                                    ? " distancia mejoró al revisar las conexiones."
                                    : " distancias mejoraron al revisar las conexiones.")));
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
                        "Se encontró un ciclo de peso negativo en " + a.getNombre()
                        + ": al dar una vuelta la distancia sigue bajando, "
                        + "por eso no hay un mínimo fijo."));
                break;
            }
        }

        for (String nombre : nombres) {
            caminos.put(nombre, cicloNegativo ? new ArrayList<>()
                    : reconstruir(predecesores, origen, nombre));
        }
        resultado.paso(new PasoGrafo(++contador[0], resumenRutas(nombres,
                distancias, caminos, origen)));
        for (String linea : lineasExplicativas(nombres, distancias, caminos,
                origen)) {
            resultado.linea(linea);
        }
        resultado.linea(cicloNegativo
                ? "Advertencia: hay un circuito con peso negativo. Al recorrerlo "
                        + "la distancia baja cada vez, así que algunas rutas no tienen un mínimo definido."
                : "No hay circuitos con peso negativo: las distancias mostradas son definitivas.");
        for (String nombre : nombres) {
            if (distancias.get(nombre) < Double.POSITIVE_INFINITY) {
                resultado.resaltarVertice(nombre);
            }
        }
        if (destino != null && grafo.contieneVertice(destino)) {
            List<String> camino = caminos.get(destino);
            resultado.linea("Ruta más corta hasta " + destino + ": "
                    + (camino.isEmpty() ? "no hay forma de llegar desde " + origen
                            : UtilGrafos.unir(camino, " → ") + " (distancia "
                                    + UtilGrafos.numero(distancias.get(destino)) + ")"));
            camino.forEach(resultado::resaltarVertice);
        }
        resultado.setMensaje(cicloNegativo
                ? "Bellman-Ford terminó: hay un circuito con peso negativo, "
                        + "por lo que algunas distancias no son definitivas."
                : "Se encontró la ruta más corta desde " + origen
                        + " a cada vértice. La distancia es la suma de pesos de la ruta.");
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
                "Se calculó la ruta más corta entre cada par de vértices. "
                + "En la matriz, las filas son el origen y las columnas el destino.");
        resultado.paso(new PasoGrafo(++contador[0],
                "Matriz inicial: distancias directas, sin usar otros vértices como intermedios."));
        resultado.matriz(matrizDistancias(nombres, distancias,
                "Matriz inicial (sin intermediarios)"));
        resultado.linea("Cómo leer este resultado:");
        resultado.linea("- Se buscó la ruta más corta entre cada par de vértices.");
        resultado.linea("- En la matriz, cada fila es el vértice de partida y cada columna el destino.");
        resultado.linea("- Cada casilla es la menor suma de pesos del camino; 'inf' significa que no hay ruta.");
        resultado.linea("- La diagonal vale 0 porque ir de un vértice a sí mismo no requiere recorrer aristas.");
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
                    "Se probó usar " + nombres[k] + " como intermedio: "
                    + (cambios == 0 ? "ninguna distancia mejoró."
                            : cambios + (cambios == 1 ? " distancia mejoró."
                                    : " distancias mejoraron.")))
                    .conVertice(nombres[k]));
            resultado.linea("Paso " + (k + 1) + ": se probó usar " + nombres[k]
                    + " como intermedio y "
                    + (cambios == 0 ? "ninguna ruta mejoró."
                            : cambios + (cambios == 1 ? " ruta mejoró."
                                    : " rutas mejoraron.")));
        }

        int elegida = Math.max(0, Math.min(seleccionado, n));
        resultado.matriz(matrizDistancias(nombres, instantaneas[elegida],
                elegida == 0 ? "Sin usar intermediarios"
                        : "Después de permitir " + nombres[elegida - 1]
                                + " como intermedio"));
        if (elegida != n) {
            resultado.matriz(matrizDistancias(nombres, instantaneas[n],
                    "Matriz final: menor distancia entre cada par"));
        }
        resultado.paso(new PasoGrafo(++contador[0],
                "Resultado final: se compararon todos los pares y se guardó la ruta "
                + "más corta de cada uno. En la matriz final, las filas son el origen, "
                + "las columnas el destino y cada valor es la suma de pesos del camino."));
        resultado.linea("Rutas mínimas entre pares:");
        int paresConRuta = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j || distancias[i][j] == Double.POSITIVE_INFINITY) {
                    continue;
                }
                paresConRuta++;
                List<String> camino = rutaFloyd(nombres, siguiente, i, j);
                resultado.linea("De " + nombres[i] + " a " + nombres[j]
                        + ": distancia " + UtilGrafos.numero(distancias[i][j])
                        + " siguiendo la ruta " + UtilGrafos.unir(camino, " → ") + ".");
            }
        }
        resultado.linea("De los " + (n * (n - 1)) + " pares de vértices distintos, "
                + paresConRuta + " tienen alguna ruta.");
        boolean fuertementeConexo = true;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (!alcance[i][j]) {
                    fuertementeConexo = false;
                }
            }
        }
        resultado.linea(fuertementeConexo
                ? "Desde cualquier vértice se puede llegar a cualquier otro "
                        + "(el grafo es fuertemente conexo)."
                : "No desde todo vértice se puede llegar a todos los demás; "
                        + "algunos pares no tienen ruta.");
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
