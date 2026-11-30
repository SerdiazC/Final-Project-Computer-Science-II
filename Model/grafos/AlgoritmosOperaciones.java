package Model.grafos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Operaciones sobre un grafo y entre dos grafos, portadas de los módulos
 * vistaOperaciones de CienciasII-master. Cada operación devuelve un grafo NUEVO:
 * las entradas nunca se destruyen, igual que en el editor de Python.
 */
public final class AlgoritmosOperaciones {

    private AlgoritmosOperaciones() {
    }

    private static ResultadoGrafo resultadoGrafo(String titulo, Grafo grafo,
            String mensaje) {
        Grafo copia = grafo.copia();
        copia.disponerEnCirculo();
        return new ResultadoGrafo("grafo", titulo, mensaje).conGrafo(copia);
    }

    /** Resultado binario con el procedimiento matemático oculto en pasos. */
    private static ResultadoGrafo resultadoBinario(String titulo, Grafo salida,
            String mensaje, Grafo g1, Grafo g2, String reglaV, String reglaE) {
        ResultadoGrafo resultado = resultadoGrafo(titulo, salida, mensaje);
        int n = resultado.getPasos().size();
        resultado.paso(new PasoGrafo(++n,
                "Datos: G1 = (V1, E1) con |V1| = " + g1.numeroVertices()
                + " y |E1| = " + g1.numeroAristas()
                + "; G2 = (V2, E2) con |V2| = " + g2.numeroVertices()
                + " y |E2| = " + g2.numeroAristas() + "."));
        resultado.paso(new PasoGrafo(++n,
                "Regla: " + reglaV + "; " + reglaE + "."));
        resultado.paso(new PasoGrafo(++n,
                "V resultante = " + lista(salida.nombres(), 12) + "."));
        resultado.paso(new PasoGrafo(++n,
                "E resultante = " + listaAristas(salida, 12) + "."));
        resultado.paso(new PasoGrafo(++n,
                "Por tanto |V| = " + salida.numeroVertices()
                + " y |E| = " + salida.numeroAristas() + "."));
        return resultado;
    }

    /** Resultado de una operación sobre un solo grafo, con procedimiento. */
    private static ResultadoGrafo resultadoUnitario(String titulo, Grafo entrada,
            Grafo salida, String mensaje, String regla) {
        ResultadoGrafo resultado = resultadoGrafo(titulo, salida, mensaje);
        int n = 0;
        resultado.paso(new PasoGrafo(++n,
                "Datos: el grafo de entrada tiene |V| = " + entrada.numeroVertices()
                + " y |E| = " + entrada.numeroAristas() + "."));
        resultado.paso(new PasoGrafo(++n, "Regla: " + regla + "."));
        resultado.paso(new PasoGrafo(++n,
                "Resultado: V = " + lista(salida.nombres(), 12) + "; E = "
                + listaAristas(salida, 12) + "."));
        resultado.paso(new PasoGrafo(++n,
                "Comprobación: la salida tiene |V| = " + salida.numeroVertices()
                + " y |E| = " + salida.numeroAristas() + ". " + mensaje));
        return resultado;
    }

    /** Conjunto legible, recortado cuando tiene muchos elementos. */
    private static String lista(String[] valores, int maximo) {
        if (valores.length == 0) {
            return "∅";
        }
        List<String> visibles = new ArrayList<>();
        for (int i = 0; i < Math.min(valores.length, maximo); i++) {
            visibles.add(valores[i]);
        }
        String texto = String.join(", ", visibles);
        if (valores.length > maximo) {
            texto += ", … (+" + (valores.length - maximo) + ")";
        }
        return "{ " + texto + " }";
    }

    /** Aristas como pares (origen, destino), recortadas si son muchas. */
    private static String listaAristas(Grafo grafo, int maximo) {
        List<String> visibles = new ArrayList<>();
        for (Arista a : grafo.getAristas()) {
            visibles.add(a.getNombre() + "(" + a.getOrigen() + ","
                    + a.getDestino() + ")");
        }
        if (visibles.isEmpty()) {
            return "∅";
        }
        String texto = String.join(", ",
                visibles.subList(0, Math.min(visibles.size(), maximo)));
        if (visibles.size() > maximo) {
            texto += ", … (+" + (visibles.size() - maximo) + ")";
        }
        return "{ " + texto + " }";
    }

    // ------------------------------------------------------------------
    // OPERACIONES SOBRE UN GRAFO
    // ------------------------------------------------------------------

    /** Fusiona dos vértices; el nuevo se llama "v1_v2". */
    public static ResultadoGrafo fusion(Grafo grafo, String v1, String v2) {
        if (grafo.numeroVertices() < 2) {
            throw new IllegalArgumentException(
                    "Se necesitan al menos dos vértices en G1 para fusionar.");
        }
        if (v1 == null || v2 == null || v1.equals(v2)
                || !grafo.contieneVertice(v1) || !grafo.contieneVertice(v2)) {
            throw new IllegalArgumentException(
                    "Debes seleccionar dos vértices diferentes.");
        }

        Grafo salida = grafo.copia();
        String nuevo = v1 + "_" + v2;
        Vertice primero = salida.vertice(v1);
        salida.getVertices().remove(v1);
        salida.getVertices().remove(v2);
        salida.getVertices().put(nuevo,
                new Vertice(nuevo, primero.getX(), primero.getY()));

        List<Arista> incidentes = new ArrayList<>();
        for (Arista a : salida.getAristas()) {
            if (a.getOrigen().equals(v1) || a.getOrigen().equals(v2)
                    || a.getDestino().equals(v1) || a.getDestino().equals(v2)) {
                incidentes.add(a);
            }
        }
        salida.getAristas().removeAll(incidentes);
        for (Arista a : incidentes) {
            String origen = a.getOrigen().equals(v1) || a.getOrigen().equals(v2)
                    ? nuevo : a.getOrigen();
            String destino = a.getDestino().equals(v1) || a.getDestino().equals(v2)
                    ? nuevo : a.getDestino();
            salida.agregarArista(a.getNombre(), origen, destino, a.getPeso());
        }
        String mensaje = "Vértices '" + v1 + "' y '" + v2
                + "' fusionados como '" + nuevo + "'.";
        return resultadoUnitario("Fusión de vértices", grafo, salida, mensaje,
                "Se sustituyen '" + v1 + "' y '" + v2 + "' por un único vértice '"
                + nuevo + "' y se redirigen todas sus aristas incidentes.");
    }

    /** Elimina un vértice y todas sus aristas incidentes. */
    public static ResultadoGrafo eliminarVertice(Grafo grafo, String nombre) {
        if (nombre == null || nombre.isBlank()
                || !grafo.contieneVertice(nombre)) {
            throw new IllegalArgumentException(
                    "El vértice '" + nombre + "' no existe.");
        }
        Grafo salida = grafo.copia();
        salida.eliminarVertice(nombre);
        String mensaje = "Vértice '" + nombre + "' eliminado junto con sus aristas.";
        return resultadoUnitario("Eliminación de vértice", grafo, salida, mensaje,
                "Se retira '" + nombre + "' de V y se eliminan todas las aristas "
                + "que tenían ese vértice como extremo.");
    }

    /** Contrae una arista en un vértice "(a*b)", conservando las incidentes. */
    public static ResultadoGrafo contraccion(Grafo grafo, String nombreArista) {
        Arista objetivo = nombreArista == null ? null : grafo.arista(nombreArista);
        if (objetivo == null) {
            throw new IllegalArgumentException(
                    "La arista '" + nombreArista + "' no existe.");
        }
        Grafo salida = grafo.copia();
        String nuevo = "(" + objetivo.getOrigen() + "*" + objetivo.getDestino() + ")";
        Vertice primero = salida.vertice(objetivo.getOrigen());
        salida.getVertices().remove(objetivo.getOrigen());
        salida.getVertices().remove(objetivo.getDestino());
        salida.getVertices().put(nuevo,
                new Vertice(nuevo, primero.getX(), primero.getY()));
        List<Arista> conservadas = new ArrayList<>();
        for (Arista a : salida.getAristas()) {
            if (a.getNombre().equals(nombreArista)
                    || (a.conecta(objetivo.getOrigen(), objetivo.getDestino())
                            && !a.getNombre().equals(nombreArista))) {
                continue;
            }
            String origen = redirigir(a.getOrigen(), objetivo, nuevo);
            String destino = redirigir(a.getDestino(), objetivo, nuevo);
            conservadas.add(new Arista(a.getNombre(), origen, destino, a.getPeso()));
        }
        salida.getAristas().clear();
        salida.getAristas().addAll(conservadas);
        String mensaje = "Arista '" + nombreArista + "' contraída en '" + nuevo + "'.";
        return resultadoUnitario("Contracción de arista", grafo, salida, mensaje,
                "Se identifican los extremos de '" + nombreArista + "' en un solo "
                + "vértice '" + nuevo + "'; se suprime esa arista y se redirigen las incidentes.");
    }

    private static String redirigir(String nombre, Arista contraida, String nuevo) {
        return nombre.equals(contraida.getOrigen())
                || nombre.equals(contraida.getDestino()) ? nuevo : nombre;
    }

    /** Adiciona una arista al grafo de trabajo (con nombre y peso). */
    public static ResultadoGrafo adicion(Grafo grafo, String nombreArista,
            String origen, String destino, double peso) {
        if (nombreArista == null || nombreArista.isBlank()
                || origen == null || destino == null) {
            throw new IllegalArgumentException("Faltan datos para crear la arista.");
        }
        if (!grafo.contieneVertice(origen) || !grafo.contieneVertice(destino)) {
            throw new IllegalArgumentException("Uno o ambos vértices no existen.");
        }
        Grafo salida = grafo.copia();
        salida.agregarArista(nombreArista, origen, destino, peso);
        String mensaje = "Arista '" + nombreArista + "' agregada correctamente.";
        return resultadoUnitario("Adición de arista", grafo, salida, mensaje,
                "Se verifica que '" + origen + "' y '" + destino + "' existen y se "
                + "incorpora '" + nombreArista + "' a E con peso "
                + UtilGrafos.numero(peso) + ".");
    }

    /** Elimina una arista por nombre. */
    public static ResultadoGrafo eliminarArista(Grafo grafo, String nombre) {
        if (nombre == null || nombre.isBlank() || grafo.arista(nombre) == null) {
            throw new IllegalArgumentException(
                    "La arista '" + nombre + "' no existe en el grafo.");
        }
        Grafo salida = grafo.copia();
        salida.eliminarArista(nombre);
        String mensaje = "Arista '" + nombre + "' eliminada correctamente.";
        return resultadoUnitario("Eliminación de arista", grafo, salida, mensaje,
                "Se localiza '" + nombre + "' en E y se retira sin modificar V.");
    }

    // ------------------------------------------------------------------
    // OPERACIONES ENTRE DOS GRAFOS
    // ------------------------------------------------------------------

    /** Unión por nombre de vértices y clave canónica de arista. */
    public static ResultadoGrafo union(Grafo g1, Grafo g2) {
        Grafo salida = nuevoGrafoConVertices(g1, g2);
        Set<String> vistos = new LinkedHashSet<>();
        for (Arista a : g1.getAristas()) {
            String clave = a.getNombre() + "|" + a.clave();
            if (vistos.add(clave)) {
                salida.agregarArista(a.getNombre(), a.getOrigen(),
                        a.getDestino(), a.getPeso());
            }
        }
        for (Arista a : g2.getAristas()) {
            String clave = a.getNombre() + "|" + a.clave();
            if (vistos.add(clave)) {
                salida.agregarArista(a.getNombre(),
                        nombreSegundo(g1, a.getOrigen()),
                        nombreSegundo(g1, a.getDestino()), a.getPeso());
            }
        }
        return resultadoBinario("Unión", salida,
                "Unión calculada: " + salida.numeroVertices() + " vértices, "
                + salida.numeroAristas() + " aristas.", g1, g2,
                "V = V1 ∪ V2",
                "E = E1 ∪ E2 (sin repetir aristas con la misma clave)");
    }

    /** Intersección de vértices comunes y aristas presentes en ambos. */
    public static ResultadoGrafo interseccion(Grafo g1, Grafo g2) {
        Grafo salida = new Grafo();
        for (String nombre : g1.getVertices().keySet()) {
            if (g2.contieneVertice(nombre)) {
                Vertice v = g1.vertice(nombre);
                salida.agregarVertice(nombre, v.getX(), v.getY());
            }
        }
        Set<String> segundas = new LinkedHashSet<>();
        for (Arista a : g2.getAristas()) {
            segundas.add(a.getNombre() + "|" + a.clave());
        }
        for (Arista a : g1.getAristas()) {
            String clave = a.getNombre() + "|" + a.clave();
            if (segundas.contains(clave)) {
                salida.agregarArista(a.getNombre(), a.getOrigen(),
                        a.getDestino(), a.getPeso());
            }
        }
        return resultadoBinario("Intersección", salida,
                "Intersección calculada: " + salida.numeroVertices()
                + " vértices, " + salida.numeroAristas() + " aristas.", g1, g2,
                "V = V1 ∩ V2",
                "E = E1 ∩ E2 (mismo nombre y mismos extremos)");
    }

    /** Suma anillo: aristas exclusivas de uno u otro grafo. */
    public static ResultadoGrafo sumaAnillos(Grafo g1, Grafo g2) {
        Grafo salida = nuevoGrafoConVertices(g1, g2);
        Map<String, Arista> primeras = new LinkedHashMap<>();
        Map<String, Arista> segundas = new LinkedHashMap<>();
        for (Arista a : g1.getAristas()) {
            primeras.put(a.getNombre() + "|" + a.clave(), a);
        }
        for (Arista a : g2.getAristas()) {
            segundas.put(a.getNombre() + "|" + a.clave(), a);
        }
        for (Map.Entry<String, Arista> e : primeras.entrySet()) {
            if (!segundas.containsKey(e.getKey())) {
                Arista a = e.getValue();
                salida.agregarArista(a.getNombre(), a.getOrigen(),
                        a.getDestino(), a.getPeso());
            }
        }
        for (Map.Entry<String, Arista> e : segundas.entrySet()) {
            if (!primeras.containsKey(e.getKey())) {
                Arista a = e.getValue();
                salida.agregarArista(a.getNombre(),
                        nombreSegundo(g1, a.getOrigen()),
                        nombreSegundo(g1, a.getDestino()), a.getPeso());
            }
        }
        return resultadoBinario("Suma anillo", salida,
                "Suma anillo calculada: " + salida.numeroAristas()
                + " aristas exclusivas.", g1, g2,
                "V = V1 ∪ V2",
                "E = (E1 ∪ E2) − (E1 ∩ E2), diferencia simétrica");
    }

    /** Suma / join: conecta todos los vértices de G1 con todos los de G2. */
    public static ResultadoGrafo suma(Grafo g1, Grafo g2) {
        Grafo salida = nuevoGrafoConVertices(g1, g2);
        int contador = 1;
        for (String a : g1.nombres()) {
            for (String b : g2.nombres()) {
                salida.agregarArista("s" + contador++, a,
                        nombreSegundo(g1, b), 1);
            }
        }
        return resultadoBinario("Suma / Join", salida,
                "Suma/join calculada: " + salida.numeroAristas()
                + " aristas nuevas entre ambos grafos.", g1, g2,
                "V = V1 ∪ V2 (los vértices de G2 se distingen si se repiten)",
                "E = { (u, v) | u ∈ V1 y v ∈ V2 }");
    }

    /** Producto cartesiano, tensorial o por composición. */
    public static ResultadoGrafo producto(Grafo g1, Grafo g2, String tipo) {
        if (g1.numeroVertices() == 0 || g2.numeroVertices() == 0) {
            throw new IllegalArgumentException(
                    "Ambos grafos deben tener vértices para operar.");
        }
        Grafo salida = new Grafo();
        List<String> pares = new ArrayList<>();
        for (String u : g1.nombres()) {
            for (String v : g2.nombres()) {
                String nombre = "(" + u + "," + v + ")";
                salida.agregarVertice(nombre, 60 + pares.size() % 5 * 140,
                        60 + pares.size() / 5 * 110);
                pares.add(nombre);
            }
        }
        salida.disponerEnMalla();
        int contador = 1;
        for (int i = 0; i < pares.size(); i++) {
            for (int j = i + 1; j < pares.size(); j++) {
                String[] pi = pares.get(i).replace("(", "").replace(")", "")
                        .split(",", 2);
                String[] pj = pares.get(j).replace("(", "").replace(")", "")
                        .split(",", 2);
                boolean mismoPrimero = pi[0].equals(pj[0]);
                boolean mismoSegundo = pi[1].equals(pj[1]);
                boolean adyPrimero = g1.hayArista(pi[0], pj[0]);
                boolean adySegundo = g2.hayArista(pi[1], pj[1]);
                boolean agregar = false;
                if ("cartesiano".equals(tipo)) {
                    agregar = (mismoSegundo && adyPrimero)
                            || (mismoPrimero && adySegundo);
                } else if ("tensor".equals(tipo)) {
                    agregar = adyPrimero && adySegundo;
                } else {
                    agregar = (mismoPrimero && adySegundo)
                            || (mismoSegundo && adyPrimero)
                            || (adyPrimero && adySegundo);
                }
                if (agregar) {
                    salida.agregarArista("p" + contador++, pares.get(i), pares.get(j), 1);
                }
            }
        }
        String reglaE;
        if ("cartesiano".equals(tipo)) {
            reglaE = "E = { ((u,v),(u',v')) | (v = v' y uu' ∈ E1) "
                    + "o (u = u' y vv' ∈ E2) }";
        } else if ("tensor".equals(tipo)) {
            reglaE = "E = { ((u,v),(u',v')) | uu' ∈ E1 y vv' ∈ E2 }";
        } else {
            reglaE = "E = { ((u,v),(u',v')) | (u = u' y vv' ∈ E2) "
                    + "o (v = v' y uu' ∈ E1) o (uu' ∈ E1 y vv' ∈ E2) }";
        }
        return resultadoBinario("Producto " + tipo, salida,
                "Producto " + tipo + " calculado: " + salida.numeroVertices()
                + " vértices y " + salida.numeroAristas() + " aristas.", g1, g2,
                "V = V1 × V2 (cada par (u,v) es un vértice)", reglaE);
    }

    /** Complemento: todas las aristas que faltan entre pares de vértices. */
    public static ResultadoGrafo complemento(Grafo grafo) {
        if (grafo.numeroVertices() == 0) {
            throw new IllegalArgumentException(
                    "El grafo original debe tener vértices.");
        }
        Grafo salida = grafo.copia();
        salida.getAristas().clear();
        String[] nombres = salida.nombres();
        int contador = 1;
        for (int i = 0; i < nombres.length; i++) {
            for (int j = i + 1; j < nombres.length; j++) {
                if (!grafo.hayArista(nombres[i], nombres[j])) {
                    salida.agregarArista("c" + contador++, nombres[i], nombres[j], 1);
                }
            }
        }
        salida.disponerEnCirculo();
        String mensaje = "Complemento calculado: " + salida.numeroAristas()
                + " aristas nuevas.";
        return resultadoUnitario("Complemento", grafo, salida, mensaje,
                "Se conservan los vértices y se crean todas las aristas ausentes "
                + "entre pares distintos de vértices.");
    }

    /** Nombre que recibe en la salida un vértice del segundo grafo. */
    private static String nombreSegundo(Grafo g1, String nombre) {
        return g1.contieneVertice(nombre) ? nombre + "_g2" : nombre;
    }

    private static Grafo nuevoGrafoConVertices(Grafo g1, Grafo g2) {
        Grafo salida = new Grafo();
        for (Vertice v : g1.getVertices().values()) {
            salida.agregarVertice(v.getNombre(), v.getX(), v.getY());
        }
        for (Vertice v : g2.getVertices().values()) {
            String nombre = salida.contieneVertice(v.getNombre())
                    ? v.getNombre() + "_g2" : v.getNombre();
            salida.agregarVertice(nombre, v.getX() + 450, v.getY());
        }
        salida.disponerEnCirculo();
        return salida;
    }
}
