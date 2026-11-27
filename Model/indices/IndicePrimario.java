package Model.indices;

import java.util.ArrayList;
import java.util.List;

import Model.excepciones.ClaveDuplicadaException;
import Model.excepciones.ClaveInvalidaException;
import Model.excepciones.ClaveNoEncontradaException;
import Model.excepciones.ConfiguracionInvalidaException;
import Model.excepciones.EstructuraVaciaException;
import Model.excepciones.ExcepcionEstructura;

/**
 * ============================================================================
 * ARCHIVO ORDENADO POR BLOQUES CON ÍNDICE PRIMARIO
 * ============================================================================
 *
 * Modela la técnica clásica de BÚSQUEDA POR BLOQUES:
 *
 *   - La estructura PRINCIPAL es un archivo ordenado por la clave primaria,
 *     dividido en BLOQUES de capacidad fija (la vista solo recuerda dónde
 *     inicia y termina cada bloque, sin tener que mostrar todo el archivo).
 *
 *   - La estructura ÍNDICE es dispersa: guarda ÚNICAMENTE la primera clave
 *     de cada bloque, junto con el número de bloque al que apunta.
 *
 * Búsqueda (tres fases pedagógicas, cada una con sus pasos):
 *
 *   1) INDICE      búsqueda binaria en el índice de la MAYOR clave de índice
 *                  menor o igual que la buscada -> bloque candidato.
 *   2) ACCESO      se lee SOLO ese bloque desde la memoria externa.
 *   3) PRINCIPAL   búsqueda lineal dentro del bloque leído.
 *
 * Coste: O(log nro. de bloques) en el índice + O(tamaño de bloque) en el
 * acceso. Es la base de los índices primarios de las bases de datos (ISAM);
 * si el índice crece demasiado se indexa a sí mismo (índice MULTINIVEL).
 */
public class IndicePrimario {

    /** Cantidad mínima de cifras aceptada para las claves. */
    public static final int DIGITOS_MINIMOS = 1;
    /** Cantidad máxima de cifras aceptada para las claves. */
    public static final int DIGITOS_MAXIMOS = 7;
    /** Registros mínimos por bloque. */
    public static final int CAPACIDAD_BLOQUE_MINIMA = 1;
    /** Registros máximos por bloque (para una demostración visual clara). */
    public static final int CAPACIDAD_BLOQUE_MAXIMA = 8;

    /** Zona índice primario (búsqueda binaria sobre las primeras claves). */
    public static final String ZONA_INDICE = "INDICE";
    /** Zona acceso al archivo (se lee el bloque candidato). */
    public static final String ZONA_ACCESO = "ACCESO";
    /** Zona estructura principal (búsqueda lineal dentro del bloque). */
    public static final String ZONA_PRINCIPAL = "PRINCIPAL";

    /** Cifras exactas que deben tener las claves (1..7). */
    private final int digitosClave;

    /** Cantidad máxima de claves que caben en cada bloque (1..8). */
    private final int capacidadBloque;

    /**
     * Estructura PRINCIPAL: bloques ORDENADOS entre sí y ordenados en su
     * interior. Cada bloque es una lista de claves.
     */
    private final List<List<Integer>> bloques;

    /** Cantidad total de claves almacenadas en el archivo. */
    private int cantidad;

    /**
     * Crea el archivo por bloques vacío.
     *
     * @param digitosClave    cifras exigidas a las claves (1..7).
     * @param capacidadBloque registros por bloque (1..8).
     * @throws ExcepcionEstructura si la configuración es inválida.
     */
    public IndicePrimario(int digitosClave, int capacidadBloque)
            throws ExcepcionEstructura {
        validarConfiguracion(digitosClave, capacidadBloque);
        this.digitosClave = digitosClave;
        this.capacidadBloque = capacidadBloque;
        this.bloques = new ArrayList<>();
        this.cantidad = 0;
    }

    /**
     * Verifica que la configuración respete los límites de negocio.
     *
     * @param digitosClave    cifras solicitadas.
     * @param capacidadBloque registros por bloque solicitados.
     * @throws ExcepcionEstructura si algún valor queda fuera de rango.
     */
    private static void validarConfiguracion(int digitosClave,
            int capacidadBloque) throws ExcepcionEstructura {
        if (digitosClave < DIGITOS_MINIMOS || digitosClave > DIGITOS_MAXIMOS) {
            throw new ClaveInvalidaException(
                    "La cantidad de cifras debe estar entre "
                            + DIGITOS_MINIMOS + " y " + DIGITOS_MAXIMOS + ".");
        }
        if (capacidadBloque < CAPACIDAD_BLOQUE_MINIMA
                || capacidadBloque > CAPACIDAD_BLOQUE_MAXIMA) {
            throw new ConfiguracionInvalidaException(
                    "La capacidad del bloque debe estar entre "
                            + CAPACIDAD_BLOQUE_MINIMA + " y "
                            + CAPACIDAD_BLOQUE_MAXIMA
                            + " registros para una demostración clara.");
        }
    }

    /**
     * Verifica que la clave tenga EXACTAMENTE la cantidad de cifras
     * configurada (los ceros a la izquierda no cuentan).
     *
     * @param clave valor a comprobar.
     * @throws ClaveInvalidaException si queda fuera del rango permitido.
     */
    private void validarRangoClave(int clave) throws ClaveInvalidaException {
        long minimo = obtenerValorMinimoValido();
        long maximo = obtenerValorMaximoValido();
        if (clave < minimo || clave > maximo) {
            throw new ClaveInvalidaException(
                    "La clave " + clave + " no tiene " + digitosClave
                            + " dígito(s). Debe estar entre " + minimo
                            + " y " + maximo + ".");
        }
    }

    // ========================================================================
    // ALTA
    // ========================================================================

    /**
     * Inserta una clave en el archivo manteniendo el orden global y la
     * partición en bloques (un bloque que se llena «derrama» su último
     * registro al bloque siguiente).
     *
     * @param clave valor numérico a almacenar.
     * @throws ExcepcionEstructura rango inválido o duplicado.
     */
    public void insertar(int clave) throws ExcepcionEstructura {
        validarRangoClave(clave);
        if (contieneClave(clave)) {
            throw new ClaveDuplicadaException(
                    "La clave " + clave + " ya existe en el archivo; "
                            + "no se permiten duplicados.");
        }

        int indiceBloque = bloqueDestino(clave);
        if (indiceBloque < 0) {
            bloques.add(new ArrayList<>());
            indiceBloque = 0;
        }

        List<Integer> bloque = bloques.get(indiceBloque);
        int posicion = 0;
        while (posicion < bloque.size() && bloque.get(posicion) < clave) {
            posicion++;
        }
        bloque.add(posicion, clave);
        cantidad++;

        rebalancearHaciaAdelante(indiceBloque);
    }

    /**
     * Determina en qué bloque debe vivir la clave: el PRIMER bloque cuya
     * última clave es mayor o igual que la nueva (ahí encaja por orden).
     * Si la clave es mayor que todas, se devuelve el último bloque.
     *
     * @param clave valor a insertar.
     * @return número del bloque destino, o -1 si el archivo está vacío.
     */
    private int bloqueDestino(int clave) {
        if (bloques.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < bloques.size(); i++) {
            List<Integer> bloque = bloques.get(i);
            if (bloque.get(bloque.size() - 1) >= clave) {
                return i;
            }
        }
        return bloques.size() - 1;
    }

    /**
     * Recorre los bloques desplazando el último registro de un bloque lleno
     * al inicio del siguiente, hasta que todos queden dentro de la capacidad.
     *
     * @param desde número del primer bloque a revisar.
     */
    private void rebalancearHaciaAdelante(int desde) {
        int actual = desde;
        while (actual < bloques.size()) {
            List<Integer> bloque = bloques.get(actual);
            if (bloque.size() > capacidadBloque) {
                int derramado = bloque.remove(bloque.size() - 1);
                if (actual + 1 == bloques.size()) {
                    bloques.add(new ArrayList<>());
                }
                bloques.get(actual + 1).add(0, derramado);
            }
            actual++;
        }
    }

    // ========================================================================
    // BAJA
    // ========================================================================

    /**
     * Elimina la clave del archivo y compacta los bloques (si un bloque
     * queda vacío, desaparece).
     *
     * @param clave valor a eliminar.
     * @throws ExcepcionEstructura estructura vacía o clave inexistente.
     */
    public void eliminar(int clave) throws ExcepcionEstructura {
        validarRangoClave(clave);
        if (bloques.isEmpty()) {
            throw new EstructuraVaciaException(
                    "El archivo por bloques está vacío; no hay nada que eliminar.");
        }
        for (int i = 0; i < bloques.size(); i++) {
            if (bloques.get(i).remove((Integer) clave)) {
                cantidad--;
                if (bloques.get(i).isEmpty()) {
                    bloques.remove(i);
                }
                return;
            }
        }
        throw new ClaveNoEncontradaException(
                "La clave " + clave + " no existe en el archivo; "
                        + "no se puede eliminar.");
    }

    // ========================================================================
    // CONSULTA
    // ========================================================================

    /** @return true si la clave ya está almacenada en algún bloque. */
    public boolean contieneClave(int clave) {
        for (List<Integer> bloque : bloques) {
            if (bloque.contains(clave)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Búsqueda por bloques EN TRES FASES, registrando todos los pasos para
     * animar la vista: binaria sobre el índice, acceso al bloque candidato y
     * recorrido lineal dentro del bloque.
     *
     * @param clave valor a localizar.
     * @return resultado con los pasos y el resumen de la búsqueda.
     * @throws ClaveInvalidaException si la clave no respeta la cantidad de
     *                                cifras configurada.
     */
    public ResultadoIndicePrimario buscar(int clave) throws ClaveInvalidaException {
        validarRangoClave(clave);

        List<PasoBloqueIndice> pasos = new ArrayList<>();
        if (bloques.isEmpty()) {
            agregarPaso(pasos, ZONA_INDICE, -1, -1, -1, -1, -1,
                    "El archivo por bloques está VACÍO: no hay índice ni "
                            + "registros que revisar.");
            return ResultadoIndicePrimario.fallida(clave, -1,
                    "No se puede buscar: el archivo por bloques está vacío.",
                    pasos);
        }

        // --- FASE 1: búsqueda binaria sobre el índice primario. -----------
        List<Integer> indice = primerasClaves();
        int inferior = 0;
        int superior = indice.size() - 1;
        int candidato = -1;
        int numero = 0;

        while (inferior <= superior) {
            int medio = (inferior + superior) >>> 1;
            int claveInicio = indice.get(medio);
            numero++;
            agregarPaso(pasos, ZONA_INDICE, -1, medio, claveInicio,
                    inferior, superior,
                    "ÍNDICE primario (línea " + medio + "): se compara la "
                            + "clave " + clave + " contra " + claveInicio
                            + ", primera clave del bloque " + medio + ".");
            if (claveInicio <= clave) {
                candidato = medio;
                inferior = medio + 1;
            } else {
                superior = medio - 1;
            }
        }

        if (candidato < 0) {
            numero++;
            agregarPaso(pasos, ZONA_ACCESO, 0, -1, -1, -1, -1,
                    "La clave " + clave + " es MENOR que la primera clave del "
                            + "archivo (" + indice.get(0)
                            + "): se leería el bloque 0 y no puede estar en "
                            + "el archivo.");
            return ResultadoIndicePrimario.fallida(clave, 0,
                    "No se encontró la clave " + clave + ": es menor que la "
                            + "primera clave del archivo (" + indice.get(0)
                            + ").",
                    pasos);
        }

        // --- FASE 2: acceso al bloque candidato. ---------------------------
        numero++;
        agregarPaso(pasos, ZONA_ACCESO, candidato, -1, -1, -1, -1,
                "El índice apunta al BLOQUE " + candidato + " (inicio "
                        + indice.get(candidato)
                        + "). Se lee SOLO ese bloque desde la memoria externa; "
                        + "el resto del archivo no se carga.");

        // --- FASE 3: búsqueda lineal dentro del bloque leído. ---------------
        List<Integer> bloque = bloques.get(candidato);
        for (int i = 0; i < bloque.size(); i++) {
            int actual = bloque.get(i);
            numero++;
            agregarPaso(pasos, ZONA_PRINCIPAL, candidato, i, actual, -1, -1,
                    "BLOQUE " + candidato + " (registro " + i
                            + "): se compara la clave " + clave + " contra "
                            + actual + ".");
            if (actual == clave) {
                return ResultadoIndicePrimario.exitosa(clave, candidato, i,
                        pasos);
            }
        }

        return ResultadoIndicePrimario.fallida(clave, candidato,
                "No se encontró la clave " + clave + " en el bloque "
                        + candidato + ": se recorrió todo el bloque sin éxito.",
                pasos);
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    /**
     * @param pasos       lista de pasos en construcción.
     * @param zona        zona del paso (INDICE / ACCESO / PRINCIPAL).
     * @param bloque      bloque implicado (-1 si no aplica).
     * @param posicion    posición comparada (-1 si no aplica).
     * @param clComparada clave comparada (-1 si no aplica).
     * @param limInf      límite inferior de la binaria (-1 si no aplica).
     * @param limSup      límite superior de la binaria (-1 si no aplica).
     * @param descripcion mensaje pedagógico.
     */
    private static void agregarPaso(List<PasoBloqueIndice> pasos, String zona,
            int bloque, int posicion, int clComparada, int limInf, int limSup,
            String descripcion) {
        pasos.add(new PasoBloqueIndice(pasos.size() + 1, zona, bloque, posicion,
                clComparada, limInf, limSup, descripcion));
    }

    /**
     * @return lista de bloques de la estructura principal (para lectura e
     *         inspección; no modificar).
     */
    public List<List<Integer>> getBloques() {
        return bloques;
    }

    /**
     * @return las PRIMERAS claves de cada bloque: las entradas del índice
     *         primario (la línea {@code i} apunta al bloque {@code i}).
     */
    public List<Integer> primerasClaves() {
        List<Integer> indice = new ArrayList<>();
        for (List<Integer> bloque : bloques) {
            indice.add(bloque.get(0));
        }
        return indice;
    }

    /** @return cantidad total de claves almacenadas. */
    public int getCantidad() {
        return cantidad;
    }

    /** @return cantidad de bloques del archivo. */
    public int getNumeroBloques() {
        return bloques.size();
    }

    /** @return true si el archivo no contiene ninguna clave. */
    public boolean estaVacia() {
        return cantidad == 0;
    }

    /** @return cifras exigidas a las claves. */
    public int getDigitosClave() {
        return digitosClave;
    }

    /** @return registros máximos por bloque. */
    public int getCapacidadBloque() {
        return capacidadBloque;
    }

    /** @return la menor clave aceptable según las cifras configuradas. */
    public long obtenerValorMinimoValido() {
        return (digitosClave == 1) ? 0 : (long) Math.pow(10, digitosClave - 1);
    }

    /** @return la mayor clave aceptable según las cifras configuradas. */
    public long obtenerValorMaximoValido() {
        return (long) Math.pow(10, digitosClave) - 1;
    }
}