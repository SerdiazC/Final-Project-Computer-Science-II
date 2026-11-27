package Model.indices;

import java.util.Collections;
import java.util.List;

/**
 * ============================================================================
 * RESULTADO DE LA BÚSQUEDA POR BLOQUES (ÍNDICE PRIMARIO)
 * ============================================================================
 *
 * Paquete de datos que devuelve {@link IndicePrimario#buscar(int)}: si la
 * clave fue encontrada, en qué bloque y en qué registro, la lista completa
 * de pasos recorridos (índice -> acceso -> bloque) y un mensaje resumen.
 */
public class ResultadoIndicePrimario {

    /** true si la clave se localizó dentro del archivo de bloques. */
    private final boolean encontrada;

    /** Clave que se buscó. */
    private final int claveBuscada;

    /** Número del bloque que fue leído (-1 si la estructura estaba vacía). */
    private final int bloqueLeido;

    /** Registro dentro del bloque donde está la clave (-1 si no se halló). */
    private final int posicion;

    /** Pasos pedagógicos de la búsqueda (índice -> acceso -> bloque). */
    private final List<PasoBloqueIndice> pasos;

    /** Mensaje resumen para la vista. */
    private final String mensaje;

    /**
     * Constructor privado: se crean resultados con las fábricas estáticas.
     */
    private ResultadoIndicePrimario(int claveBuscada, boolean encontrada,
            int bloqueLeido, int posicion, List<PasoBloqueIndice> pasos,
            String mensaje) {
        this.claveBuscada = claveBuscada;
        this.encontrada = encontrada;
        this.bloqueLeido = bloqueLeido;
        this.posicion = posicion;
        this.pasos = Collections.unmodifiableList(pasos);
        this.mensaje = mensaje;
    }

    /**
     * @param claveBuscada clave que se estaba buscando.
     * @param bloqueLeido  bloque en el que se localizó.
     * @param posicion     registro dentro del bloque con la clave.
     * @param pasos        pasos de la búsqueda.
     * @return resultado de búsqueda EXITOSA.
     */
    public static ResultadoIndicePrimario exitosa(int claveBuscada,
            int bloqueLeido, int posicion, List<PasoBloqueIndice> pasos) {
        return new ResultadoIndicePrimario(claveBuscada, true, bloqueLeido,
                posicion, pasos,
                "La clave " + claveBuscada + " SÍ está en el archivo: se lee el "
                        + "bloque " + bloqueLeido + " (registro " + posicion
                        + "). No fue necesario cargar el resto de bloques.");
    }

    /**
     * @param claveBuscada clave que se estaba buscando.
     * @param bloqueLeido  último bloque examinado (-1 si la estructura
     *                     estaba vacía o no hubo bloque que leer).
     * @param mensaje      explicación de por qué no se encontró.
     * @param pasos        pasos de la búsqueda.
     * @return resultado de búsqueda FALLIDA.
     */
    public static ResultadoIndicePrimario fallida(int claveBuscada,
            int bloqueLeido, String mensaje, List<PasoBloqueIndice> pasos) {
        return new ResultadoIndicePrimario(claveBuscada, false, bloqueLeido, -1,
                pasos, mensaje);
    }

    /** @return true si la clave fue localizada en el archivo. */
    public boolean isEncontrada() {
        return encontrada;
    }

    /** @return clave que se buscaba. */
    public int getClaveBuscada() {
        return claveBuscada;
    }

    /** @return bloque leído durante la búsqueda (-1 si no hubo). */
    public int getBloqueLeido() {
        return bloqueLeido;
    }

    /** @return registro del bloque con la clave (-1 si no se halló). */
    public int getPosicion() {
        return posicion;
    }

    /** @return pasos pedagógicos de la búsqueda (solo lectura). */
    public List<PasoBloqueIndice> getPasos() {
        return pasos;
    }

    /** @return mensaje resumen para la vista. */
    public String getMensaje() {
        return mensaje;
    }
}