package Controller;

import Model.excepciones.ExcepcionEstructura;
import Model.indices.CalculoIndicePrimario;
import Model.indices.IndicePrimario;
import Model.indices.ResultadoIndicePrimario;

/**
 * ============================================================================
 * GESTOR DEL ÍNDICE PRIMARIO (BÚSQUEDA POR BLOQUES)
 * ============================================================================
 *
 * Fachada de la vista hacia el archivo ordenado por bloques con índice
 * primario. Maneja configuración (cifras de la clave + capacidad del bloque),
 * alta/baja de claves y la búsqueda por bloques con sus pasos.
 */
public class GestorIndicePrimario {

    /** Archivo ordenado por bloques con índice primario activo. */
    private IndicePrimario estructura;

    /** Cifras de la clave vigentes (para reconfiguraciones ligeras). */
    private int digitosClave;

    /** Registros por bloque vigentes. */
    private int capacidadBloque;

    /**
     * Crea el gestor con una estructura por defecto (4 cifras, bloques de 3).
     *
     * @throws ExcepcionEstructura si la configuración por defecto fallara.
     */
    public GestorIndicePrimario() throws ExcepcionEstructura {
        configurar(4, 3);
    }

    /**
     * (Re)configura la búsqueda por bloques creando un archivo nuevo vacío.
     *
     * @param digitosClave    cifras exactas de la clave (1..7).
     * @param capacidadBloque registros por bloque (1..8).
     * @throws ExcepcionEstructura configuración inválida.
     */
    public void configurar(int digitosClave, int capacidadBloque)
            throws ExcepcionEstructura {
        this.estructura = new IndicePrimario(digitosClave, capacidadBloque);
        this.digitosClave = digitosClave;
        this.capacidadBloque = capacidadBloque;
    }

    /**
     * Inserta una clave en el archivo manteniendo orden y bloques.
     *
     * @param clave valor a almacenar.
     * @throws ExcepcionEstructura rango inválido o duplicado.
     */
    public void insertar(int clave) throws ExcepcionEstructura {
        estructura.insertar(clave);
    }

    /**
     * Elimina una clave del archivo.
     *
     * @param clave valor a eliminar.
     * @throws ExcepcionEstructura estructura vacía o clave inexistente.
     */
    public void eliminar(int clave) throws ExcepcionEstructura {
        estructura.eliminar(clave);
    }

    /**
     * Búsqueda por bloques (índice primario) con sus pasos.
     *
     * @param clave valor a localizar.
     * @return resultado con pasos y resumen.
     * @throws ExcepcionEstructura clave inválida.
     */
    public ResultadoIndicePrimario buscar(int clave)
            throws ExcepcionEstructura {
        return estructura.buscar(clave);
    }

    /**
     * Vacía el archivo conservando la configuración activa (equivale a
     * volver a crear la estructura).
     *
     * @throws ExcepcionEstructura si el recreado fallara.
     */
    public void reiniciar() throws ExcepcionEstructura {
        configurar(digitosClave, capacidadBloque);
    }

    /**
     * Calcula el dimensionamiento físico del archivo y los accesos de la
     * búsqueda con la lógica de la pizarra (bfr, b, bfr_i, b_i y accesos).
     *
     * @param capacidadBloqueBytes   capacidad del bloque B en bytes.
     * @param tamRegistroBytes       tamaño del registro dato R en bytes.
     * @param numRegistros           registros del archivo r.
     * @param tamRegistroIndiceBytes tamaño del registro índice R_i en bytes.
     * @return cálculo con todos los valores intermedios.
     * @throws ExcepcionEstructura parámetros inválidos.
     */
    public CalculoIndicePrimario calcular(long capacidadBloqueBytes,
            long tamRegistroBytes, long numRegistros,
            long tamRegistroIndiceBytes) throws ExcepcionEstructura {
        return new CalculoIndicePrimario(capacidadBloqueBytes,
                tamRegistroBytes, numRegistros, tamRegistroIndiceBytes);
    }

    /** @return la estructura activa para consultas de solo lectura. */
    public IndicePrimario getEstructura() {
        return estructura;
    }

    /** @return true si la estructura existe y está lista para operar. */
    public boolean isSeleccionHecha() {
        return estructura != null;
    }

    /** @return cifras de la clave configuradas. */
    public int getDigitosClave() {
        return digitosClave;
    }

    /** @return registros por bloque configurados. */
    public int getCapacidadBloque() {
        return capacidadBloque;
    }
}