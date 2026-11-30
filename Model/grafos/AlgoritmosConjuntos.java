package Model.grafos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conjuntos independientes, dominantes y pareamientos, portados de
 * vistaOperaciones/independientes.py, dominantes.py y pareamiento.py.
 */
public final class AlgoritmosConjuntos {

    private static final int LIMITE_ENUMERACION = 18;

    private AlgoritmosConjuntos() {
    }

    // ------------------------------------------------------------------
    // INDEPENDENCIA DE VÉRTICES
    // ------------------------------------------------------------------

    public static ResultadoGrafo verticesIndependientes(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            ResultadoGrafo vacio = ResultadoGrafo.informacion(
                    "Independencia de vértices",
                    "El grafo no contiene vértices.");
            vacio.paso(new PasoGrafo(1,
                    "V = ∅: no existen conjuntos independientes no vacíos, por lo que α(G) = 0."));
            return vacio;
        }
        String[] nombres = grafo.nombres();
        boolean[][] ady = adyacencia(grafo, nombres);
        List<List<String>> maximales = new ArrayList<>();
        List<List<String>> maximos = new ArrayList<>();
        if (nombres.length > LIMITE_ENUMERACION) {
            ResultadoGrafo limite = ResultadoGrafo.informacion(
                    "Independencia de vértices",
                    "El grafo supera " + LIMITE_ENUMERACION
                    + " vértices; se omite la enumeración exhaustiva.");
            limite.paso(new PasoGrafo(1,
                    "Con " + nombres.length + " vértices se superan las 2^"
                    + LIMITE_ENUMERACION + " combinaciones permitidas; se omite "
                    + "la enumeración exhaustiva de conjuntos independientes."));
            return limite;
        }
        exponerIndependientes(nombres, ady, null, 0, new ArrayList<>(),
                maximos, maximales);
        int alfa = 0;
        for (List<String> conjunto : maximales) {
            alfa = Math.max(alfa, conjunto.size());
        }
        for (List<String> conjunto : maximales) {
            if (conjunto.size() == alfa) {
                maximos.add(conjunto);
            }
        }

        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Independencia de vértices",
                "Número de Independencia α(G): " + alfa);
        resultado.linea("Número de Independencia α(G): " + alfa);
        resultado.linea("Conjuntos Independientes Máximos:");
        resultadosConjuntos(resultado, maximos);
        resultado.linea("Conjuntos Independientes Maximales:");
        resultadosConjuntos(resultado, maximales);

        List<List<String>> dominantes = minimosDominantes(grafo, nombres, ady, 10);
        resultado.linea("Conjuntos Dominantes (Muestra):");
        resultadosConjuntos(resultado, dominantes);

        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Definición: S ⊆ V es independiente si ningún par de vértices de S "
                + "está unido por una arista; α(G) es el mayor tamaño posible."));
        resultado.paso(new PasoGrafo(++paso,
                "Enumeración: se revisan los 2^" + nombres.length
                + " − 1 subconjuntos no vacíos y se descartan los que contienen "
                + "vértices adyacentes."));
        resultado.paso(new PasoGrafo(++paso,
                "Maximales: se conservaron " + maximales.size()
                + " conjuntos independientes maximales; no admiten otro vértice "
                + "sin perder la independencia."));
        resultado.paso(new PasoGrafo(++paso,
                "Máximos: " + maximos.size()
                + " conjuntos alcanzan α(G) = " + alfa + ": "
                + resumenConjuntos(maximos, 6) + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Dominantes de muestra: se calculan hasta 10 conjuntos dominantes "
                + "sobre la misma matriz de adyacencia para compararlos."));

        for (String nombre : maximos.isEmpty() ? new ArrayList<String>() : maximos.get(0)) {
            resultado.color(nombre, 0);
            resultado.resaltarVertice(nombre);
        }
        return resultado;
    }

    private static void exponerIndependientes(String[] nombres, boolean[][] ady,
            Integer limite, int indice, List<String> actual,
            List<List<String>> maximos, List<List<String>> maximales) {
        if (limite != null && actual.size() > limite) {
            return;
        }
        if (indice == nombres.length) {
            if (actual.isEmpty()) {
                return;
            }
            boolean maximal = true;
            for (int i = 0; i < nombres.length && maximal; i++) {
                if (actual.contains(nombres[i])) {
                    continue;
                }
                boolean compatible = true;
                for (String elegido : actual) {
                    int ie = indice(nombres, elegido);
                    if (ady[i][ie]) {
                        compatible = false;
                        break;
                    }
                }
                if (compatible) {
                    maximal = false;
                }
            }
            if (maximal) {
                List<String> copia = new ArrayList<>(actual);
                if (!maximales.contains(copia)) {
                    maximales.add(copia);
                }
            }
            return;
        }
        boolean compatible = true;
        for (String elegido : actual) {
            if (ady[indice(nombres, elegido)][indice]) {
                compatible = false;
                break;
            }
        }
        if (compatible) {
            actual.add(nombres[indice]);
            exponerIndependientes(nombres, ady, limite, indice + 1, actual,
                    maximos, maximales);
            actual.remove(actual.size() - 1);
        }
        exponerIndependientes(nombres, ady, limite, indice + 1, actual,
                maximos, maximales);
    }

    // ------------------------------------------------------------------
    // INDEPENDENCIA DE ARISTAS (MATCHING)
    // ------------------------------------------------------------------

    public static ResultadoGrafo aristasIndependientes(Grafo grafo) {
        if (grafo.numeroAristas() == 0) {
            ResultadoGrafo vacio = ResultadoGrafo.informacion(
                    "Independencia de aristas",
                    "El grafo no tiene aristas para evaluar.");
            vacio.paso(new PasoGrafo(1,
                    "E = ∅: no se puede formar ningún pareamiento, por lo que α'(G) = 0."));
            return vacio;
        }
        int m = grafo.numeroAristas();
        if (m > LIMITE_ENUMERACION) {
            ResultadoGrafo limite = ResultadoGrafo.informacion(
                    "Independencia de aristas",
                    "El grafo supera " + LIMITE_ENUMERACION
                    + " aristas; se omite la enumeración exhaustiva.");
            limite.paso(new PasoGrafo(1,
                    "Con " + m + " aristas se superan las 2^" + LIMITE_ENUMERACION
                    + " combinaciones permitidas; se omite la enumeración "
                    + "exhaustiva de pareamientos."));
            return limite;
        }
        boolean[][] conflicto = new boolean[m][m];
        for (int i = 0; i < m; i++) {
            for (int j = i + 1; j < m; j++) {
                if (compartenVertice(grafo.getAristas().get(i),
                        grafo.getAristas().get(j))) {
                    conflicto[i][j] = true;
                    conflicto[j][i] = true;
                }
            }
        }
        List<List<Integer>> maximales = new ArrayList<>();
        List<List<Integer>> maximos = new ArrayList<>();
        exponerMatchings(m, conflicto, 0, new ArrayList<>(), maximos, maximales);
        int maximaCantidad = 0;
        for (List<Integer> conjunto : maximales) {
            maximaCantidad = Math.max(maximaCantidad, conjunto.size());
        }
        for (List<Integer> conjunto : maximales) {
            if (conjunto.size() == maximaCantidad) {
                maximos.add(conjunto);
            }
        }

        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Independencia de aristas",
                "Número de Independencia α'(G): " + maximaCantidad);
        resultado.linea("Número de Independencia α'(G): " + maximaCantidad);
        resultado.linea("Conjuntos Máximos:");
        resultadosIndices(resultado, grafo, maximos);
        resultado.linea("Conjuntos Maximales:");
        resultadosIndices(resultado, grafo, maximales);
        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Definición: M ⊆ E es independiente de aristas o pareamiento si "
                + "sus aristas no comparten vértices; α'(G) es su mayor tamaño."));
        resultado.paso(new PasoGrafo(++paso,
                "Conflicto: se construye una matriz " + m + " × " + m
                + " donde cada casilla marca si dos aristas comparten un vértice."));
        resultado.paso(new PasoGrafo(++paso,
                "Enumeración: se revisan los 2^" + m
                + " − 1 subconjuntos no vacíos y se descartan los que tienen "
                + "aristas en conflicto."));
        resultado.paso(new PasoGrafo(++paso,
                "Maximales: se conservaron " + maximales.size()
                + " pareamientos maximales; no admiten otra arista sin conflicto."));
        resultado.paso(new PasoGrafo(++paso,
                "Máximos: " + maximos.size()
                + " pareamientos alcanzan α'(G) = " + maximaCantidad + ". "
                + (maximos.isEmpty() ? "No existe."
                : "Uno de ellos es { "
                + nombresDeAristas(grafo, maximos.get(0)) + " }.")));

        for (int i : maximos.isEmpty() ? new ArrayList<Integer>() : maximos.get(0)) {
            resultado.color("e:" + grafo.getAristas().get(i).getNombre(), 0);
            resultado.resaltarArista(i);
        }
        return resultado;
    }

    private static void exponerMatchings(int total, boolean[][] conflicto,
            int indice, List<Integer> actual, List<List<Integer>> maximos,
            List<List<Integer>> maximales) {
        if (indice == total) {
            boolean maximal = true;
            for (int i = 0; i < total && maximal; i++) {
                if (actual.contains(i)) {
                    continue;
                }
                boolean compatible = true;
                for (int elegido : actual) {
                    if (conflicto[i][elegido]) {
                        compatible = false;
                        break;
                    }
                }
                if (compatible) {
                    maximal = false;
                }
            }
            if (!actual.isEmpty() && maximal) {
                List<Integer> copia = new ArrayList<>(actual);
                if (!maximales.contains(copia)) {
                    maximales.add(copia);
                }
            }
            return;
        }
        boolean compatible = true;
        for (int elegido : actual) {
            if (conflicto[indice][elegido]) {
                compatible = false;
                break;
            }
        }
        if (compatible) {
            actual.add(indice);
            exponerMatchings(total, conflicto, indice + 1, actual, maximos, maximales);
            actual.remove(actual.size() - 1);
        }
        exponerMatchings(total, conflicto, indice + 1, actual, maximos, maximales);
    }

    // ------------------------------------------------------------------
    // CONJUNTOS DOMINANTES
    // ------------------------------------------------------------------

    public static ResultadoGrafo dominantes(Grafo grafo) {
        String[] nombres = grafo.nombres();
        if (nombres.length == 0) {
            ResultadoGrafo vacio = ResultadoGrafo.informacion("Conjuntos dominantes",
                    "El grafo no contiene vértices.");
            vacio.paso(new PasoGrafo(1,
                    "V = ∅: no hay vértices que dominar, por lo que γ(G) = 0."));
            return vacio;
        }
        boolean[][] ady = adyacencia(grafo, nombres);
        List<List<String>> todos = new ArrayList<>();
        if (nombres.length <= LIMITE_ENUMERACION) {
            for (int r = 1; r <= nombres.length; r++) {
                for (int[] combinacion : UtilGrafos.combinaciones(nombres.length, r)) {
                    List<String> conjunto = new ArrayList<>();
                    for (int i : combinacion) {
                        conjunto.add(nombres[i]);
                    }
                    if (esDominante(conjunto, nombres, ady)) {
                        todos.add(conjunto);
                    }
                }
            }
        } else {
            List<String> completo = new ArrayList<>(Arrays.asList(nombres));
            todos.add(completo);
        }
        int gamma = 0;
        List<List<String>> minimos = new ArrayList<>();
        for (List<String> conjunto : todos) {
            if (gamma == 0 || conjunto.size() < gamma) {
                gamma = conjunto.size();
                minimos.clear();
            }
            if (conjunto.size() == gamma) {
                minimos.add(conjunto);
            }
        }
        List<List<String>> independientes = new ArrayList<>();
        List<List<String>> conexos = new ArrayList<>();
        List<List<String>> totales = new ArrayList<>();
        for (List<String> conjunto : minimos) {
            if (esIndependiente(conjunto, nombres, ady)) {
                independientes.add(conjunto);
            }
            if (esConexoInducido(conjunto, nombres, ady)) {
                conexos.add(conjunto);
            }
            if (esTotal(conjunto, nombres, ady)) {
                totales.add(conjunto);
            }
        }

        ResultadoGrafo resultado = new ResultadoGrafo("texto",
                "Conjuntos dominantes",
                "Número de Dominación γ(G): " + gamma);
        resultado.linea("Número de Dominación γ(G): " + gamma);
        resultado.linea("Conjuntos Dominantes Mínimos (γ):");
        resultadosConjuntos(resultado, minimos);
        resultado.linea("Independientes (i):");
        resultadosConjuntos(resultado, independientes);
        resultado.linea("Conexos:");
        resultadosConjuntos(resultado, conexos);
        resultado.linea("Totales:");
        resultadosConjuntos(resultado, totales);
        resultado.linea("Todos los Conjuntos Dominantes Encontrados:");
        resultadosConjuntos(resultado, todos);

        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Definición: D ⊆ V es dominante si todo vértice está en D o es "
                + "adyacente a algún vértice de D. γ(G) es el menor tamaño posible."));
        if (nombres.length <= LIMITE_ENUMERACION) {
            resultado.paso(new PasoGrafo(++paso,
                    "Enumeración: se revisan los 2^" + nombres.length + " − 1 = "
                    + ((1L << nombres.length) - 1)
                    + " subconjuntos no vacíos y se conservan los que dominan; "
                    + "se encontraron " + todos.size() + "."));
        } else {
            resultado.paso(new PasoGrafo(++paso,
                    "Enumeración: el grafo supera " + LIMITE_ENUMERACION
                    + " vértices, por lo que se toma V como dominante de muestra."));
        }
        resultado.paso(new PasoGrafo(++paso,
                "Mínimos (γ): el menor tamaño encontrado es γ(G) = " + gamma
                + " y hay " + minimos.size() + " conjuntos con ese tamaño: "
                + resumenConjuntos(minimos, 6) + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Independientes: entre los conjuntos mínimos, " + independientes.size()
                + " tienen sus vértices dos a dos no adyacentes: "
                + resumenConjuntos(independientes, 6) + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Conexos: entre los conjuntos mínimos, " + conexos.size()
                + " inducen un subgrafo conexo: "
                + resumenConjuntos(conexos, 6) + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Totales: entre los conjuntos mínimos, " + totales.size()
                + " dominan también a sus propios vértices desde otro vértice del "
                + "conjunto: " + resumenConjuntos(totales, 6) + "."));
        resultado.paso(new PasoGrafo(++paso,
                "Todos los dominantes: se contabilizaron " + todos.size()
                + " conjuntos dominantes; la lista completa está en el resultado."));

        for (String nombre : minimos.isEmpty() ? new ArrayList<String>() : minimos.get(0)) {
            resultado.color(nombre, 0);
            resultado.resaltarVertice(nombre);
        }
        return resultado;
    }

    private static List<List<String>> minimosDominantes(Grafo grafo,
            String[] nombres, boolean[][] ady, int maximaMuestra) {
        List<List<String>> todos = new ArrayList<>();
        for (int r = 1; r <= nombres.length; r++) {
            for (int[] combinacion : UtilGrafos.combinaciones(nombres.length, r)) {
                List<String> conjunto = new ArrayList<>();
                for (int i : combinacion) {
                    conjunto.add(nombres[i]);
                }
                if (esDominante(conjunto, nombres, ady)) {
                    todos.add(conjunto);
                    if (todos.size() >= maximaMuestra) {
                        return todos;
                    }
                }
            }
        }
        return todos;
    }

    private static boolean esDominante(List<String> conjunto, String[] nombres,
            boolean[][] ady) {
        Set<String> cubierto = new LinkedHashSet<>(conjunto);
        for (String nombre : conjunto) {
            int i = indice(nombres, nombre);
            for (int j = 0; j < nombres.length; j++) {
                if (ady[i][j]) {
                    cubierto.add(nombres[j]);
                }
            }
        }
        return cubierto.size() == nombres.length;
    }

    private static boolean esIndependiente(List<String> conjunto,
            String[] nombres, boolean[][] ady) {
        for (int i = 0; i < conjunto.size(); i++) {
            for (int j = i + 1; j < conjunto.size(); j++) {
                if (ady[indice(nombres, conjunto.get(i))]
                        [indice(nombres, conjunto.get(j))]) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean esTotal(List<String> conjunto, String[] nombres,
            boolean[][] ady) {
        for (String nombre : nombres) {
            boolean tieneVecino = false;
            for (String dominante : conjunto) {
                if (ady[indice(nombres, nombre)][indice(nombres, dominante)]) {
                    tieneVecino = true;
                    break;
                }
            }
            if (!tieneVecino) {
                return false;
            }
        }
        return true;
    }

    private static boolean esConexoInducido(List<String> conjunto,
            String[] nombres, boolean[][] ady) {
        if (conjunto.size() <= 1) {
            return true;
        }
        Set<String> visitados = new LinkedHashSet<>();
        Deque<String> cola = new ArrayDeque<>();
        cola.add(conjunto.get(0));
        visitados.add(conjunto.get(0));
        while (!cola.isEmpty()) {
            String actual = cola.poll();
            for (String otro : conjunto) {
                if (!visitados.contains(otro)
                        && ady[indice(nombres, actual)][indice(nombres, otro)]) {
                    visitados.add(otro);
                    cola.add(otro);
                }
            }
        }
        return visitados.size() == conjunto.size();
    }

    // ------------------------------------------------------------------
    // PAREAMIENTO (MATCHING)
    // ------------------------------------------------------------------

    public static ResultadoGrafo pareamiento(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            ResultadoGrafo vacio = ResultadoGrafo.informacion("Pareamiento",
                    "No hay vértices en el grafo.");
            vacio.paso(new PasoGrafo(1,
                    "V = ∅, por lo que no existe ninguna arista que formar un pareamiento."));
            return vacio;
        }
        String[] nombres = grafo.nombres();
        List<Arista> aristas = grafo.getAristas();
        Map<Integer, Integer> coincidencia = new LinkedHashMap<>();
        Map<Integer, Integer> aristaDeVertice = new HashMap<>();
        int[] indiceVertice = new int[aristas.size()];
        int[] indiceOtro = new int[aristas.size()];
        for (int i = 0; i < aristas.size(); i++) {
            indiceVertice[i] = indice(nombres, aristas.get(i).getOrigen());
            indiceOtro[i] = indice(nombres, aristas.get(i).getDestino());
        }

        // Greedy maximal: tomar aristas cuyos extremos estén libres.
        for (int i = 0; i < aristas.size(); i++) {
            int u = indiceVertice[i];
            int v = indiceOtro[i];
            if (!aristaDeVertice.containsKey(u) && !aristaDeVertice.containsKey(v)) {
                aristaDeVertice.put(u, i);
                aristaDeVertice.put(v, i);
                coincidencia.put(u, i);
            }
        }
        Set<Integer> maximal = new LinkedHashSet<>(coincidencia.values());

        // BFS de caminos aumentantes hasta alcanzar el matching máximo.
        List<Integer> ultimoAumento = new ArrayList<>();
        List<String> pasosAumento = new ArrayList<>();
        while (true) {
            List<Integer> aumento = caminoAumentante(nombres.length, aristas,
                    indiceVertice, indiceOtro, aristaDeVertice);
            if (aumento.isEmpty()) {
                break;
            }
            int tamanoAntes = coincidencia.size();
            Set<Integer> quitar = new LinkedHashSet<>();
            Set<Integer> poner = new LinkedHashSet<>();
            for (int indiceArista : aumento) {
                int u = indiceVertice[indiceArista];
                boolean yaEstaba = aristaDeVertice.get(u) != null
                        && aristaDeVertice.get(u) == indiceArista;
                if (yaEstaba) {
                    quitar.add(indiceArista);
                } else {
                    poner.add(indiceArista);
                }
            }
            for (int indiceArista : quitar) {
                int u = indiceVertice[indiceArista];
                int v = indiceOtro[indiceArista];
                aristaDeVertice.remove(u);
                aristaDeVertice.remove(v);
                coincidencia.remove(u);
            }
            for (int indiceArista : poner) {
                int u = indiceVertice[indiceArista];
                int v = indiceOtro[indiceArista];
                aristaDeVertice.put(u, indiceArista);
                aristaDeVertice.put(v, indiceArista);
                coincidencia.put(u, indiceArista);
            }
            ultimoAumento = aumento;
            pasosAumento.add("Camino M-incrementado "
                    + nombresDeAristas(grafo, new LinkedHashSet<>(aumento))
                    + ": sus aristas alternan fuera/dentro de M; al invertirlo, "
                    + "|M| pasa de " + tamanoAntes + " a " + coincidencia.size() + ".");
        }
        Set<Integer> maximo = new LinkedHashSet<>(coincidencia.values());
        List<String> saturados = new ArrayList<>();
        for (int i = 0; i < nombres.length; i++) {
            if (aristaDeVertice.containsKey(i)) {
                saturados.add(nombres[i]);
            }
        }
        boolean perfecto = saturados.size() == nombres.length;
        String caminoAlternado = buscarAlternado(aristas, indiceVertice,
                indiceOtro, maximo);

        ResultadoGrafo resultado = new ResultadoGrafo("texto", "Pareamiento",
                "Matching máximo: " + maximo.size() + " aristas.");
        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Un pareamiento M ⊆ E es un conjunto de aristas dos a dos disjuntas: "
                + "para toda e, f ∈ M se cumple e ∩ f = ∅. Buscamos maximizar |M|."));
        resultado.paso(new PasoGrafo(++paso,
                "Construcción greedy maximal: se recorren las aristas y se toma cada una "
                + "cuyos extremos estén libres. M₀ = "
                + nombresDeAristas(grafo, maximal) + ", |M₀| = " + maximal.size() + "."));
        if (pasosAumento.isEmpty()) {
            resultado.paso(new PasoGrafo(++paso,
                    "No existe ningún camino M-incrementado. Por el teorema de Berge, "
                    + "M₀ ya es máximo: |M| = " + maximo.size() + "."));
        } else {
            for (String descripcion : pasosAumento) {
                resultado.paso(new PasoGrafo(++paso, descripcion));
            }
            resultado.paso(new PasoGrafo(++paso,
                    "No hay más caminos M-incrementados. Por el teorema de Berge, "
                    + "M es máximo: |M| = " + maximo.size() + "."));
        }
        resultado.paso(new PasoGrafo(++paso,
                "Saturación: v está saturado si incide en una arista de M. V(M) = "
                + UtilGrafos.unir(saturados, ", ") + "; |V(M)| = " + saturados.size()
                + " de " + nombres.length + " vértices."));
        resultado.paso(new PasoGrafo(++paso,
                "Pareamiento perfecto si V(M) = V, es decir |V(M)| = |V|: aquí "
                + (perfecto ? "sí se cumple" : "no se cumple")
                + ". El greedy maximal entregó " + maximal.size()
                + " aristas y el máximo es " + maximo.size() + "."));
        resultado.linea("PROPIEDADES");
        resultado.linea("Número Matching: " + maximo.size());
        resultado.linea("Pareamiento Perfecto: " + (perfecto ? "Sí" : "No"));
        resultado.linea("Pareamiento Óptimo: " + (perfecto
                ? "Sí (Es Perfecto y Máximo)"
                : "No (No es perfecto, aunque sea máximo)"));
        resultado.linea("Pareamiento Maximal: " + (maximal.size() == maximo.size()
                ? "Sí" : "No (el resultado greedy no fue máximo)"));
        resultado.linea("Pareamiento Máximo: Sí (" + maximo.size() + " aristas)");
        resultado.linea("Vértices Saturados: " + UtilGrafos.unir(saturados, ", "));
        resultado.linea("CONJUNTOS");
        resultado.linea("Greedy maximal: " + nombresDeAristas(grafo, maximal));
        resultado.linea("Máximo: " + nombresDeAristas(grafo, maximo));
        resultado.linea("CAMINOS (Ejemplos)");
        resultado.linea("Camino Alternado: " + caminoAlternado);
        resultado.linea("Camino M-Incrementado: " + (ultimoAumento.isEmpty()
                ? "No encontrado (Matching ya es máximo)"
                : nombresDeAristas(grafo, new LinkedHashSet<>(ultimoAumento))));
        for (int i : maximo) {
            resultado.color("e:" + aristas.get(i).getNombre(), 0);
            resultado.resaltarArista(i);
        }
        for (String nombre : saturados) {
            resultado.resaltarVertice(nombre);
        }
        return resultado;
    }

    private static List<Integer> caminoAumentante(int n, List<Arista> aristas,
            int[] desde, int[] hacia, Map<Integer, Integer> aristaDeVertice) {
        for (int raiz = 0; raiz < n; raiz++) {
            if (aristaDeVertice.containsKey(raiz)) {
                continue;
            }
            List<Integer> colaVertices = new ArrayList<>();
            List<List<Integer>> colaCaminos = new ArrayList<>();
            Set<Integer> visitados = new LinkedHashSet<>();
            colaVertices.add(raiz);
            colaCaminos.add(new ArrayList<>());
            visitados.add(raiz);
            int cursor = 0;
            while (cursor < colaVertices.size()) {
                int actual = colaVertices.get(cursor);
                List<Integer> camino = colaCaminos.get(cursor++);
                for (int i = 0; i < aristas.size(); i++) {
                    int vecino = -1;
                    if (desde[i] == actual) {
                        vecino = hacia[i];
                    } else if (hacia[i] == actual) {
                        vecino = desde[i];
                    }
                    if (vecino < 0 || visitados.contains(vecino)) {
                        continue;
                    }
                    boolean enMatching = aristaDeVertice.get(actual) != null
                            && aristaDeVertice.get(actual) == i;
                    boolean esperado = (camino.size() % 2 == 1) == enMatching;
                    if (!esperado) {
                        continue;
                    }
                    List<Integer> nuevo = new ArrayList<>(camino);
                    nuevo.add(i);
                    if (!aristaDeVertice.containsKey(vecino)) {
                        return nuevo;
                    }
                    visitados.add(vecino);
                    colaVertices.add(vecino);
                    colaCaminos.add(nuevo);
                }
            }
        }
        return new ArrayList<>();
    }

    private static String buscarAlternado(List<Arista> aristas, int[] desde,
            int[] hacia, Set<Integer> maximo) {
        for (int i = 0; i < aristas.size(); i++) {
            for (int j = i + 1; j < aristas.size(); j++) {
                boolean comparten = desde[i] == desde[j] || desde[i] == hacia[j]
                        || hacia[i] == desde[j] || hacia[i] == hacia[j];
                boolean unoDentro = maximo.contains(i) != maximo.contains(j);
                if (comparten && unoDentro) {
                    return aristas.get(i).getNombre() + " → " + aristas.get(j).getNombre();
                }
            }
        }
        return "No encontrado";
    }

    // ------------------------------------------------------------------
    // UTILIDADES
    // ------------------------------------------------------------------

    private static boolean[][] adyacencia(Grafo grafo, String[] nombres) {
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

    private static boolean compartenVertice(Arista a, Arista b) {
        return a.getOrigen().equals(b.getOrigen())
                || a.getOrigen().equals(b.getDestino())
                || a.getDestino().equals(b.getOrigen())
                || a.getDestino().equals(b.getDestino());
    }

    private static int indice(String[] nombres, String nombre) {
        for (int i = 0; i < nombres.length; i++) {
            if (nombres[i].equals(nombre)) {
                return i;
            }
        }
        return -1;
    }

    /** Resumen corto de conjuntos para los pasos del procedimiento. */
    private static String resumenConjuntos(List<List<String>> conjuntos, int maximo) {
        if (conjuntos.isEmpty()) {
            return "∅";
        }
        List<String> visibles = new ArrayList<>();
        for (int i = 0; i < Math.min(conjuntos.size(), maximo); i++) {
            visibles.add("{ " + UtilGrafos.unir(conjuntos.get(i), ", ") + " }");
        }
        String texto = String.join(", ", visibles);
        if (conjuntos.size() > maximo) {
            texto += ", … (+" + (conjuntos.size() - maximo) + ")";
        }
        return texto;
    }

    private static void resultadosConjuntos(ResultadoGrafo resultado,
            List<List<String>> conjuntos) {
        if (conjuntos.isEmpty()) {
            resultado.linea("  No existe");
            return;
        }
        if (conjuntos.size() <= 10) {
            for (List<String> conjunto : conjuntos) {
                resultado.linea("  {" + UtilGrafos.unir(conjunto, ", ") + "}");
            }
        } else {
            for (int i = 0; i < 10; i++) {
                resultado.linea("  {" + UtilGrafos.unir(conjuntos.get(i), ", ") + "}");
            }
            resultado.linea("  ... y " + (conjuntos.size() - 10) + " más");
        }
    }

    private static void resultadosIndices(ResultadoGrafo resultado, Grafo grafo,
            List<List<Integer>> conjuntos) {
        if (conjuntos.isEmpty()) {
            resultado.linea("  No existe");
            return;
        }
        if (conjuntos.size() <= 10) {
            for (List<Integer> conjunto : conjuntos) {
                resultado.linea("  {" + nombresDeAristas(grafo, conjunto) + "}");
            }
        } else {
            for (int i = 0; i < 10; i++) {
                resultado.linea("  {" + nombresDeAristas(grafo, conjuntos.get(i)) + "}");
            }
            resultado.linea("  ... y " + (conjuntos.size() - 10) + " más");
        }
    }

    private static String nombresDeAristas(Grafo grafo, Set<Integer> indices) {
        List<String> nombres = new ArrayList<>();
        for (int i : indices) {
            nombres.add(grafo.getAristas().get(i).getNombre());
        }
        return UtilGrafos.unir(nombres, ", ");
    }

    private static String nombresDeAristas(Grafo grafo, List<Integer> indices) {
        return nombresDeAristas(grafo, new LinkedHashSet<>(indices));
    }
}
