package Model.grafos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Resultado de una operación de grafos, preparado para serializar a JSON. */
public class ResultadoGrafo {

    /** Tipo de presentación: "texto", "grafo" o "matrices". */
    private final String tipo;
    private final String titulo;
    private String mensaje;
    private final List<String> lineas = new ArrayList<>();
    private final List<Matriz> matrices = new ArrayList<>();
    private final List<PasoGrafo> pasos = new ArrayList<>();
    private final List<String> verticesResaltados = new ArrayList<>();
    private final List<Integer> aristasResaltadas = new ArrayList<>();
    private final Map<String, Integer> colores = new LinkedHashMap<>();
    private Grafo grafo;

    public ResultadoGrafo(String tipo, String titulo, String mensaje) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.mensaje = mensaje;
    }

    public static ResultadoGrafo informacion(String titulo, String mensaje) {
        return new ResultadoGrafo("texto", titulo, mensaje);
    }

    public ResultadoGrafo linea(String texto) {
        lineas.add(texto);
        return this;
    }

    public ResultadoGrafo matriz(Matriz matriz) {
        matrices.add(matriz);
        return this;
    }

    public ResultadoGrafo paso(PasoGrafo paso) {
        pasos.add(paso);
        return this;
    }

    public ResultadoGrafo resaltarVertice(String nombre) {
        verticesResaltados.add(nombre);
        return this;
    }

    public ResultadoGrafo resaltarArista(int indice) {
        aristasResaltadas.add(indice);
        return this;
    }

    /** Ajusta los resaltados cuando el resultado se dibuja en otro grafo. */
    public ResultadoGrafo limpiarResaltados() {
        verticesResaltados.clear();
        aristasResaltadas.clear();
        return this;
    }

    public ResultadoGrafo color(String vertice, int color) {
        colores.put(vertice, color);
        return this;
    }

    public ResultadoGrafo conGrafo(Grafo grafo) {
        this.grafo = grafo;
        return this;
    }

    public String getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public List<String> getLineas() {
        return lineas;
    }

    public List<Matriz> getMatrices() {
        return matrices;
    }

    public List<PasoGrafo> getPasos() {
        return pasos;
    }

    public List<String> getVerticesResaltados() {
        return verticesResaltados;
    }

    public List<Integer> getAristasResaltadas() {
        return aristasResaltadas;
    }

    public Map<String, Integer> getColores() {
        return colores;
    }

    public Grafo getGrafo() {
        return grafo;
    }
}
