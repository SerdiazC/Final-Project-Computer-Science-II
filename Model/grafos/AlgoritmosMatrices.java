package Model.grafos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Generador de matrices de grafos (8 tipos del módulo vistaOperaciones/matrices.py). */
public final class AlgoritmosMatrices {

    private AlgoritmosMatrices() {
    }

    public static final String[] TIPOS = {
        "Matriz de Vértices (Adyacencia)",
        "Matriz de Incidencia (Vértices x Aristas)",
        "Matriz de Aristas (Aristas x Aristas)",
        "Matriz de Circuitos",
        "Matriz de Circuitos Fundamentales",
        "Matriz de Conjuntos de Corte",
        "Matriz de Conjuntos de Corte Fundamentales"
    };

    /** Genera la matriz indicada por índice (0..6). */
    public static ResultadoGrafo generar(Grafo grafo, int tipo) {
        if (grafo.numeroVertices() == 0) {
            throw new IllegalArgumentException("El grafo no tiene vértices.");
        }
        if (tipo < 0 || tipo >= TIPOS.length) {
            throw new IllegalArgumentException("Seleccione un tipo de matriz.");
        }
        ResultadoGrafo resultado = new ResultadoGrafo("matrices", TIPOS[tipo],
                "Matriz generada correctamente.");
        switch (tipo) {
            case 0:
                resultado.matriz(adyacencia(grafo));
                break;
            case 1:
                resultado.matriz(incidencia(grafo));
                break;
            case 2:
                resultado.matriz(aristasAdyacencia(grafo));
                break;
            case 3:
                agregar(resultado, AlgoritmosCircuitos.matrizConjuntos(
                        "Matriz de Circuitos",
                        AlgoritmosCircuitos.circuitos(grafo), grafo));
                break;
            case 4:
                agregarFundamentales(resultado, grafo);
                break;
            case 5:
                agregar(resultado, AlgoritmosCircuitos.matrizConjuntos(
                        "Matriz de Conjuntos de Corte",
                        AlgoritmosCircuitos.cortes(grafo, 3), grafo));
                break;
            case 6:
                agregarCortesFundamentales(resultado, grafo);
                break;
            default:
                break;
        }
        String[] reglas = {
            "A[i][j] = 1 si existe al menos una arista entre v_i y v_j; en otro caso 0.",
            "B[i][j] = 1 si la arista e_j es incidente en v_i, 2 si es un bucle en v_i y 0 en caso contrario.",
            "C[i][j] = 1 si las aristas e_i y e_j comparten algún vértice (i ≠ j); en otro caso 0.",
            "Cada fila representa un circuito y cada columna una arista; 1 indica que la arista pertenece al circuito.",
            "Se parte de un árbol de expansión; cada circuito fundamental aparece al añadir una cuerda.",
            "Cada fila representa un conjunto de corte y 1 indica qué aristas lo forman.",
            "Cada corte fundamental se obtiene al retirar una rama del árbol de expansión."
        };
        int paso = 0;
        resultado.paso(new PasoGrafo(++paso,
                "Datos: |V| = " + grafo.numeroVertices() + " y |E| = "
                + grafo.numeroAristas() + "."));
        resultado.paso(new PasoGrafo(++paso, "Regla: " + reglas[tipo]));
        Matriz matriz = resultado.getMatrices().isEmpty()
                ? null : resultado.getMatrices().get(0);
        if (matriz != null) {
            resultado.paso(new PasoGrafo(++paso,
                    "Dimensiones: " + matriz.getTitulo() + " tiene "
                    + matriz.getFilas().length + " filas × "
                    + matriz.getColumnas().length + " columnas."));
        }
        resultado.paso(new PasoGrafo(++paso,
                "Se recorren filas y columnas y se marca cada casilla según la "
                + "regla; la tabla resultante se muestra en Matrices."));
        return resultado;
    }

    private static void agregar(ResultadoGrafo resultado, Matriz matriz) {
        resultado.matriz(matriz);
        resultado.linea(matriz.getTitulo() + ": " + matriz.getFilas().length
                + " filas × " + matriz.getColumnas().length + " columnas.");
    }

    private static void agregarFundamentales(ResultadoGrafo resultado, Grafo grafo) {
        AlgoritmosCircuitos.ArbolExpansion arbol =
                AlgoritmosCircuitos.expansion(grafo, true);
        List<List<Integer>> circuitos = AlgoritmosCircuitos
                .circuitosFundamentales(grafo, arbol.ramas, arbol.cuerdas);
        agregar(resultado, AlgoritmosCircuitos.matrizConjuntos(
                "Matriz de Circuitos Fundamentales", circuitos, grafo));
        resultado.linea("Ramas del árbol: " + arbol.ramas.size()
                + "; cuerdas: " + arbol.cuerdas.size());
    }

    private static void agregarCortesFundamentales(ResultadoGrafo resultado,
            Grafo grafo) {
        AlgoritmosCircuitos.ArbolExpansion arbol =
                AlgoritmosCircuitos.expansion(grafo, true);
        List<List<Integer>> cortes = AlgoritmosCircuitos
                .cortesFundamentales(grafo, arbol.ramas);
        agregar(resultado, AlgoritmosCircuitos.matrizConjuntos(
                "Matriz de Conjuntos de Corte Fundamentales", cortes, grafo));
    }

    /** Matriz V×V con 1 cuando hay adyacencia. */
    public static Matriz adyacencia(Grafo grafo) {
        String[] nombres = grafo.nombres();
        int[][] valores = grafo.matrizAdyacencia();
        return new Matriz("Matriz de Adyacencia", nombres, nombres, valores);
    }

    /** Matriz V×A: 1 en cada extremo, 2 en un bucle. */
    public static Matriz incidencia(Grafo grafo) {
        String[] nombres = grafo.nombres();
        String[] aristas = nombresAristas(grafo);
        int[][] valores = new int[nombres.length][aristas.length];
        for (int j = 0; j < aristas.length; j++) {
            Arista a = grafo.getAristas().get(j);
            for (int i = 0; i < nombres.length; i++) {
                if (a.conecta(nombres[i], nombres[i])) {
                    valores[i][j] = 2;
                } else if (a.getOrigen().equals(nombres[i])
                        || a.getDestino().equals(nombres[i])) {
                    valores[i][j] = 1;
                }
            }
        }
        return new Matriz("Matriz de Incidencia", nombres, aristas, valores);
    }

    /** Dos aristas son adyacentes si comparten al menos un vértice. */
    public static Matriz aristasAdyacencia(Grafo grafo) {
        String[] aristas = nombresAristas(grafo);
        int[][] valores = new int[aristas.length][aristas.length];
        for (int i = 0; i < aristas.length; i++) {
            Arista primera = grafo.getAristas().get(i);
            for (int j = 0; j < aristas.length; j++) {
                Arista segunda = grafo.getAristas().get(j);
                if (i != j && compartenVertice(primera, segunda)) {
                    valores[i][j] = 1;
                }
            }
        }
        return new Matriz("Matriz de Adyacencia entre Aristas",
                aristas, aristas, valores);
    }

    private static boolean compartenVertice(Arista a, Arista b) {
        return a.getOrigen().equals(b.getOrigen())
                || a.getOrigen().equals(b.getDestino())
                || a.getDestino().equals(b.getOrigen())
                || a.getDestino().equals(b.getDestino());
    }

    private static String[] nombresAristas(Grafo grafo) {
        String[] resultado = new String[grafo.numeroAristas()];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = grafo.getAristas().get(i).getNombre();
        }
        return resultado;
    }
}
