package Model.grafos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Coloreado de vértices (backtracking + polinomio cromático) y de aristas
 * (greedy), portado de vistaOperaciones/coloreado.py.
 */
public final class AlgoritmosColoreado {

    /** Paleta de 10 colores usada en el módulo de Python. */
    public static final String[] PALETA = {
        "#e63946", "#457b9d", "#ffb703", "#7209b7", "#2d6a4f",
        "#fb8500", "#4361ee", "#f72585", "#52b788", "#a8dadc"
    };

    private static final int LIMITE_POLINOMIO = 18;

    private AlgoritmosColoreado() {
    }

    /** Colorea vértices con el menor número de colores posible. */
    public static ResultadoGrafo vertices(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            return ResultadoGrafo.informacion("Coloreado de vértices",
                    "El grafo no contiene vértices.");
        }
        String[] nombres = grafo.nombres();
        boolean[][] ady = adyacencia(grafo);
        int[] colores = new int[nombres.length];
        Arrays.fill(colores, -1);
        boolean[] encontrado = {false};
        for (int maximo = 1; maximo <= nombres.length && !encontrado[0]; maximo++) {
            Arrays.fill(colores, -1);
            encontrado[0] = colorear(0, maximo, ady, colores);
        }
        int cromático = 0;
        for (int color : colores) {
            cromático = Math.max(cromático, color + 1);
        }

        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Coloreado de vértices",
                "Número Cromático χ(G): " + cromático);
        resultado.linea("Número Cromático χ(G): " + cromático);
        for (int i = 0; i < nombres.length; i++) {
            resultado.color(nombres[i], colores[i]);
            resultado.resaltarVertice(nombres[i]);
            resultado.linea(nombres[i] + " → color " + (colores[i] + 1)
                    + " (" + PALETA[colores[i] % PALETA.length] + ")");
        }
        resultado.linea("");
        if (grafo.numeroAristas() > LIMITE_POLINOMIO) {
            resultado.linea("Polinomio Cromático P(G, k): "
                    + "(omitido: el grafo supera " + LIMITE_POLINOMIO
                    + " aristas)");
        } else {
            Map<Integer, Long> polinomio = polinomioCromatico(ady);
            resultado.linea("Polinomio Cromático P(G, k):");
            resultado.linea(formatearPolinomio(polinomio));
        }
        return resultado;
    }

    private static boolean colorear(int indice, int maximo, boolean[][] ady,
            int[] colores) {
        if (indice == colores.length) {
            return true;
        }
        for (int color = 0; color < maximo; color++) {
            boolean valido = true;
            for (int otro = 0; otro < colores.length; otro++) {
                if (ady[indice][otro] && colores[otro] == color) {
                    valido = false;
                    break;
                }
            }
            if (valido) {
                colores[indice] = color;
                if (colorear(indice + 1, maximo, ady, colores)) {
                    return true;
                }
                colores[indice] = -1;
            }
        }
        return false;
    }

    /** Colorea aristas de forma greedy con el menor índice cromático posible. */
    public static ResultadoGrafo aristas(Grafo grafo) {
        if (grafo.numeroAristas() == 0) {
            return ResultadoGrafo.informacion("Coloreado de aristas",
                    "El grafo no tiene aristas para colorear.");
        }
        int[] colores = new int[grafo.numeroAristas()];
        Arrays.fill(colores, -1);
        for (int i = 0; i < colores.length; i++) {
            Set<Integer> usados = new java.util.LinkedHashSet<>();
            Arista actual = grafo.getAristas().get(i);
            for (int j = 0; j < colores.length; j++) {
                if (colores[j] < 0) {
                    continue;
                }
                Arista otra = grafo.getAristas().get(j);
                if (compartenVertice(actual, otra)) {
                    usados.add(colores[j]);
                }
            }
            int color = 0;
            while (usados.contains(color)) {
                color++;
            }
            colores[i] = color;
        }
        int índiceCromático = 0;
        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Coloreado de aristas",
                "Índice Cromático χ'(G): " + (índiceCromático + maximo(colores)));
        for (int i = 0; i < colores.length; i++) {
            Arista a = grafo.getAristas().get(i);
            índiceCromático = Math.max(índiceCromático, colores[i] + 1);
            resultado.color("e:" + a.getNombre(), colores[i]);
            resultado.resaltarArista(i);
            resultado.linea(a.getNombre() + " → color " + (colores[i] + 1)
                    + " (" + PALETA[colores[i] % PALETA.length] + ")");
        }
        resultado.setMensaje("Índice Cromático χ'(G): " + índiceCromático);
        return resultado;
    }

    private static int maximo(int[] valores) {
        int maximo = 0;
        for (int valor : valores) {
            maximo = Math.max(maximo, valor);
        }
        return maximo;
    }

    private static boolean compartenVertice(Arista a, Arista b) {
        return a.getOrigen().equals(b.getOrigen())
                || a.getOrigen().equals(b.getDestino())
                || a.getDestino().equals(b.getOrigen())
                || a.getDestino().equals(b.getDestino());
    }

    /** P(G,k) = P(G-e,k) - P(G/e,k), con memoización por estado canónico. */
    private static Map<Integer, Long> polinomioCromatico(boolean[][] ady) {
        Map<String, Map<Integer, Long>> cache = new HashMap<>();
        return polinomio(ady, cache);
    }

    private static Map<Integer, Long> polinomio(boolean[][] ady,
            Map<String, Map<Integer, Long>> cache) {
        int n = ady.length;
        StringBuilder clave = new StringBuilder(n + ":");
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                clave.append(ady[i][j] ? '1' : '0');
            }
        }
        if (cache.containsKey(clave.toString())) {
            return cache.get(clave.toString());
        }
        boolean tieneArista = false;
        int u = -1;
        int v = -1;
        for (int i = 0; i < n && !tieneArista; i++) {
            for (int j = i + 1; j < n; j++) {
                if (ady[i][j]) {
                    u = i;
                    v = j;
                    tieneArista = true;
                    break;
                }
            }
        }
        Map<Integer, Long> resultado;
        if (!tieneArista) {
            resultado = new LinkedHashMap<>();
            resultado.put(n, 1L);
        } else {
            boolean[][] sinArista = UtilGrafos.copiarBoolean(ady);
            sinArista[u][v] = false;
            sinArista[v][u] = false;
            Map<Integer, Long> primero = polinomio(sinArista, cache);
            boolean[][] contraido = contraer(ady, u, v);
            Map<Integer, Long> segundo = polinomio(contraido, cache);
            resultado = new LinkedHashMap<>(primero);
            for (Map.Entry<Integer, Long> e : segundo.entrySet()) {
                resultado.merge(e.getKey(), -e.getValue(), Long::sum);
            }
        }
        resultado.entrySet().removeIf(e -> e.getValue() == 0);
        cache.put(clave.toString(), resultado);
        return resultado;
    }

    private static boolean[][] contraer(boolean[][] ady, int u, int v) {
        int n = ady.length;
        int[] indice = new int[n];
        int siguiente = 0;
        for (int i = 0; i < n; i++) {
            indice[i] = i == v ? -1 : siguiente++;
        }
        boolean[][] resultado = new boolean[n - 1][n - 1];
        for (int i = 0; i < n; i++) {
            if (i == v) {
                continue;
            }
            for (int j = 0; j < n; j++) {
                if (j == v) {
                    continue;
                }
                if (i == u || j == u) {
                    boolean conectado = (i == u && ady[v][j])
                            || (j == u && ady[i][v]);
                    resultado[indice[i]][indice[j]] |= ady[i][j] || conectado;
                } else {
                    resultado[indice[i]][indice[j]] |= ady[i][j];
                }
            }
        }
        for (int i = 0; i < resultado.length; i++) {
            resultado[i][i] = false;
        }
        return resultado;
    }

    /** Da forma k^n - a·k^(n-1) + ... al polinomio. */
    private static String formatearPolinomio(Map<Integer, Long> polinomio) {
        TreeMap<Integer, Long> ordenado = new TreeMap<>(java.util.Comparator.reverseOrder());
        ordenado.putAll(polinomio);
        StringBuilder texto = new StringBuilder();
        boolean primero = true;
        for (Map.Entry<Integer, Long> e : ordenado.entrySet()) {
            long coeficiente = e.getValue();
            if (coeficiente == 0) {
                continue;
            }
            boolean negativo = coeficiente < 0;
            long absoluto = Math.abs(coeficiente);
            if (!primero) {
                texto.append(negativo ? " - " : " + ");
            } else if (negativo) {
                texto.append("-");
            }
            primero = false;
            if (absoluto != 1 || e.getKey() == 0) {
                texto.append(absoluto);
                if (e.getKey() > 0) {
                    texto.append("·");
                }
            }
            if (e.getKey() == 1) {
                texto.append("k");
            } else if (e.getKey() > 1) {
                texto.append("k^").append(e.getKey());
            }
        }
        return texto.length() == 0 ? "0" : texto.toString();
    }

    private static boolean[][] adyacencia(Grafo grafo) {
        String[] nombres = grafo.nombres();
        boolean[][] ady = new boolean[nombres.length][nombres.length];
        for (Arista a : grafo.getAristas()) {
            int i = indice(nombres, a.getOrigen());
            int j = indice(nombres, a.getDestino());
            if (i >= 0 && j >= 0 && i != j) {
                ady[i][j] = true;
                ady[j][i] = true;
            }
        }
        return ady;
    }

    private static int indice(String[] nombres, String nombre) {
        for (int i = 0; i < nombres.length; i++) {
            if (nombres[i].equals(nombre)) {
                return i;
            }
        }
        return -1;
    }
}
