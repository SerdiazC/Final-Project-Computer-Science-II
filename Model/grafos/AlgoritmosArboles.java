package Model.grafos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Árboles de expansión, centralidad y distancia entre árboles ponderados. */
public final class AlgoritmosArboles {

    private AlgoritmosArboles() {
    }

    /** Resultado informativo que siempre deja un paso visible. */
    private static ResultadoGrafo informacion(String titulo, String mensaje,
            String explicacion) {
        ResultadoGrafo resultado = ResultadoGrafo.informacion(titulo, mensaje);
        resultado.paso(new PasoGrafo(1, explicacion));
        return resultado;
    }

    // ------------------------------------------------------------------
    // EXPANSIÓN MÍNIMA / MÁXIMA (KRUSKAL) Y ANÁLISIS ASOCIADO
    // ------------------------------------------------------------------

    /** Genera el árbol de expansión y todos sus análisis (ramas, cuerdas, etc.). */
    public static ResultadoGrafo expansion(Grafo grafo, boolean minimo) {
        String etiqueta = minimo ? "mínima" : "máxima";
        if (grafo.numeroVertices() < 2) {
            return informacion("Expansión " + etiqueta,
                    "El grafo estructural requiere al menos 2 vértices mapeados.",
                    "Un árbol de expansión necesita al menos 2 vértices; el grafo "
                    + "tiene " + grafo.numeroVertices() + ".");
        }
        if (grafo.numeroAristas() == 0) {
            return informacion("Expansión " + etiqueta,
                    "Grafo vacío. Inserte aristas ponderadas para calcular el árbol.",
                    "Con |V| = " + grafo.numeroVertices()
                    + " se necesitan al menos |V| − 1 aristas; hay 0.");
        }

        AlgoritmosCircuitos.ArbolExpansion arbol =
                AlgoritmosCircuitos.expansion(grafo, minimo);
        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("grafo",
                "Árbol de expansión " + etiqueta,
                minimo
                        ? "Árbol de expansión mínima generado. Peso total: "
                                + UtilGrafos.numero(arbol.pesoTotal)
                        : "Árbol de expansión máxima construido. Peso acumulado: "
                                + UtilGrafos.numero(arbol.pesoTotal));

        List<Integer> orden = new ArrayList<>();
        for (int i = 0; i < grafo.numeroAristas(); i++) {
            if (ordenNoLoop(grafo.getAristas().get(i))) {
                orden.add(i);
            }
        }
        orden.sort((i, j) -> {
            int comparacion = Double.compare(grafo.getAristas().get(i).getPeso(),
                    grafo.getAristas().get(j).getPeso());
            return minimo ? comparacion : -comparacion;
        });
        for (int i : orden) {
            Arista a = grafo.getAristas().get(i);
            boolean aceptada = arbol.ramas.contains(i);
            resultado.paso(new PasoGrafo(++contador[0],
                    (aceptada ? "RAMA aceptada " : "CUERDA descartada ")
                    + a.getNombre() + " (" + a.getOrigen() + "-"
                    + a.getDestino() + ") peso "
                    + UtilGrafos.numero(a.getPeso()))
                    .conVertice(a.getOrigen()).conVertice(a.getDestino())
                    .conArista(i));
        }

        if (!arbol.conexo) {
            resultado.linea(minimo
                    ? "El grafo no es conexo. Se generó un bosque con "
                            + arbol.ramas.size() + " aristas en lugar de "
                            + (grafo.numeroVertices() - 1) + "."
                    : "El grafo de entrada es Disjunto (No Conexo). "
                            + "Se computó un Bosque de Expansión Máxima con "
                            + arbol.ramas.size() + " aristas.");
        }
        resultado.linea("Peso total del árbol: " + UtilGrafos.numero(arbol.pesoTotal));
        resultado.linea("Ramas: " + nombresAristas(grafo, arbol.ramas));
        resultado.linea("Cuerdas: " + nombresAristas(grafo, arbol.cuerdas));
        for (int i : arbol.ramas) {
            resultado.resaltarArista(i);
        }

        Grafo arbolGrafo = nuevoSubgrafo(grafo, arbol.ramas, "r");
        resultado.conGrafo(arbolGrafo);
        resultado.limpiarResaltados();
        for (int i = 0; i < arbolGrafo.numeroAristas(); i++) {
            resultado.resaltarArista(i);
        }

        resultado.linea("");
        resultado.linea("=== CIRCUITOS DEL GRAFO ORIGINAL ===");
        List<List<Integer>> circuitos = AlgoritmosCircuitos.circuitos(grafo);
        if (circuitos.isEmpty()) {
            resultado.linea("El sistema no contiene circuitos cíclicos "
                    + "(Grafo Acíclico).");
        } else {
            for (int i = 0; i < circuitos.size(); i++) {
                List<Integer> circuito = circuitos.get(i);
                resultado.linea("Circuito " + (i + 1) + ": "
                        + descripcionCircuito(grafo, circuito));
            }
        }

        resultado.linea("");
        resultado.linea("=== CIRCUITOS FUNDAMENTALES ===");
        List<List<Integer>> fundamentales = AlgoritmosCircuitos
                .circuitosFundamentales(grafo, arbol.ramas, arbol.cuerdas);
        if (fundamentales.isEmpty()) {
            resultado.linea("No hay circuitos fundamentales (no hay cuerdas).");
        } else {
            for (int i = 0; i < fundamentales.size(); i++) {
                resultado.linea("CF" + (i + 1) + ": "
                        + descripcionCircuito(grafo, fundamentales.get(i)));
            }
            resultado.linea("Dimensión de la base cíclica μ(G) = |E| - |V| + 1 = "
                    + (grafo.numeroAristas() - grafo.numeroVertices() + 1));
        }

        resultado.linea("");
        resultado.linea("=== CONJUNTOS DE CORTE ===");
        if (!minimo && grafo.numeroAristas() > 25) {
            resultado.linea("El grafo posee alta densidad de aristas. "
                    + "Análisis de conjuntos de corte omitido para preservar "
                    + "el rendimiento de la UI.");
        } else {
            List<List<Integer>> cortes = AlgoritmosCircuitos.cortes(grafo, 3);
            if (cortes.isEmpty()) {
                resultado.linea("No se encontraron conjuntos de corte minimales.");
            } else {
                for (int i = 0; i < cortes.size(); i++) {
                    resultado.linea("CC" + (i + 1) + ": {"
                            + descripcionAristas(grafo, cortes.get(i)) + "}");
                }
            }
        }

        agregarMatrices(resultado, grafo, arbol, fundamentales);
        resultado.setMensaje(minimo
                ? "Árbol de expansión mínima generado.\nPeso total: "
                        + UtilGrafos.numero(arbol.pesoTotal)
                : "Árbol de expansión máxima construido.\nPeso acumulado: "
                        + UtilGrafos.numero(arbol.pesoTotal));
        return resultado;
    }

    private static boolean ordenNoLoop(Arista a) {
        return !a.getOrigen().equals(a.getDestino());
    }

    private static Grafo nuevoSubgrafo(Grafo original, List<Integer> indices,
            String prefijo) {
        Grafo copia = new Grafo(original.isDirigido());
        for (Vertice v : original.getVertices().values()) {
            copia.agregarVertice(v.getNombre(), v.getX(), v.getY());
        }
        int contador = 1;
        for (int i : indices) {
            Arista a = original.getAristas().get(i);
            copia.agregarArista(prefijo + contador++, a.getOrigen(),
                    a.getDestino(), a.getPeso());
        }
        return copia;
    }

    private static String nombresAristas(Grafo grafo, List<Integer> indices) {
        List<String> nombres = new ArrayList<>();
        for (int i : indices) {
            nombres.add(grafo.getAristas().get(i).getNombre());
        }
        return UtilGrafos.unir(nombres, ", ");
    }

    private static String descripcionAristas(Grafo grafo, List<Integer> indices) {
        List<String> piezas = new ArrayList<>();
        for (int i : indices) {
            Arista a = grafo.getAristas().get(i);
            piezas.add(a.getNombre() + "(" + a.getOrigen() + ","
                    + a.getDestino() + ")=" + UtilGrafos.numero(a.getPeso()));
        }
        return UtilGrafos.unir(piezas, ", ");
    }

    private static String descripcionCircuito(Grafo grafo, List<Integer> indices) {
        if (indices.isEmpty()) {
            return "(vacío)";
        }
        List<String> piezas = new ArrayList<>();
        for (int i : indices) {
            Arista a = grafo.getAristas().get(i);
            piezas.add(a.getNombre());
        }
        piezas.add(grafo.getAristas().get(indices.get(0)).getNombre());
        return UtilGrafos.unir(piezas, " → ") + " | pesos: "
                + descripcionAristas(grafo, indices);
    }

    private static void agregarMatrices(ResultadoGrafo resultado, Grafo grafo,
            AlgoritmosCircuitos.ArbolExpansion arbol,
            List<List<Integer>> fundamentales) {
        String[] nombres = grafo.nombres();
        String[] vertexNames = new String[arbol.aristasArbol.size()];
        for (int i = 0; i < vertexNames.length; i++) {
            vertexNames[i] = arbol.aristasArbol.get(i).getNombre();
        }
        int[][] adyacencia = new int[nombres.length][nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            for (int j = 0; j < nombres.length; j++) {
                for (Arista a : arbol.aristasArbol) {
                    if (a.conecta(nombres[i], nombres[j])) {
                        adyacencia[i][j] = 1;
                    }
                }
            }
        }
        resultado.matriz(new Matriz("Adyacencia del árbol", nombres, nombres,
                adyacencia));

        int[][] incidencia = new int[nombres.length][vertexNames.length];
        for (int j = 0; j < arbol.aristasArbol.size(); j++) {
            Arista a = arbol.aristasArbol.get(j);
            for (int i = 0; i < nombres.length; i++) {
                if (a.conecta(nombres[i], nombres[i])) {
                    incidencia[i][j] = 2;
                } else if (a.getOrigen().equals(nombres[i])
                        || a.getDestino().equals(nombres[i])) {
                    incidencia[i][j] = 1;
                }
            }
        }
        resultado.matriz(new Matriz("Incidencia del árbol", nombres,
                vertexNames, incidencia));

        String[] filasCF = new String[fundamentales.size()];
        String[][] valoresCF = new String[fundamentales.size()][vertexNames.length];
        String[][] valoresPesos = new String[fundamentales.size()][vertexNames.length];
        for (int i = 0; i < fundamentales.size(); i++) {
            filasCF[i] = "CF" + (i + 1);
            for (int j = 0; j < vertexNames.length; j++) {
                boolean presente = fundamentales.get(i).contains(j);
                valoresCF[i][j] = presente ? "1" : "0";
                valoresPesos[i][j] = presente ? vertexNames[j] : "-";
            }
        }
        resultado.matriz(new Matriz("Circuitos fundamentales vs. aristas",
                filasCF, vertexNames, valoresCF));
        resultado.matriz(new Matriz("Circuitos fundamentales vs. ponderaciones",
                filasCF, vertexNames, valoresPesos));
    }

    // ------------------------------------------------------------------
    // CONCEPTOS: CENTRO DEL ÁRBOL
    // ------------------------------------------------------------------

    /** Calcula excentricidades, radio, diámetro, centro y poda de hojas. */
    public static ResultadoGrafo centro(Grafo grafo) {
        String[] nombres = grafo.nombres();
        if (grafo.numeroVertices() == 0) {
            return informacion("Centro del árbol",
                    "El grafo no tiene vértices.",
                    "V = ∅: no se puede calcular excentricidad, radio ni centro.");
        }
        if (grafo.numeroAristas() != nombres.length - 1
                || !UtilGrafos.esConexo(new LinkedHashSet<>(
                        grafo.getVertices().keySet()), grafo.getAristas())) {
            return informacion("Centro del árbol",
                    "Error: El grafo no es un árbol válido "
                    + "(debe ser conexo y no vacío).",
                    "Un árbol conexo con |V| = " + nombres.length
                    + " debe tener |E| = " + (nombres.length - 1)
                    + "; el grafo tiene " + grafo.numeroAristas() + ".");
        }

        int[][] distancias = new int[nombres.length][nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            Arrays_llenar(distancias[i], -1);
            distancias[i][i] = 0;
            Deque<Integer> cola = new ArrayDeque<>();
            cola.add(i);
            while (!cola.isEmpty()) {
                int actual = cola.poll();
                for (Arista a : grafo.getAristas()) {
                    int otro = -1;
                    if (a.getOrigen().equals(nombres[actual])) {
                        otro = indice(nombres, a.getDestino());
                    } else if (a.getDestino().equals(nombres[actual])) {
                        otro = indice(nombres, a.getOrigen());
                    }
                    if (otro >= 0 && distancias[i][otro] == -1) {
                        distancias[i][otro] = distancias[i][actual] + 1;
                        cola.add(otro);
                    }
                }
            }
        }
        int[] excentricidades = new int[nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            int maximo = 0;
            for (int j = 0; j < nombres.length; j++) {
                maximo = Math.max(maximo, distancias[i][j]);
            }
            excentricidades[i] = maximo;
        }
        int radio = Integer.MAX_VALUE;
        int diametro = 0;
        for (int valor : excentricidades) {
            radio = Math.min(radio, valor);
            diametro = Math.max(diametro, valor);
        }
        List<String> centro = new ArrayList<>();
        for (int i = 0; i < nombres.length; i++) {
            if (excentricidades[i] == radio) {
                centro.add(nombres[i]);
            }
        }

        int[] contador = {0};
        ResultadoGrafo resultado = new ResultadoGrafo("matrices",
                "Centro del árbol", centro.size() == 1
                        ? "¡Centro único determinado!: " + centro.get(0)
                        : "¡Centro bicentral determinado!: "
                                + UtilGrafos.unir(centro, ", "));
        resultado.linea("=== REPORTE DE CENTRALIDAD ===");
        resultado.linea("CÓMPUTO DE EXCENTRICIDADES:");
        for (int i = 0; i < nombres.length; i++) {
            resultado.linea("e(" + nombres[i] + ") = " + excentricidades[i]
                    + (excentricidades[i] == radio ? "  ← NODO CENTRAL ⭐" : ""));
        }
        resultado.linea("RADIO (r): " + radio);
        resultado.linea("DIÁMETRO (d): " + diametro);
        resultado.linea("COMPONENTE CENTRAL: " + UtilGrafos.unir(centro, ", "));
        centro.forEach(resultado::resaltarVertice);

        String[][] tabla = new String[nombres.length][nombres.length + 1];
        for (int i = 0; i < nombres.length; i++) {
            for (int j = 0; j < nombres.length; j++) {
                tabla[i][j] = distancias[i][j] < 0
                        ? "∞" : String.valueOf(distancias[i][j]);
            }
            tabla[i][nombres.length] = String.valueOf(excentricidades[i]);
        }
        String[] cabeceras = new String[nombres.length + 1];
        System.arraycopy(nombres, 0, cabeceras, 0, nombres.length);
        cabeceras[nombres.length] = "e(v)";
        resultado.matriz(new Matriz("Distancias y excentricidades",
                nombres, cabeceras, tabla));

        // Poda de hojas, como en el generador de pasos de Python.
        Set<String> activos = new LinkedHashSet<>(grafo.getVertices().keySet());
        resultado.paso(new PasoGrafo(++contador[0],
                "Paso 0: Árbol Original. Vértices activos: "
                + UtilGrafos.unir(new ArrayList<>(activos), ", ")));
        int iteracion = 1;
        while (activos.size() > 2) {
            List<String> hojas = new ArrayList<>();
            for (String nombre : activos) {
                int grado = 0;
                for (Arista a : grafo.getAristas()) {
                    if ((a.getOrigen().equals(nombre)
                            && activos.contains(a.getDestino()))
                            || (a.getDestino().equals(nombre)
                                    && activos.contains(a.getOrigen()))) {
                        grado++;
                    }
                }
                if (grado <= 1) {
                    hojas.add(nombre);
                }
            }
            if (hojas.isEmpty()) {
                break;
            }
            resultado.paso(new PasoGrafo(++contador[0], "Iteración "
                    + iteracion + "a: Identificar Hojas: "
                    + UtilGrafos.unir(hojas, ", ")));
            activos.removeAll(hojas);
            resultado.paso(new PasoGrafo(++contador[0], "Iteración "
                    + iteracion + "b: Poda de Hojas Completa. Vértices activos: "
                    + UtilGrafos.unir(new ArrayList<>(activos), ", ")));
            iteracion++;
        }
        resultado.paso(new PasoGrafo(++contador[0],
                "Resultado Final: Centro del Árbol → "
                + UtilGrafos.unir(centro, ", ")));
        return resultado;
    }

    private static void Arrays_llenar(int[] arreglo, int valor) {
        java.util.Arrays.fill(arreglo, valor);
    }

    private static int indice(String[] nombres, String nombre) {
        for (int i = 0; i < nombres.length; i++) {
            if (nombres[i].equals(nombre)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // DISTANCIA ENTRE ÁRBOLES PONDERADOS
    // ------------------------------------------------------------------

    /** D(T1,T2) = (Σ |w1(e) - w2(e)|) / 2, con arista ausente = 0. */
    public static ResultadoGrafo distanciaArboles(Grafo primero, Grafo segundo) {
        if (!esArbol(primero)) {
            return informacion("Distancia entre árboles",
                    "El grafo T1 no es un árbol válido "
                    + "(debe ser conexo y sin ciclos).",
                    "T1 no cumple |E| = |V| − 1 y conexidad, por lo que no es "
                    + "un árbol ponderado válido.");
        }
        if (!esArbol(segundo)) {
            return informacion("Distancia entre árboles",
                    "El grafo T2 no es un árbol válido "
                    + "(debe ser conexo y sin ciclos).",
                    "T2 no cumple |E| = |V| − 1 y conexidad, por lo que no es "
                    + "un árbol ponderado válido.");
        }
        Map<String, Double> primeroMapa = pesos(primero);
        Map<String, Double> segundoMapa = pesos(segundo);
        Set<String> todas = new LinkedHashSet<>();
        todas.addAll(primeroMapa.keySet());
        todas.addAll(segundoMapa.keySet());

        double suma = 0;
        String[][] filas = new String[todas.size()][5];
        int i = 0;
        for (String clave : todas) {
            double w1 = primeroMapa.getOrDefault(clave, 0.0);
            double w2 = segundoMapa.getOrDefault(clave, 0.0);
            double diferencia = Math.round(Math.abs(w1 - w2) * 100.0) / 100.0;
            suma += diferencia;
            filas[i][0] = clave;
            filas[i][1] = UtilGrafos.numero(w1);
            filas[i][2] = UtilGrafos.numero(w2);
            filas[i][3] = UtilGrafos.numero(diferencia);
            filas[i][4] = w1 == 0 ? "Solo en T2" : (w2 == 0 ? "Solo en T1" : "En ambos");
            i++;
        }
        double distancia = Math.round(suma / 2.0 * 100.0) / 100.0;

        ResultadoGrafo resultado = new ResultadoGrafo("matrices",
                "Distancia entre árboles",
                "DISTANCIA MÍNIMA EDIT = " + UtilGrafos.numero(distancia));
        resultado.linea("Aristas de T1: " + primero.numeroAristas()
                + "; aristas de T2: " + segundo.numeroAristas());
        resultado.linea("Vértices de T1: " + primero.numeroVertices()
                + "; vértices de T2: " + segundo.numeroVertices());
        resultado.linea("Suma de diferencias: " + UtilGrafos.numero(suma)
                + "; distancia = suma / 2 = " + UtilGrafos.numero(distancia));
        if (distancia == 0) {
            resultado.linea("Los árboles son isomorfos y equivalentes ponderados.");
        } else {
            resultado.linea("El coeficiente de cambio estructural es de "
                    + UtilGrafos.numero(distancia)
                    + " unidades de edición lineal.");
        }
        resultado.matriz(new Matriz("Diferencias por arista",
                nuevasFilas(filas.length),
                new String[]{"Arista", "w1(e)", "w2(e)", "|w1-w2|", "Ubicación"},
                filas));

        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Se comparan las aristas de T1 y T2; una arista ausente se toma "
                + "con peso 0."));
        for (String clave : todas) {
            resultado.paso(new PasoGrafo(++paso, "Arista " + clave
                    + ": |" + UtilGrafos.numero(primeroMapa.getOrDefault(clave, 0.0))
                    + " - " + UtilGrafos.numero(segundoMapa.getOrDefault(clave, 0.0))
                    + "| = " + filas[paso - 2][3]));
        }
        resultado.paso(new PasoGrafo(++paso,
                "D(T1,T2) = Σ|w1(e) − w2(e)| / 2 = "
                + UtilGrafos.numero(distancia) + "."));
        return resultado;
    }

    private static String[] nuevasFilas(int n) {
        String[] filas = new String[n];
        for (int i = 0; i < n; i++) {
            filas[i] = "e" + (i + 1);
        }
        return filas;
    }

    private static Map<String, Double> pesos(Grafo grafo) {
        Map<String, Double> resultado = new LinkedHashMap<>();
        for (Arista a : grafo.getAristas()) {
            resultado.put(a.clave(), a.getPeso());
        }
        return resultado;
    }

    private static boolean esArbol(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            return true;
        }
        if (grafo.numeroAristas() == 0) {
            return grafo.numeroVertices() == 1;
        }
        return grafo.numeroAristas() == grafo.numeroVertices() - 1
                && UtilGrafos.esConexo(
                        new LinkedHashSet<>(grafo.getVertices().keySet()),
                        grafo.getAristas());
    }
}
