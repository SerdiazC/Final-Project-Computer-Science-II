package Controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import Model.grafos.AlgoritmosArboles;
import Model.grafos.AlgoritmosColoreado;
import Model.grafos.AlgoritmosConjuntos;
import Model.grafos.AlgoritmosMatrices;
import Model.grafos.AlgoritmosOperaciones;
import Model.grafos.AlgoritmosRutas;
import Model.grafos.Arista;
import Model.grafos.Grafo;
import Model.grafos.LectorJsonGrafo;
import Model.grafos.PasoGrafo;
import Model.grafos.ResultadoGrafo;
import Model.grafos.Vertice;

/**
 * Controlador de la sección Grafos. Conserva los mismos espacios de trabajo
 * que el aplicativo de Python: un grafo compartido para operaciones/matrices/
 * análisis, un auxiliar para operaciones binarias, y lienzos propios para cada
 * algoritmo de rutas y de árboles.
 */
public class GestorGrafos {

    /** Áreas de trabajo disponibles en la interfaz. */
    public static final String[] AREAS = {
        "principal", "auxiliar", "algoritmos", "arbol1", "arbol2",
        "centro", "dist1", "dist2"
    };

    private final Map<String, Grafo> grafos = new LinkedHashMap<>();
    private ResultadoGrafo resultado;
    private Grafo grafoResultado;
    private String nombrePrincipal = "Grafo 1";
    private String nombreAuxiliar = "Grafo 2";

    public GestorGrafos() {
        reiniciar();
    }

    /**
     * Deja los grafos vacíos. Las áreas normales comparten un grafo, pero
     * "auxiliar" es independiente para las operaciones con dos grafos.
     */
    public final void reiniciar() {
        grafos.clear();
        Grafo compartido = new Grafo();
        Grafo auxiliar = new Grafo();
        for (String area : AREAS) {
            grafos.put(area, "auxiliar".equals(area) ? auxiliar : compartido);
        }
        nombrePrincipal = "Grafo 1";
        nombreAuxiliar = "Grafo 2";
        resultado = ResultadoGrafo.informacion("Grafos",
                "Construya un grafo; estará disponible en todos los módulos.");
        grafoResultado = null;
    }

    public Map<String, Grafo> getGrafos() {
        return grafos;
    }

    public Grafo getGrafo(String cual) {
        Grafo grafo = grafos.get(cual == null ? "principal" : cual);
        if (grafo == null) {
            throw new IllegalArgumentException(
                    "Área de trabajo desconocida: " + cual);
        }
        return grafo;
    }

    public ResultadoGrafo getResultado() {
        return resultado;
    }

    public Grafo getGrafoResultado() {
        return grafoResultado;
    }

    /** Nombre asignado a un área, para diferenciar los dos grafos. */
    public String getNombre(String cual) {
        return "auxiliar".equals(cual) ? nombreAuxiliar : nombrePrincipal;
    }

    /** Asigna el nombre visible de un área. */
    public void setNombre(String cual, String nombre) {
        if ("auxiliar".equals(cual)) {
            nombreAuxiliar = nombre;
        } else {
            nombrePrincipal = nombre;
        }
    }

    /** Ejecuta una acción de edición sobre un área de trabajo. */
    public ResultadoGrafo editar(String cual, String accion,
            Map<String, String> parametros) {
        Grafo grafo = getGrafo(cual);
        switch (accion == null ? "" : accion) {
            case "generar": {
                int cantidad = entero(parametros, "cantidad", 1);
                if (cantidad < 1 || cantidad > 50) {
                    throw new IllegalArgumentException(
                            "La cantidad de vértices debe estar entre 1 y 50.");
                }
                String tipo = texto(parametros, "tipo");
                if (tipo.isBlank()) {
                    tipo = "numeros";
                }
                int creados = grafo.generarVertices(cantidad, tipo);
                return confirmar("Vértices generados",
                        "Se agregaron " + creados + " vértices.");
            }
            case "vertice": {
                String nombre = texto(parametros, "nombre");
                double x = decimal(parametros, "x", 120);
                double y = decimal(parametros, "y", 120);
                if (!grafo.agregarVertice(nombre, x, y)) {
                    throw new IllegalArgumentException(
                            "El vértice '" + nombre + "' ya existe o el nombre está vacío.");
                }
                // Todo vértice nuevo entra al círculo; se reubican los existentes.
                grafo.disponerEnCirculo();
                return confirmar("Vértice agregado",
                        "Vértice '" + nombre + "' agregado al grafo en disposición circular.");
            }
            case "arista": {
                String nombre = texto(parametros, "nombre");
                String origen = texto(parametros, "origen");
                String destino = texto(parametros, "destino");
                double peso = decimal(parametros, "peso", 1);
                if (!grafo.agregarArista(nombre, origen, destino, peso)) {
                    throw new IllegalArgumentException(
                            "Faltan datos para crear la arista o los vértices no existen.");
                }
                return confirmar("Arista agregada",
                        "Arista '" + nombre + "' agregada correctamente.");
            }
            case "eliminarVertice": {
                String nombre = texto(parametros, "nombre");
                if (!grafo.eliminarVertice(nombre)) {
                    throw new IllegalArgumentException(
                            "El vértice '" + nombre + "' no existe.");
                }
                return confirmar("Eliminación de vértice",
                        "Vértice '" + nombre + "' eliminado junto con sus aristas.");
            }
            case "eliminarArista": {
                String nombre = texto(parametros, "nombre");
                if (!grafo.eliminarArista(nombre)) {
                    throw new IllegalArgumentException(
                            "La arista '" + nombre + "' no existe en el grafo.");
                }
                return confirmar("Eliminación de arista",
                        "Arista '" + nombre + "' eliminada correctamente.");
            }
            case "renombrar": {
                String anterior = texto(parametros, "nombre");
                String nuevo = texto(parametros, "nuevo");
                if (!grafo.contieneVertice(anterior)) {
                    throw new IllegalArgumentException(
                            "El vértice '" + anterior + "' no existe.");
                }
                if (nuevo.isBlank() || grafo.contieneVertice(nuevo)) {
                    throw new IllegalArgumentException(
                            "El nuevo nombre no puede estar vacío ni repetirse.");
                }
                Vertice v = grafo.vertice(anterior);
                grafo.getVertices().remove(anterior);
                grafo.getVertices().put(nuevo,
                        new Vertice(nuevo, v.getX(), v.getY()));
                for (Arista a : grafo.getAristas()) {
                    if (a.getOrigen().equals(anterior)) {
                        a.setOrigen(nuevo);
                    }
                    if (a.getDestino().equals(anterior)) {
                        a.setDestino(nuevo);
                    }
                }
                return confirmar("Vértice renombrado",
                        "Vértice '" + anterior + "' renombrado como '" + nuevo + "'.");
            }
            case "mover": {
                String nombre = texto(parametros, "nombre");
                Vertice v = grafo.vertice(nombre);
                if (v == null) {
                    throw new IllegalArgumentException(
                            "El vértice '" + nombre + "' no existe.");
                }
                v.setX(decimal(parametros, "x", v.getX()));
                v.setY(decimal(parametros, "y", v.getY()));
                return confirmar("Vértice movido",
                        "Vértice '" + nombre + "' reubicado en el lienzo.");
            }
            case "limpiar": {
                grafo.limpiar();
                return confirmar("Grafo limpiado", "Grafo limpiado.");
            }
            case "dirigido": {
                grafo.setDirigido(leerBandera(parametros, "valor"));
                return confirmar("Dirección actualizada",
                        "El grafo ahora es "
                        + (grafo.isDirigido() ? "dirigido" : "no dirigido") + ".");
            }
            case "nombrar": {
                String nombre = texto(parametros, "nombre");
                if (nombre.isEmpty()) {
                    nombre = "auxiliar".equals(cual) ? "Grafo 2" : "Grafo 1";
                }
                setNombre(cual, nombre);
                return confirmar("Grafo nombrado", "Grafo renombrado a '" + nombre + "'.");
            }
            case "copiar": {
                String destino = texto(parametros, "destinoGrafo");
                Grafo otro = getGrafo(destino);
                Grafo copia = grafo.copia();
                otro.limpiar();
                for (Vertice v : copia.getVertices().values()) {
                    otro.agregarVertice(v.getNombre(), v.getX(), v.getY());
                }
                for (Arista a : copia.getAristas()) {
                    otro.agregarArista(a.getNombre(), a.getOrigen(),
                            a.getDestino(), a.getPeso());
                }
                otro.setDirigido(copia.isDirigido());
                return confirmar("Grafo copiado",
                        "El contenido de " + cual + " se copió en " + destino + ".");
            }
            case "disponer": {
                if (leerBandera(parametros, "circulo")) {
                    grafo.disponerEnCirculo();
                } else {
                    grafo.disponerEnMalla();
                }
                return confirmar("Disposición actualizada",
                        "Los vértices se reubicaron automáticamente.");
            }
            default:
                throw new IllegalArgumentException("Acción de edición desconocida: " + accion);
        }
    }

    /** Carga un grafo desde el formato JSON del editor de Python. */
    public ResultadoGrafo cargar(String cual, String json) {
        Grafo grafo = getGrafo(cual);
        boolean dirigido = grafo.isDirigido();
        Grafo cargado = LectorJsonGrafo.leer(json, dirigido);
        grafo.limpiar();
        for (Vertice v : cargado.getVertices().values()) {
            grafo.agregarVertice(v.getNombre(), v.getX(), v.getY());
        }
        for (Arista a : cargado.getAristas()) {
            grafo.agregarArista(a.getNombre(), a.getOrigen(), a.getDestino(),
                    a.getPeso());
        }
        return confirmar("Grafo cargado",
                "Grafo cargado correctamente en el lienzo compartido.");
    }

    /** Exporta el grafo compartido en el mismo JSON que usa el editor de Python. */
    public String exportar(String cual) {
        return aJson(getGrafo(cual));
    }

    /** Ejecuta una operación unitaria o binaria. */
    public ResultadoGrafo operacion(String nombre, Map<String, String> parametros) {
        Grafo principal = getGrafo("principal");
        Grafo auxiliar = getGrafo("auxiliar");
        ResultadoGrafo ejecutado;
        switch (nombre == null ? "" : nombre) {
            case "fusion":
                ejecutado = AlgoritmosOperaciones.fusion(principal,
                        texto(parametros, "v1"), texto(parametros, "v2"));
                break;
            case "eliminarVertice":
                ejecutado = AlgoritmosOperaciones.eliminarVertice(principal,
                        texto(parametros, "nombre"));
                break;
            case "contraccion":
                ejecutado = AlgoritmosOperaciones.contraccion(principal,
                        texto(parametros, "nombre"));
                break;
            case "adicion":
                ejecutado = AlgoritmosOperaciones.adicion(principal,
                        texto(parametros, "nombre"), texto(parametros, "origen"),
                        texto(parametros, "destino"), decimal(parametros, "peso", 1));
                break;
            case "eliminarArista":
                ejecutado = AlgoritmosOperaciones.eliminarArista(principal,
                        texto(parametros, "nombre"));
                break;
            case "union":
                ejecutado = AlgoritmosOperaciones.union(principal, auxiliar);
                break;
            case "interseccion":
                ejecutado = AlgoritmosOperaciones.interseccion(principal, auxiliar);
                break;
            case "sumaAnillos":
                ejecutado = AlgoritmosOperaciones.sumaAnillos(principal, auxiliar);
                break;
            case "suma":
                ejecutado = AlgoritmosOperaciones.suma(principal, auxiliar);
                break;
            case "cartesiano":
                ejecutado = AlgoritmosOperaciones.producto(principal, auxiliar, "cartesiano");
                break;
            case "tensor":
                ejecutado = AlgoritmosOperaciones.producto(principal, auxiliar, "tensor");
                break;
            case "composicion":
                ejecutado = AlgoritmosOperaciones.producto(principal, auxiliar, "composicion");
                break;
            case "complemento":
                ejecutado = AlgoritmosOperaciones.complemento(principal);
                break;
            default:
                throw new IllegalArgumentException("Operación desconocida: " + nombre);
        }
        return guardar(ejecutado);
    }

    /** Genera una de las ocho matrices de grafos. */
    public ResultadoGrafo matriz(int tipo) {
        return guardar(AlgoritmosMatrices.generar(getGrafo("principal"), tipo));
    }

    /** Ejecuta uno de los algoritmos de rutas o de árboles. */
    public ResultadoGrafo algoritmo(String nombre, Map<String, String> parametros) {
        ResultadoGrafo ejecutado;
        switch (nombre == null ? "" : nombre) {
            case "dijkstra":
                ejecutado = AlgoritmosRutas.dijkstra(getGrafo("algoritmos"),
                        texto(parametros, "origen"), texto(parametros, "destino"));
                break;
            case "bellman":
                ejecutado = AlgoritmosRutas.bellmanFord(getGrafo("algoritmos"),
                        texto(parametros, "origen"), texto(parametros, "destino"));
                break;
            case "floyd":
                ejecutado = AlgoritmosRutas.floydWarshall(getGrafo("algoritmos"),
                        entero(parametros, "k", 0));
                break;
            case "expansionMin":
                ejecutado = AlgoritmosArboles.expansion(getGrafo("arbol1"), true);
                break;
            case "expansionMax":
                ejecutado = AlgoritmosArboles.expansion(getGrafo("arbol1"), false);
                break;
            case "centro":
                ejecutado = AlgoritmosArboles.centro(getGrafo("centro"));
                break;
            case "distancia":
                ejecutado = AlgoritmosArboles.distanciaArboles(
                        getGrafo("dist1"), getGrafo("dist2"));
                break;
            default:
                throw new IllegalArgumentException("Algoritmo desconocido: " + nombre);
        }
        return guardar(ejecutado);
    }

    /** Ejecuta coloreado, independencia, dominación o pareamiento. */
    public ResultadoGrafo analisis(String nombre, Map<String, String> parametros) {
        Grafo grafo = getGrafo("principal");
        ResultadoGrafo ejecutado;
        switch (nombre == null ? "" : nombre) {
            case "coloreadoVertices":
                ejecutado = AlgoritmosColoreado.vertices(grafo);
                break;
            case "coloreadoAristas":
                ejecutado = AlgoritmosColoreado.aristas(grafo);
                break;
            case "independenciaVertices":
                ejecutado = AlgoritmosConjuntos.verticesIndependientes(grafo);
                break;
            case "independenciaAristas":
                ejecutado = AlgoritmosConjuntos.aristasIndependientes(grafo);
                break;
            case "dominantes":
                ejecutado = AlgoritmosConjuntos.dominantes(grafo);
                break;
            case "pareamiento":
                ejecutado = AlgoritmosConjuntos.pareamiento(grafo);
                break;
            case "manual":
                ejecutado = colorearManual(parametros);
                break;
            default:
                throw new IllegalArgumentException("Análisis desconocido: " + nombre);
        }
        return guardar(ejecutado);
    }

    private ResultadoGrafo colorearManual(Map<String, String> parametros) {
        if (resultado == null) {
            resultado = ResultadoGrafo.informacion("Coloreado manual",
                    "Primero ejecute un análisis para tener un resultado.");
        }
        String objeto = texto(parametros, "objeto");
        int color = entero(parametros, "color", 0);
        resultado.color(objeto, color);
        resultado.paso(new PasoGrafo(resultado.getPasos().size() + 1,
                "Se asignó manualmente el color " + color + " al elemento '"
                + objeto + "' sobre el resultado ya calculado."));
        return resultado;
    }

    private ResultadoGrafo guardar(ResultadoGrafo ejecutado) {
        this.resultado = ejecutado;
        this.grafoResultado = ejecutado.getGrafo();
        return ejecutado;
    }

    private ResultadoGrafo confirmar(String titulo, String mensaje) {
        ResultadoGrafo confirmacion = ResultadoGrafo.informacion(titulo, mensaje);
        confirmacion.paso(new PasoGrafo(1, "Acción ejecutada: " + titulo + "."));
        confirmacion.paso(new PasoGrafo(2,
                "Se aplicó el cambio sobre el grafo activo: " + mensaje));
        return guardar(confirmacion);
    }

    /** Serializa un área al formato {"v":[...],"a":[...]} de Python. */
    public String aJson(Grafo grafo) {
        StringBuilder json = new StringBuilder("{\"v\":[");
        boolean primero = true;
        for (Vertice v : grafo.getVertices().values()) {
            if (!primero) {
                json.append(',');
            }
            primero = false;
            json.append("{\"n\":").append(cadena(v.getNombre()))
                    .append(",\"x\":").append(numero(v.getX()))
                    .append(",\"y\":").append(numero(v.getY())).append('}');
        }
        json.append("],\"a\":[");
        primero = true;
        for (Arista a : grafo.getAristas()) {
            if (!primero) {
                json.append(',');
            }
            primero = false;
            json.append("{\"n\":").append(cadena(a.getNombre()))
                    .append(",\"v1\":").append(cadena(a.getOrigen()))
                    .append(",\"v2\":").append(cadena(a.getDestino()))
                    .append(",\"p\":").append(numero(a.getPeso())).append('}');
        }
        return json.append("]}").toString();
    }

    private static String numero(double valor) {
        if (Double.isInfinite(valor) || Double.isNaN(valor)) {
            return "0";
        }
        if (Math.abs(valor - Math.rint(valor)) < 1e-9) {
            return String.valueOf((long) Math.rint(valor));
        }
        return String.valueOf(valor);
    }

    private static String cadena(String texto) {
        if (texto == null) {
            return "null";
        }
        StringBuilder salida = new StringBuilder("\"");
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"': salida.append("\\\""); break;
                case '\\': salida.append("\\\\"); break;
                case '\n': salida.append("\\n"); break;
                case '\r': salida.append("\\r"); break;
                case '\t': salida.append("\\t"); break;
                default: salida.append(c);
            }
        }
        return salida.append('"').toString();
    }

    private static String texto(Map<String, String> parametros, String clave) {
        String valor = parametros.get(clave);
        return valor == null ? "" : valor.trim();
    }

    private static int entero(Map<String, String> parametros, String clave, int defecto) {
        String valor = parametros.get(clave);
        if (valor == null || valor.isBlank()) {
            return defecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El parámetro " + clave + " debe ser un número entero.");
        }
    }

    private static double decimal(Map<String, String> parametros, String clave,
            double defecto) {
        String valor = parametros.get(clave);
        if (valor == null || valor.isBlank()) {
            return defecto;
        }
        try {
            return Double.parseDouble(valor.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El parámetro " + clave + " debe ser un número.");
        }
    }

    private static boolean leerBandera(Map<String, String> parametros, String clave) {
        String valor = parametros.get(clave);
        return valor != null && (valor.equals("1")
                || valor.equalsIgnoreCase("true") || valor.equalsIgnoreCase("s"));
    }

    /** Nombre de la categoría activa (para encabezados del resultado). */
    public List<String> areas() {
        List<String> lista = new ArrayList<>();
        for (String area : AREAS) {
            lista.add(area);
        }
        return lista;
    }
}
