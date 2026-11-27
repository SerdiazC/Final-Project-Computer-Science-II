package Model.indices;

/**
 * ============================================================================
 * PASO DE LA BÚSQUEDA POR BLOQUES (ÍNDICE PRIMARIO)
 * ============================================================================
 *
 * Cada paso describe UNA operación elemental de la búsqueda por bloques.
 * La zona indica DÓNDE ocurrió:
 *
 *   INDICE     -> comparación dentro del índice primario (búsqueda binaria
 *                 sobre las primeras claves de cada bloque).
 *   ACCESO     -> salto del índice al archivo: se lee EXCLUSIVAMENTE el
 *                 bloque candidato desde la memoria externa.
 *   PRINCIPAL  -> comparación registro a registro dentro del bloque leído.
 *
 * Los mensajes son las pizarras pedagógicas que la vista muestra en su log.
 */
public class PasoBloqueIndice {

    /** Número de orden del paso dentro de la búsqueda (base 1). */
    private final int numeroPaso;

    /** Zona afectada: {@link IndicePrimario#ZONA_INDICE} u otros. */
    private final String zona;

    /** Bloque implicado (-1 si el paso ocurre solo en el índice). */
    private final int bloque;

    /** Posición comparada en el índice o en el bloque leído (-1 si no aplica). */
    private final int posicion;

    /** Clave contra la que se comparó la buscada (-1 si no aplica). */
    private final int claveComparada;

    /** Límite inferior vigente de la búsqueda binaria del índice (-1 si n/a). */
    private final int limiteInferior;

    /** Límite superior vigente de la búsqueda binaria del índice (-1 si n/a). */
    private final int limiteSuperior;

    /** Explicación legible del paso para el log de la vista. */
    private final String descripcion;

    /**
     * @param numeroPaso     orden del paso (base 1).
     * @param zona           zona donde ocurre (INDICE / ACCESO / PRINCIPAL).
     * @param bloque         bloque implicado (-1 si no aplica).
     * @param posicion       posición comparada (-1 si no aplica).
     * @param claveComparada clave usada en la comparación (-1 si no aplica).
     * @param limiteInferior límite inferior de la binaria en el índice.
     * @param limiteSuperior límite superior de la binaria en el índice.
     * @param descripcion    mensaje pedagógico del paso.
     */
    public PasoBloqueIndice(int numeroPaso, String zona, int bloque, int posicion,
            int claveComparada, int limiteInferior, int limiteSuperior,
            String descripcion) {
        this.numeroPaso = numeroPaso;
        this.zona = zona;
        this.bloque = bloque;
        this.posicion = posicion;
        this.claveComparada = claveComparada;
        this.limiteInferior = limiteInferior;
        this.limiteSuperior = limiteSuperior;
        this.descripcion = descripcion;
    }

    /** @return número de orden del paso (base 1). */
    public int getNumeroPaso() {
        return numeroPaso;
    }

    /** @return zona afectada (INDICE, ACCESO o PRINCIPAL). */
    public String getZona() {
        return zona;
    }

    /** @return bloque implicado (-1 si el paso ocurre solo en el índice). */
    public int getBloque() {
        return bloque;
    }

    /** @return posición comparada en el índice o en el bloque (-1 si n/a). */
    public int getPosicion() {
        return posicion;
    }

    /** @return clave usada en la comparación (-1 si no aplica). */
    public int getClaveComparada() {
        return claveComparada;
    }

    /** @return límite inferior de la búsqueda binaria del índice (-1 si n/a). */
    public int getLimiteInferior() {
        return limiteInferior;
    }

    /** @return límite superior de la búsqueda binaria del índice (-1 si n/a). */
    public int getLimiteSuperior() {
        return limiteSuperior;
    }

    /** @return explicación legible del paso. */
    public String getDescripcion() {
        return descripcion;
    }
}