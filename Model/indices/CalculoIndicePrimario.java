package Model.indices;

import Model.excepciones.ConfiguracionInvalidaException;

/**
 * ============================================================================
 * CÁLCULO FÍSICO DEL ARCHIVO POR BLOQUES CON ÍNDICE PRIMARIO
 * ============================================================================
 *
 * Aplica la lógica de la pizarra para dimensionar el archivo y estimar el
 * coste de la búsqueda:
 *
 *   B    capacidad del bloque en bytes.
 *   R    tamaño del registro dato en bytes.
 *   r    cantidad de registros del archivo.
 *   R_i  tamaño del registro índice en bytes.
 *
 *   bfr   = floor(B / R)     registros dato por bloque.
 *   b     = ceil(r / bfr)    bloques de datos del archivo.
 *   bfr_i = floor(B / R_i)   entradas de índice por bloque.
 *   El índice primario NO es denso: guarda UNA entrada por bloque
 *   (la primera clave), igual que el demo visual de la vista.
 *   b_i   = ceil(b / bfr_i)  bloques del índice primario.
 *   accesos = ceil(log2(b_i)) + 1
 *           (búsqueda binaria sobre el índice + lectura del bloque dato).
 *
 * Ejemplo de la pizarra (B=4096, R=120, r=500000, R_i=15):
 * bfr=34, b=14706, bfr_i=273, b_i=54, accesos=6+1=7.
 */
public class CalculoIndicePrimario {

    /** Capacidad del bloque en bytes (B). */
    private final long capacidadBloqueBytes;

    /** Tamaño del registro dato en bytes (R). */
    private final long tamRegistroBytes;

    /** Cantidad de registros del archivo (r). */
    private final long numRegistros;

    /** Tamaño del registro índice en bytes (R_i). */
    private final long tamRegistroIndiceBytes;

    /** Registros dato por bloque: floor(B / R). */
    private final long factorBloque;

    /** Bloques de datos: ceil(r / bfr). */
    private final long numBloquesDatos;

    /** Entradas de índice por bloque: floor(B / R_i). */
    private final long factorBloqueIndice;

    /** Bloques del índice primario: ceil(b / bfr_i). */
    private final long numBloquesIndice;

    /** Capacidad total del índice: b_i * bfr_i entradas. */
    private final long capacidadTotalIndice;

    /** Niveles de la búsqueda binaria del índice: ceil(log2(b_i)). */
    private final long nivelesBinaria;

    /** Accesos a bloque estimados: niveles + 1 (lectura del dato). */
    private final long accesos;

    /**
     * @param capacidadBloqueBytes  capacidad del bloque B en bytes (&gt; 0).
     * @param tamRegistroBytes      tamaño del registro dato R en bytes
     *                              (debe caber en el bloque).
     * @param numRegistros          registros del archivo r (&gt;= 0).
     * @param tamRegistroIndiceBytes tamaño del registro índice R_i en bytes
     *                              (debe caber en el bloque).
     * @throws ConfiguracionInvalidaException si los parámetros son inválidos.
     */
    public CalculoIndicePrimario(long capacidadBloqueBytes,
            long tamRegistroBytes, long numRegistros,
            long tamRegistroIndiceBytes)
            throws ConfiguracionInvalidaException {
        validar(capacidadBloqueBytes, tamRegistroBytes, numRegistros,
                tamRegistroIndiceBytes);

        this.capacidadBloqueBytes = capacidadBloqueBytes;
        this.tamRegistroBytes = tamRegistroBytes;
        this.numRegistros = numRegistros;
        this.tamRegistroIndiceBytes = tamRegistroIndiceBytes;

        this.factorBloque = capacidadBloqueBytes / tamRegistroBytes;
        this.numBloquesDatos = (numRegistros == 0) ? 0
                : techoDivision(numRegistros, factorBloque);
        this.factorBloqueIndice = capacidadBloqueBytes
                / tamRegistroIndiceBytes;
        this.numBloquesIndice = (numBloquesDatos == 0) ? 0
                : techoDivision(numBloquesDatos, factorBloqueIndice);
        this.capacidadTotalIndice = numBloquesIndice * factorBloqueIndice;
        this.nivelesBinaria = (numBloquesIndice <= 1) ? 0
                : techoLog2(numBloquesIndice);
        this.accesos = (numBloquesIndice == 0) ? 0 : nivelesBinaria + 1;
    }

    /**
     * @throws ConfiguracionInvalidaException si B, R, r o R_i son inválidos
     *         o si un registro no cabe en el bloque.
     */
    private static void validar(long capacidadBloqueBytes,
            long tamRegistroBytes, long numRegistros,
            long tamRegistroIndiceBytes)
            throws ConfiguracionInvalidaException {
        if (capacidadBloqueBytes <= 0) {
            throw new ConfiguracionInvalidaException(
                    "La capacidad del bloque B debe ser mayor que 0 bytes.");
        }
        if (tamRegistroBytes <= 0) {
            throw new ConfiguracionInvalidaException(
                    "El tamaño del registro dato R debe ser mayor que 0 bytes.");
        }
        if (tamRegistroIndiceBytes <= 0) {
            throw new ConfiguracionInvalidaException(
                    "El tamaño del registro índice R_i debe ser mayor que "
                            + "0 bytes.");
        }
        if (tamRegistroBytes > capacidadBloqueBytes) {
            throw new ConfiguracionInvalidaException(
                    "El registro dato (" + tamRegistroBytes + " bytes) no cabe "
                            + "en un bloque de " + capacidadBloqueBytes
                            + " bytes.");
        }
        if (tamRegistroIndiceBytes > capacidadBloqueBytes) {
            throw new ConfiguracionInvalidaException(
                    "El registro índice (" + tamRegistroIndiceBytes
                            + " bytes) no cabe en un bloque de "
                            + capacidadBloqueBytes + " bytes.");
        }
        if (numRegistros < 0) {
            throw new ConfiguracionInvalidaException(
                    "La cantidad de registros r no puede ser negativa.");
        }
    }

    /** @return división entera redondeada hacia arriba (a, b &gt; 0). */
    private static long techoDivision(long dividendo, long divisor) {
        return (dividendo + divisor - 1) / divisor;
    }

    /**
     * @param bloques cantidad de bloques del índice (&gt; 1).
     * @return ceil(log2(bloques)) sin usar punto flotante.
     */
    private static long techoLog2(long bloques) {
        return 64 - Long.numberOfLeadingZeros(bloques - 1);
    }

    /** @return capacidad del bloque B en bytes. */
    public long getCapacidadBloqueBytes() {
        return capacidadBloqueBytes;
    }

    /** @return tamaño del registro dato R en bytes. */
    public long getTamRegistroBytes() {
        return tamRegistroBytes;
    }

    /** @return registros del archivo r. */
    public long getNumRegistros() {
        return numRegistros;
    }

    /** @return tamaño del registro índice R_i en bytes. */
    public long getTamRegistroIndiceBytes() {
        return tamRegistroIndiceBytes;
    }

    /** @return registros dato por bloque: floor(B / R). */
    public long getFactorBloque() {
        return factorBloque;
    }

    /** @return bloques de datos: ceil(r / bfr). */
    public long getNumBloquesDatos() {
        return numBloquesDatos;
    }

    /**
     * @return entradas del índice primario: una por bloque de datos
     *         (índice NO denso).
     */
    public long getEntradasIndice() {
        return numBloquesDatos;
    }

    /** @return entradas de índice por bloque: floor(B / R_i). */
    public long getFactorBloqueIndice() {
        return factorBloqueIndice;
    }

    /** @return bloques del índice: ceil(b / bfr_i). */
    public long getNumBloquesIndice() {
        return numBloquesIndice;
    }

    /** @return capacidad total del índice: b_i * bfr_i entradas. */
    public long getCapacidadTotalIndice() {
        return capacidadTotalIndice;
    }

    /** @return niveles binarios sobre el índice: ceil(log2(b_i)). */
    public long getNivelesBinaria() {
        return nivelesBinaria;
    }

    /** @return accesos a bloque estimados: niveles + 1 (0 si está vacío). */
    public long getAccesos() {
        return accesos;
    }
}