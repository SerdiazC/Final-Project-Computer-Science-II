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

    /** Nombres visibles de la paleta, en el mismo orden que PALETA. */
    private static final String[] NOMBRES_PALETA = {
        "Rojo", "Azul acero", "Amarillo", "Morado", "Verde bosque",
        "Naranja", "Azul eléctrico", "Rosa fucsia", "Verde menta",
        "Celeste claro"
    };

    private static final int LIMITE_POLINOMIO = 18;
    private static final int LIMITE_PASOS_POLINOMIO = 12;
    private static final int PROFUNDIDAD_PASOS_POLINOMIO = 3;
    private static final int LIMITE_PASOS_ARISTAS = 12;

    private AlgoritmosColoreado() {
    }

    /** Colorea vértices con el menor número de colores posible. */
    public static ResultadoGrafo vertices(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            ResultadoGrafo vacio = ResultadoGrafo.informacion("Coloreado de vértices",
                    "El grafo no contiene vértices.");
            vacio.paso(new PasoGrafo(1,
                    "V = ∅: no hay vértices que colorear y P(G,k) = 1 por convención."));
            return vacio;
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
        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Un coloreado propio asigna colores distintos a vértices adyacentes. "
                + "χ(G) es el mínimo número de colores y P(G,k) cuenta cuántos "
                + "coloreados propios existen usando a lo sumo k colores."));
        resultado.paso(new PasoGrafo(++paso,
                "Se prueba k = 1, 2, … con backtracking. El primer k que permite "
                + "colorear todo el grafo es k = " + cromático
                + ", por lo que χ(G) = " + cromático + "."));
        resultado.linea("Número Cromático χ(G): " + cromático);
        for (int i = 0; i < nombres.length; i++) {
            resultado.color(nombres[i], colores[i]);
            resultado.resaltarVertice(nombres[i]);
            resultado.linea(nombres[i] + " → "
                    + NOMBRES_PALETA[colores[i] % NOMBRES_PALETA.length]);
        }
        resultado.linea("");
        if (grafo.numeroAristas() > LIMITE_POLINOMIO) {
            resultado.linea("Polinomio Cromático P(G, k): "
                    + "(omitido: el grafo supera " + LIMITE_POLINOMIO
                    + " aristas)");
            resultado.paso(new PasoGrafo(++paso,
                    "El grafo tiene " + grafo.numeroAristas()
                    + " aristas, más que el límite de " + LIMITE_POLINOMIO
                    + "; se omite la expansión para evitar un cálculo excesivo."));
        } else {
            List<String> expansiones = new ArrayList<>();
            Map<Integer, Long> polinomio =
                    polinomioCromatico(ady, nombres, expansiones);
            String forma = formatearPolinomio(polinomio);
            resultado.linea("Polinomio Cromático P(G, k):");
            resultado.linea(forma);
            resultado.paso(new PasoGrafo(++paso,
                    "Regla de eliminación-contracción: para una arista uv, "
                    + "P(G,k) = P(G−uv,k) − P(G/uv,k), donde G−uv quita la arista "
                    + "y G/uv fusiona sus extremos."));
            resultado.paso(new PasoGrafo(++paso,
                    "Datos: |V| = " + nombres.length + " y |E| = "
                    + grafo.numeroAristas()
                    + ". Caso base: si no quedan aristas en r vértices, P = k^r."));
            for (String expansion : expansiones) {
                resultado.paso(new PasoGrafo(++paso, expansion));
            }
            if (expansiones.size() >= LIMITE_PASOS_POLINOMIO) {
                resultado.paso(new PasoGrafo(++paso,
                        "Se muestran las primeras expansiones; las ramas restantes "
                        + "se resuelven con la misma regla y se memoizan los estados."));
            }
            resultado.paso(new PasoGrafo(++paso,
                    "Al sustituir los casos base y combinar términos semejantes: "
                    + "P(G,k) = " + forma + "."));
            long enCromatico = evaluarPolinomio(polinomio, cromático);
            if (cromático > 1) {
                long anterior = evaluarPolinomio(polinomio, cromático - 1);
                resultado.paso(new PasoGrafo(++paso,
                        "Comprobación: P(" + cromático + ") = " + enCromatico
                        + " > 0 y P(" + (cromático - 1) + ") = " + anterior
                        + ", coherente con χ(G) = " + cromático + "."));
            } else {
                resultado.paso(new PasoGrafo(++paso,
                        "Comprobación: P(1) = " + enCromatico
                        + " > 0, coherente con χ(G) = 1."));
            }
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
            ResultadoGrafo vacio = ResultadoGrafo.informacion("Coloreado de aristas",
                    "El grafo no tiene aristas para colorear.");
            vacio.paso(new PasoGrafo(1,
                    "E = ∅: no hay aristas que colorear, por lo que χ'(G) = 0."));
            return vacio;
        }
        int[] colores = new int[grafo.numeroAristas()];
        Arrays.fill(colores, -1);
        int paso = 0;
        int pasosAsignacion = 0;
        boolean omitidas = false;
        int delta = gradoMaximo(grafo);
        List<String> decisiones = new ArrayList<>();

        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Coloreado de aristas",
                "Índice Cromático χ'(G): " + (maximo(colores) + 1));
        resultado.paso(new PasoGrafo(++paso,
                "Un coloreado propio de aristas asigna colores distintos a aristas que "
                + "comparten un extremo. χ'(G) es el mínimo número de colores."));
        resultado.paso(new PasoGrafo(++paso,
                "Cota inferior: Δ(G) = " + delta
                + ", porque las aristas incidentes en un vértice deben tener colores "
                + "distintos; por tanto χ'(G) ≥ " + delta + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Por el teorema de Vizing, en un grafo simple χ'(G) es Δ(G) o Δ(G)+1. "
                + "Aplicamos una estrategia greedy para obtener una coloración válida."));
        resultado.paso(new PasoGrafo(++paso,
                "Regla greedy: recorrer las aristas en su orden y elegir para cada una "
                + "el menor color no usado por las aristas vecinas ya coloreadas."));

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
            if (pasosAsignacion < LIMITE_PASOS_ARISTAS) {
                decisiones.add("Arista " + actual.getNombre() + " ("
                        + actual.getOrigen() + "," + actual.getDestino()
                        + "): colores vecinos " + coloresUsados(usados)
                        + "; se toma el menor libre → color " + (color + 1) + ".");
                pasosAsignacion++;
            } else {
                omitidas = true;
            }
        }
        for (String decision : decisiones) {
            resultado.paso(new PasoGrafo(++paso, decision));
        }
        if (omitidas) {
            resultado.paso(new PasoGrafo(++paso,
                    "Se omiten las asignaciones restantes; todas aplican la misma regla "
                    + "de elegir el menor color disponible."));
        }

        int índiceCromático = 0;
        for (int i = 0; i < colores.length; i++) {
            Arista a = grafo.getAristas().get(i);
            índiceCromático = Math.max(índiceCromático, colores[i] + 1);
            resultado.color("e:" + a.getNombre(), colores[i]);
            resultado.resaltarArista(i);
            resultado.linea(a.getNombre() + " → "
                    + NOMBRES_PALETA[colores[i] % NOMBRES_PALETA.length]);
        }
        resultado.paso(new PasoGrafo(++paso,
                "El greedy terminó usando " + índiceCromático + " colores, de modo que "
                + delta + " ≤ χ'(G) ≤ " + índiceCromático + "."
                + (índiceCromático == delta
                        ? " Como alcanza la cota inferior, χ'(G) = " + delta + "."
                        : " El valor mostrado corresponde a la coloración greedy; "
                          + "el óptimo podría ser menor.")));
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

    /** Grado máximo Δ(G), cota inferior para el índice cromático de aristas. */
    private static int gradoMaximo(Grafo grafo) {
        Map<String, Integer> grados = new LinkedHashMap<>();
        for (String nombre : grafo.nombres()) {
            grados.put(nombre, 0);
        }
        for (Arista a : grafo.getAristas()) {
            grados.merge(a.getOrigen(), 1, Integer::sum);
            grados.merge(a.getDestino(), 1, Integer::sum);
        }
        int maximo = 0;
        for (int valor : grados.values()) {
            maximo = Math.max(maximo, valor);
        }
        return maximo;
    }

    private static String coloresUsados(Set<Integer> usados) {
        if (usados.isEmpty()) {
            return "{ }";
        }
        List<String> visibles = new ArrayList<>();
        for (int color : usados) {
            visibles.add(String.valueOf(color + 1));
        }
        return "{ " + String.join(", ", visibles) + " }";
    }

    private static boolean compartenVertice(Arista a, Arista b) {
        return a.getOrigen().equals(b.getOrigen())
                || a.getOrigen().equals(b.getDestino())
                || a.getDestino().equals(b.getOrigen())
                || a.getDestino().equals(b.getDestino());
    }

    /** P(G,k) = P(G-e,k) - P(G/e,k), con memoización por estado canónico. */
    private static Map<Integer, Long> polinomioCromatico(boolean[][] ady,
            String[] etiquetas, List<String> expansiones) {
        Map<String, Map<Integer, Long>> cache = new HashMap<>();
        return polinomio(ady, etiquetas, cache, expansiones, new int[]{0}, 0);
    }

    private static Map<Integer, Long> polinomio(boolean[][] ady,
            String[] etiquetas, Map<String, Map<Integer, Long>> cache,
            List<String> expansiones, int[] contador, int profundidad) {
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
            registrarExpansion(profundidad,
                    "Sin aristas en " + listaEtiquetas(etiquetas)
                    + ": P = k^" + n + ".", expansiones, contador);
        } else {
            String arista = etiquetas[u] + etiquetas[v];
            registrarExpansion(profundidad,
                    "Arista " + arista + ": P(G,k) = P(G−" + arista + ",k) − P(G/"
                    + arista + ",k).", expansiones, contador);
            boolean[][] sinArista = UtilGrafos.copiarBoolean(ady);
            sinArista[u][v] = false;
            sinArista[v][u] = false;
            Map<Integer, Long> primero = polinomio(sinArista, etiquetas,
                    cache, expansiones, contador, profundidad + 1);
            boolean[][] contraido = contraer(ady, u, v);
            Map<Integer, Long> segundo = polinomio(contraido,
                    contraerEtiquetas(etiquetas, u, v), cache, expansiones,
                    contador, profundidad + 1);
            resultado = new LinkedHashMap<>(primero);
            for (Map.Entry<Integer, Long> e : segundo.entrySet()) {
                resultado.merge(e.getKey(), -e.getValue(), Long::sum);
            }
        }
        resultado.entrySet().removeIf(e -> e.getValue() == 0);
        cache.put(clave.toString(), resultado);
        return resultado;
    }

    /** Registra una expansión pequeña y con sangría para el procedimiento. */
    private static void registrarExpansion(int profundidad, String texto,
            List<String> expansiones, int[] contador) {
        if (profundidad > PROFUNDIDAD_PASOS_POLINOMIO
                || contador[0] >= LIMITE_PASOS_POLINOMIO) {
            return;
        }
        StringBuilder sangria = new StringBuilder();
        for (int i = 0; i < profundidad; i++) {
            sangria.append("  ");
        }
        expansiones.add(sangria + texto);
        contador[0]++;
    }

    /** Etiquetas alineadas con la matriz devuelta por contraer(...). */
    private static String[] contraerEtiquetas(String[] etiquetas, int u, int v) {
        String[] resultado = new String[etiquetas.length - 1];
        int destino = 0;
        for (int i = 0; i < etiquetas.length; i++) {
            if (i == v) {
                continue;
            }
            resultado[destino++] = i == u
                    ? etiquetas[u] + etiquetas[v] : etiquetas[i];
        }
        return resultado;
    }

    private static String listaEtiquetas(String[] etiquetas) {
        if (etiquetas.length == 0) {
            return "∅";
        }
        return "{ " + String.join(", ", etiquetas) + " }";
    }

    private static long evaluarPolinomio(Map<Integer, Long> polinomio, int k) {
        long total = 0;
        for (Map.Entry<Integer, Long> e : polinomio.entrySet()) {
            long potencia = 1;
            for (int i = 0; i < e.getKey(); i++) {
                potencia *= k;
            }
            total += e.getValue() * potencia;
        }
        return total;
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
