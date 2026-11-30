/* ============================================================
   APP DE LA INTERFAZ WEB - Navegación en árbol + API /api/*
   ============================================================ */

'use strict';

/** Último estado recibido del servidor. */
let estado = { seleccionHecha: false, arr: {} };

/** Método de búsqueda de la hoja actualmente abierta ("LINEAL", "HASH MOD"...). */
let metodoActual = null;

/**
 * true cuando la hoja abierta es la "Búsqueda por transformación de
 * claves": ahí el método real lo decide la función hash elegida por el
 * usuario (HASH MOD, HASH CUADRADO, HASH TRUNCAMIENTO o HASH PLEGAMIENTO).
 */
let esTransformacion = false;

/**
 * Devuelve el método que se envía al servidor en la hoja abierta.
 * En transformación el método ES la función hash marcada; en las otras dos
 * búsquedas es el método fijo (LINEAL / BINARIA), que SIEMPRE inserta con
 * la función hash que elija el usuario.
 */
function metodoReal() {
    if (esTransformacion) {
        const marcada = document.querySelector('input[name="funcionHash"]:checked');
        return marcada ? marcada.value : null;
    }
    return metodoActual;
}

/** @return tipo técnico de la estructura que usa el método indicado. */
function estructuraDeMetodo(nombre) {
    return (estado.busquedas || [])
        .find((b) => b.nombre === nombre)?.estructura || '';
}

/** true si el método indicado es un árbol de residuos (ARBOL DIGITAL / POR RESIDUOS). */
function esVersionArbol(nombre) {
    return estructuraDeMetodo(nombre) === 'RESIDUOS DIGITAL';
}

/** Habilita el selector de función hash (al abrir una hoja se vuelve a preguntar). */
function habilitarSelectorFuncion() {
    document.querySelectorAll('input[name="funcionHash"]').forEach((radio) => {
        radio.disabled = false;
    });
}

/** Bloquea el selector de función hash (regla: inmodificable una vez aplicada). */
function deshabilitarSelectorFuncion() {
    document.querySelectorAll('input[name="funcionHash"]').forEach((radio) => {
        radio.disabled = true;
    });
}

/**
 * Presenta la función hash con la que el método activo ya inserta: al
 * reabrir la hoja del método vigente, el selector queda en esa función.
 */
function preseleccionarFuncionActiva() {
    if (!estado.seleccionHecha || !estado.funcion) {
        return;
    }
    const esperada = esTransformacion ? estado.metodo : metodoActual;
    if (estado.metodo !== esperada) {
        return;
    }
    const coincidente = document.querySelector(
        'input[name="funcionHash"][value="' + estado.funcion + '"]');
    if (coincidente) {
        coincidente.checked = true;
    }
}

/** Pila de navegación: {id, migas} para el botón Volver. */
const historial = [{ id: 'vista-inicio', migas: [] }];

/**
 * Etiquetas visibles de las soluciones de colisión: el backend conserva sus
 * identificadores (necesarios para la lógica), la interfaz los muestra con
 * nombres más claros para el usuario.
 */
const ETIQUETAS_SOLUCION = {
    'DOBLE DISPERSION': 'DOBLE FUNCION HASH',
    'ENCADENAMIENTO': 'LISTAS ENLAZADAS'
};

/** Devuelve la etiqueta visible de una solución de colisión. */
function etiquetaSolucion(nombre) {
    return ETIQUETAS_SOLUCION[nombre] || nombre;
}

/** Reemplaza en cualquier texto los identificadores por sus etiquetas. */
function traducirMensaje(texto) {
    if (!texto) {
        return texto;
    }
    let resultado = String(texto);
    Object.keys(ETIQUETAS_SOLUCION).forEach((id) => {
        resultado = resultado.split(id).join(ETIQUETAS_SOLUCION[id]);
    });
    return resultado;
}

/** Función genérica para llamar a la API y leer su JSON. */
async function llamarApi(ruta) {
    const respuesta = await fetch(ruta, { method: 'POST' });
    if (!respuesta.ok) {
        throw new Error('El servidor respondió ' + respuesta.status);
    }
    return respuesta.json();
}

/** Recarga el estado completo del servidor. */
async function recargarEstado() {
    estado = await llamarApi('/api/estado');
    pintarSoluciones();
    pintarAvisoRango();
    pintarOperaciones();
    pintarEstructura();
    return estado;
}

// ====================================================================
// NAVEGACIÓN EN ÁRBOL
// ====================================================================

/** Oculta todas las vistas y muestra solo la indicada. */
function mostrarVista(id) {
    document.querySelectorAll('.vista').forEach((v) => { v.hidden = true; });
    document.getElementById(id).hidden = false;
}

/** Muestra solo el botón Inicio en la barra superior tras la primera acción. */
function activarNavInicio() {
    const barra = document.getElementById('navSuperior');
    barra.hidden = false;
    barra.querySelectorAll('.nav-desplegable').forEach((grupo) => {
        grupo.hidden = true;
    });
}

/** Navega a una vista nueva guardando la anterior en el historial. */
function navegarA(id, migas) {
    activarNavInicio();
    historial.push({ id, migas });
    mostrarVista(id, migas);
}

/** Regresa a la vista anterior del historial. */
function volver() {
    if (historial.length > 1) {
        historial.pop();
    }
    const destino = historial[historial.length - 1];
    mostrarVista(destino.id, destino.migas);
}

/** Vuelve siempre a la pantalla de inicio dejando el historial limpio. */
function volverInicio() {
    historial.length = 0;
    historial.push({ id: 'vista-inicio', migas: [] });
    mostrarVista('vista-inicio');
}

// ====================================================================
// MENÚ DE NAVEGACIÓN SUPERIOR
// ====================================================================

/** Cierra todos los desplegables del menú superior. */
function cerrarDesplegablesNav() {
    document.querySelectorAll('.nav-desplegable.abierto')
        .forEach((d) => {
            d.classList.remove('abierto');
            d.querySelector('.nav-disparador')
                .setAttribute('aria-expanded', 'false');
        });
}

/** Abre o cierra el desplegable indicado por su botón disparador. */
function alternarDesplegableNav(disparador) {
    const desplegable = disparador.closest('.nav-desplegable');
    const estabaAbierto = desplegable.classList.contains('abierto');
    cerrarDesplegablesNav();
    if (!estabaAbierto) {
        desplegable.classList.add('abierto');
        disparador.setAttribute('aria-expanded', 'true');
    }
}

/** Navega a una búsqueda desde el menú superior y cierra el menú. */
function navegarDesdeNav(accion) {
    cerrarDesplegablesNav();
    accion();
}

// ====================================================================
// APERTURA DE HOJAS (MÉTODOS DE BÚSQUEDA) Y PLACEHOLDERS
// ====================================================================

/**
 * Abre la vista de configuración de un método hoja.
 *
 * @param nombre nombre del método registrado ("LINEAL", "BINARIA",
 *               "HASH MOD", "HASH CUADRADO", "HASH PLEGAMIENTO",
 *               "HASH TRUNCAMIENTO").
 */
function abrirMetodo(nombre) {
    metodoActual = nombre;
    esTransformacion = false;
    habilitarSelectorFuncion();

    const esArbol = esVersionArbol(nombre);

    let migas;
    if (nombre === 'LINEAL' || nombre === 'BINARIA') {
        migas = ['Algoritmos de búsqueda', 'Búsquedas internas', nombre];
    } else if (esArbol) {
        migas = ['Algoritmos de búsqueda', 'Búsquedas internas',
            'Búsquedas por residuos', nombre];
    } else {
        migas = ['Algoritmos de búsqueda', 'Búsquedas internas',
            'Transformación de claves', nombre];
    }

    document.getElementById('tituloMetodo').textContent = nombre;
    document.getElementById('ayudaMetodo').textContent = '';
    document.getElementById('filaFuncion').hidden = esArbol;
    document.getElementById('soluciones').closest('.colision')
        .style.opacity = '1';
    document.getElementById('soluciones').disabled = esArbol;

    // Reinicia el área de operaciones hasta aplicar la configuración.
    document.getElementById('zonaOperaciones').hidden = true;
    document.getElementById('listaPasos').innerHTML = '';
    document.getElementById('mensaje').textContent =
        'Aplique la configuración para comenzar a operar.';
    document.getElementById('mensaje').classList.remove('error', 'exito');
    document.getElementById('estadoEstructura').textContent = '';
    document.getElementById('visualEstructura').innerHTML = '';

    preseleccionarFuncionActiva();
    navegarA('vista-metodo', migas);
    pintarSoluciones();
    pintarAvisoRango();
}

/**
 * Abre la hoja de "Búsqueda por transformación de claves": el método real
 * lo fija la función hash marcada (HASH MOD, HASH CUADRADO, HASH
 * TRUNCAMIENTO o HASH PLEGAMIENTO), así que aquí NO hay botones intermedios.
 */
function abrirTransformacion() {
    metodoActual = 'TRANSFORMACION';
    esTransformacion = true;
    habilitarSelectorFuncion();

    const migas = ['Algoritmos de búsqueda', 'Búsquedas internas',
        'Búsqueda por transformación de claves'];

    document.getElementById('tituloMetodo').textContent =
        'Búsqueda por transformación de claves';
    document.getElementById('ayudaMetodo').textContent =
        'La función hash elegida abajo define el método de búsqueda y decide '
        + 'DÓNDE se inserta cada clave. No puede cambiarse una vez aplicada '
        + 'la configuración.';
    document.getElementById('filaFuncion').hidden = false;

    document.getElementById('soluciones').closest('.colision')
        .style.opacity = '1';
    document.getElementById('soluciones').disabled = false;

    document.getElementById('zonaOperaciones').hidden = true;
    document.getElementById('listaPasos').innerHTML = '';
    document.getElementById('mensaje').textContent =
        'Aplique la configuración para comenzar a operar.';
    document.getElementById('mensaje').classList.remove('error', 'exito');
    document.getElementById('estadoEstructura').textContent = '';
    document.getElementById('visualEstructura').innerHTML = '';

    preseleccionarFuncionActiva();
    navegarA('vista-metodo', migas);
    pintarSoluciones();
    pintarAvisoRango();
}

/** Abre una vista placeholder: solo informa que no hay funcionalidad aún. */
function abrirPlaceholder(titulo, texto) {
    document.getElementById('tituloPlaceholder').textContent = titulo;
    document.getElementById('mensajePlaceholder').textContent = texto;
    navegarA('vista-placeholder', ['…']);
}

// ====================================================================
// APLICACIÓN DE LA CONFIGURACIÓN DEL MÉTODO HOJA
// ====================================================================

/**
 * Configura (dígitos + tamaño), elige la función hash para insertar y
 * selecciona el método activo con la solución de colisiones indicada;
 * luego revela el área de operaciones. La función hash queda FIJADA en
 * este momento (no puede cambiarse después).
 */
async function aplicarMetodo() {
    const digitos = document.getElementById('digitos').value.trim();
    const tamano = document.getElementById('tamano').value.trim();
    const solucion = document.getElementById('soluciones').value;
    const mantener = document.getElementById('mantener').checked ? '1' : '0';

    if (digitos === '' || tamano === '') {
        mostrarMensaje('Indique los dígitos y el tamaño de la estructura.', true);
        return;
    }
    // Los árboles de residuos NO piden función hash (sus claves se ubican
    // por bits, no por dirección calculada); el resto sí la exige.
    const esArbol = esVersionArbol(metodoActual);
    let funcion = null;
    if (!esArbol) {
        const marcada = document.querySelector('input[name="funcionHash"]:checked');
        funcion = marcada ? marcada.value : null;
    }

    // En transformación el método ES la función hash elegida; en LINEAL y
    // BINARIA la función decide cómo se insertan las claves.
    const metodoEnviar = esTransformacion ? funcion : metodoActual;
    if (metodoEnviar === null || (!esArbol && funcion === null)) {
        mostrarMensaje('Seleccione primero el método y la función hash.', true);
        return;
    }
    try {
        const ruta = '/api/configurar?digitos=' + digitos + '&tamano=' + tamano;
        const configurado = await llamarApi(ruta);
        if (!configurado.ok) {
            mostrarMensaje(configurado.mensaje, true);
            return;
        }
        let rutaSeleccionar = '/api/seleccionar?metodo='
            + encodeURIComponent(metodoEnviar)
            + '&solucion=' + encodeURIComponent(solucion)
            + '&mantener=' + mantener;
        if (funcion) {
            rutaSeleccionar += '&funcion=' + encodeURIComponent(funcion);
        }
        const seleccionado = await llamarApi(rutaSeleccionar);
        if (!seleccionado.ok) {
            mostrarMensaje(seleccionado.mensaje, true);
            return;
        }
        deshabilitarSelectorFuncion();
        document.getElementById('zonaOperaciones').hidden = false;
        document.getElementById('listaPasos').innerHTML = '';
        await recargarEstado();
        mostrarMensaje(traducirMensaje(seleccionado.mensaje), false);
    } catch (error) {
        mostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    }
}

// ====================================================================
// OPERACIONES SOBRE CLAVES (CON ANIMACIÓN VISUAL)
// ====================================================================

/** true mientras una animación está en curso (bloquea botones). */
let animando = false;

/** Temporizador que retira la marca de "hallado" tras ~2 segundos. */
let temporizadorHallado = null;

/** Habilita o bloquea los botones de operación durante la animación. */
function bloquearBotones(bloquear) {
    ['btnInsertar', 'btnBuscar', 'btnEliminar', 'btnReiniciar',
        'btnCargarEstructura', 'btnExportarEstructura'
    ].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Muestra el texto del paso actual (o limpia la barra con limpiar=true). */
function animarEstado(texto, limpiar) {
    const barra = document.getElementById('estadoAnimacion');
    barra.textContent = texto || '';
    barra.className = 'estado-animacion' + (limpiar ? '' : ' activo');
}

/**
 * Localiza la celda que contiene una clave dada (por valor o dentro de una
 * cubeta de desbordes), para poder animarla.
 *
 * @param clave valor numérico buscado.
 * @return elemento .celda o null si no está renderizado.
 */
function ubicarCelda(clave) {
    const objetivo = String(clave);
    const celdas = document.querySelectorAll('#visualEstructura .celda');
    for (const celda of celdas) {
        const valor = celda.querySelector('.valor');
        if (valor && valor.textContent.trim() === objetivo) {
            return celda;
        }
        const chips = celda.querySelectorAll('.chip');
        for (const chip of chips) {
            if (chip.textContent.trim() === objetivo) {
                return celda;
            }
        }
    }
    return null;
}

/**
 * Localiza la celda (y chip de desborde) de un paso de búsqueda según el
 * índice interno que registró la estrategia.
 *
 * @param paso paso de la búsqueda (con .indice y .claveComparada).
 * @return {celda, chip} o null si no hay celda renderizada para ese índice.
 */
function celdaDePaso(paso) {
    const celda = document.querySelector(
        '#visualEstructura .celda[data-indice="' + paso.indice + '"]');
    if (!celda) {
        return null;
    }
    let chip = null;
    if (paso.claveComparada !== -1) {
        Array.from(celda.querySelectorAll('.chip')).forEach((c) => {
            if (c.textContent.trim() === String(paso.claveComparada)) {
                chip = c;
            }
        });
    }
    return { celda, chip };
}

/** Agrega un paso al registro del proceso de búsqueda (log). */
function anadirPasoLog(paso) {
    const contenedor = document.getElementById('listaPasos');
    const div = document.createElement('div');
    div.className = 'paso';
    div.innerHTML = '<span class="numero">Paso ' + paso.numero
        + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
        + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Agrega la línea final de resultado al log. */
function pintarResumenBusqueda(resultado) {
    const contenedor = document.getElementById('listaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (resultado.encontrada ? 'encontrado' : 'error');
    div.innerHTML = '<span class="numero">Resultado</span><span class="detalle">'
        + escapeHtml(resultado.mensaje) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Agrega una línea de texto al log (usada para insertar/eliminar). */
function anadirLogTexto(texto, esError) {
    const contenedor = document.getElementById('listaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/**
 * Reproduce la búsqueda animada paso a paso: una luz recorre la celda
 * comparada (barrido), las ya descartadas quedan tenues y cada paso se
 * registra en el log del panel derecho.
 *
 * @param pasos     pasos devueltos por /api/buscar.
 * @param encontrada true si la búsqueda tuvo éxito (para el remate verde).
 */
async function animarBusqueda(pasos, encontrada) {
    const pasosLog = document.getElementById('listaPasos');
    pasosLog.innerHTML = '';

    let previo = null;
    for (const paso of pasos) {
        if (previo) {
            previo.celda.classList.add('barrido');
            previo.celda.classList.remove('comparando');
            if (previo.chip) {
                previo.chip.classList.remove('comparando');
            }
        }
        animarEstado('Paso ' + paso.numero + ': ' + paso.descripcion);
        const objetivo = celdaDePaso(paso);
        if (objetivo) {
            objetivo.celda.classList.add('comparando');
            if (objetivo.chip) {
                objetivo.chip.classList.add('comparando');
            }
            objetivo.celda.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previo = objetivo;
        } else {
            previo = null;
        }
        anadirPasoLog(paso);
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    if (previo) {
        previo.celda.classList.remove('comparando');
        if (previo.chip) {
            previo.chip.classList.remove('comparando');
        }
    }
}

/** Animación de inserción: estampa simple de la clave (sin pasos). */
function animarInsercion(clave) {
    const celda = ubicarCelda(clave);
    if (!celda) {
        return;
    }
    celda.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    celda.classList.add('insertando');
    setTimeout(() => {
        celda.classList.remove('insertando');
    }, 850);
}

/**
 * Reproduce la inserción animada PASO A PASO cuando el backend la registró
 * (familias HASH): primero muestra DÓNDE se presentó la colisión (celda en
 * rojo pulsante, con la insignia "¡Colisión!"), luego cómo la resuelve la
 * solución elegida —sondeando posición tras posición (se marcan en ámbar y
 * el camino queda tenue) o encadenando en la cubeta (el chip se "enciende"
 * en verde)— y por último estampa la clave en su destino.
 *
 * @param pasos pasos devueltos por /api/insertar (.tipo/.indice/.clave).
 * @param clave valor numérico insertado (respaldo para celdas sin pasos).
 */
async function animarInsercionConPasos(pasos, clave) {
    if (!pasos || pasos.length === 0) {
        animarInsercion(clave);
        return;
    }
    const contenedor = document.getElementById('listaPasos');
    contenedor.innerHTML = '';

    const limpiar = [];
    for (const paso of pasos) {
        animarEstado('Paso ' + paso.numero + ': ' + paso.descripcion);
        const celda = document.querySelector(
            '#visualEstructura .celda[data-indice="' + paso.indice + '"]');
        if (celda) {
            celda.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            const destino = claseDePasoInsercion(celda, paso);
            if (destino) {
                destino.elem.classList.add(destino.clase);
                limpiar.push(() => destino.elem.classList.remove(destino.clase));
            }
        }
        anadirPasoLog(paso);
        await new Promise((resolver) => setTimeout(resolver, 700));
        // El sondeo termina su pulso: la celda queda tenue (camino recorrido).
        if (celda && paso.tipo === 'sondeo') {
            celda.classList.remove('sondeo');
            celda.classList.add('barrido');
            limpiar.push(() => celda.classList.remove('barrido'));
        }
    }
    // La celda donde se presentó la colisión deja de pulsar (el estado final
    // de la estructura ya muestra el resultado real de la inserción).
    limpiar.forEach((limpiarClase) => limpiarClase());
    animarEstado('', true);
}

/** @return {elem, clase} que pide el paso, o null si no aplica marca. */
function claseDePasoInsercion(celda, paso) {
    if (paso.tipo === 'directa' || paso.tipo === 'exito') {
        return { elem: celda, clase: 'insertando' };
    }
    if (paso.tipo === 'colision') {
        return { elem: celda, clase: 'colision' };
    }
    if (paso.tipo === 'sondeo') {
        return { elem: celda, clase: 'sondeo' };
    }
    if (paso.tipo === 'desborde') {
        // Resalta el chip recién encadenado; si no está visible, marca la celda.
        let chip = null;
        Array.from(celda.querySelectorAll('.chip')).forEach((c) => {
            if (c.textContent.trim() === String(paso.clave)) {
                chip = c;
            }
        });
        return chip ? { elem: chip, clase: 'nuevo' } : { elem: celda, clase: 'insertando' };
    }
    return null;
}

/** Animación de eliminación: la celda se "disuelve" antes de re-dibujar. */
async function animarEliminacion(clave) {
    const celda = ubicarCelda(clave);
    if (!celda) {
        return;
    }
    celda.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    celda.classList.add('eliminando');
    await new Promise((resolver) => setTimeout(resolver, 620));
}

async function operarClave(operacion) {
    if (animando) {
        return;
    }
    const valor = document.getElementById('clave').value.trim();
    if (valor === '') {
        mostrarMensaje('Escriba una clave.', true);
        return;
    }
    if (parseInt(valor, 10) < parseInt(estado.rangoMinimo, 10)
            || parseInt(valor, 10) > parseInt(estado.rangoMaximo, 10)) {
        mostrarMensaje('La clave ' + valor + ' está fuera del rango válido '
            + estado.rangoMinimo + '..' + estado.rangoMaximo + '.', true);
        return;
    }

    animando = true;
    bloquearBotones(true);
    animarEstado('');
    try {
        const ruta = '/api/' + operacion + '?clave=' + encodeURIComponent(valor);
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            await recargarEstado();
            await animarBusqueda(resultado.pasos || [], resultado.encontrada);
            if (resultado.encontrada) {
                const celda = document.querySelector(
                    '#visualEstructura .celda[data-indice="' + resultado.indice + '"]');
                if (celda) {
                    celda.classList.remove('comparando', 'barrido');
                    celda.classList.add('hallado');
                    celda.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
                    // El hallado dura ~2 segundos y NO queda en loop: la clase
                    // se retira al terminar la animación (onda x2).
                    clearTimeout(temporizadorHallado);
                    temporizadorHallado = setTimeout(() => {
                        celda.classList.remove('hallado');
                    }, 2200);
                }
            }
            pintarResumenBusqueda(resultado);
            mostrarMensaje(traducirMensaje(resultado.mensaje), !resultado.encontrada);
        } else {
            document.getElementById('listaPasos').innerHTML = '';
            if (!resultado.ok) {
                const texto = traducirMensaje(resultado.mensaje);
                anadirLogTexto(texto, true);
                mostrarMensaje(texto, true);
                return;
            }
            if (operacion === 'eliminar') {
                await animarEliminacion(parseInt(valor, 10));
            }
            await recargarEstado();
            if (operacion === 'insertar') {
                await animarInsercionConPasos(resultado.pasos || [],
                    parseInt(valor, 10));
            }
            anadirLogTexto(traducirMensaje(resultado.mensaje), false);
            mostrarMensaje(traducirMensaje(resultado.mensaje), false);
        }
    } catch (error) {
        mostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    } finally {
        animarEstado('', true);
        animando = false;
        bloquearBotones(false);
    }
}

// ====================================================================
// CARGA / EXPORTACIÓN DE ESTRUCTURAS
// ====================================================================

/**
 * Limpia TODO y empieza desde cero en cualquier búsqueda: vacía la
 * estructura, cancela el método activo y regresa a la pantalla de inicio
 * para reconfigurar dígitos, tamaño, función y solución sin restricciones.
 */
async function limpiarTodo() {
    if (animando) {
        return;
    }
    animando = true;
    bloquearBotones(true);
    clearTimeout(temporizadorHallado);
    try {
        await llamarApi('/api/reiniciar');
        metodoActual = null;
        esTransformacion = false;
        await recargarEstado();

        document.getElementById('zonaOperaciones').hidden = true;
        document.getElementById('listaPasos').innerHTML = '';
        document.getElementById('visualEstructura').innerHTML = '';
        document.getElementById('estadoEstructura').textContent = '';
        document.getElementById('estadoAnimacion').textContent = '';
        document.getElementById('mensaje').textContent = '';
        document.getElementById('mensaje').classList.remove('error', 'exito');
        habilitarSelectorFuncion();
        volverInicio();
    } catch (error) {
        mostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        animando = false;
        bloquearBotones(false);
    }
}

async function exportarEstructura() {
    try {
        const resultado = await llamarApi('/api/exportar');
        if (!resultado.ok) {
            mostrarMensaje(traducirMensaje(resultado.mensaje), true);
            return;
        }
        const datos = {
            version: 1,
            digitos: resultado.digitos,
            tamano: resultado.tamano,
            metodo: resultado.metodo,
            solucion: resultado.solucion,
            claves: resultado.claves || []
        };
        const texto = JSON.stringify(datos, null, 2);
        descargarArchivo('estructura.json', texto);
        mostrarMensaje('Estructura exportada con ' + datos.claves.length
            + ' clave(s): archivo "estructura.json" descargado.', false);
    } catch (error) {
        mostrarMensaje('Error exportando: ' + error.message, true);
    }
}

/** Descarga un archivo de texto en el navegador sin librerías. */
function descargarArchivo(nombre, contenido) {
    const blob = new Blob([contenido], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = nombre;
    document.body.appendChild(enlace);
    enlace.click();
    document.body.removeChild(enlace);
    URL.revokeObjectURL(url);
}

/** Abre el selector de archivos para cargar la estructura exportada. */
function cargarEstructura() {
    document.getElementById('archivoInput').click();
}

/**
 * Lee el archivo JSON elegido, extrae sus claves y las carga en el método
 * activo reconstruyendo su estructura (permite usar la misma estructura en
 * diferentes tipos de búsqueda).
 */
async function cargarArchivo(evento) {
    const archivo = evento.target.files && evento.target.files[0];
    if (!archivo) {
        return;
    }
    try {
        const contenido = await archivo.text();
        const datos = JSON.parse(contenido);
        const claves = datos.claves;
        if (!Array.isArray(claves)) {
            throw new Error('El archivo no contiene la lista "claves".');
        }
        document.getElementById('archivoInput').value = '';
        const ruta = '/api/cargar?claves=' + encodeURIComponent(claves.join(','));
        const resultado = await llamarApi(ruta);
        if (resultado.ok) {
            await recargarEstado();
            mostrarMensaje(traducirMensaje(resultado.mensaje), false);
        } else {
            mostrarMensaje(traducirMensaje(resultado.mensaje), true);
        }
    } catch (error) {
        mostrarMensaje('Archivo inválido: ' + error.message, true);
        document.getElementById('archivoInput').value = '';
    }
}

// ====================================================================
// PINTADO DE AVISOS Y SOLUCIONES
// ====================================================================

function pintarSoluciones() {
    const select = document.getElementById('soluciones');
    const soluciones = estado.soluciones || [];
    select.innerHTML = '';
    soluciones.forEach((solucion) => {
        const opcion = document.createElement('option');
        opcion.value = solucion;
        opcion.textContent = etiquetaSolucion(solucion);
        if (estado.solucion === solucion) {
            opcion.selected = true;
        }
        select.appendChild(opcion);
    });
}

function pintarAvisoRango() {
    const aviso = document.getElementById('avisoRango');
    if (metodoActual === null) {
        aviso.textContent = '';
        return;
    }
    aviso.textContent = 'Claves de ' + estado.digitos + ' dígito(s): rango '
        + estado.rangoMinimo + '..' + estado.rangoMaximo
        + ' | Tamaño de la estructura: ' + estado.tamano + ' espacios.';
    aviso.classList.remove('error', 'exito');
}

function pintarOperaciones() {
    const aviso = document.getElementById('mensaje');
    if (estado.seleccionHecha) {
        aviso.textContent = 'Método activo: ' + estado.metodo
            + ' | Solución de colisión: ' + etiquetaSolucion(estado.solucion) + '.';
        aviso.classList.remove('error', 'exito');
    }
}

function mostrarMensaje(texto, esError) {
    const aviso = document.getElementById('mensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

// ====================================================================
// DIBUJO DE LA ESTRUCTURA ACTIVA
// ====================================================================

function pintarEstructura() {
    const estadoVisual = document.getElementById('estadoEstructura');
    const visual = document.getElementById('visualEstructura');

    if (!estado.seleccionHecha || !estado.arr || Object.keys(estado.arr).length === 0) {
        estadoVisual.textContent = 'Aún no hay estructura activa. Aplique la configuración.';
        estadoVisual.classList.remove('error', 'exito');
        visual.innerHTML = '';
        return;
    }
    estadoVisual.textContent = 'Tipo: ' + estado.arr.tipo
        + ' | Ocupados: ' + estado.arr.cantidad
        + ' | Tamaño: ' + estado.arr.tamano + '.';
    estadoVisual.classList.remove('error', 'exito');

    if (estado.arr.tipo === 'RESIDUOS DIGITAL') {
        visual.innerHTML = '';
        if (estado.arr.raiz) {
            visual.appendChild(dibujarArbol(estado.arr.raiz));
        } else {
            visual.textContent = '(árbol sin nodos)';
        }
        return;
    }
    visual.innerHTML = '';
    visual.appendChild(dibujarArreglo(estado.arr));
}

function dibujarArreglo(arr) {
    const fila = document.createElement('div');
    fila.className = 'fila-celdas';

    if (arr.esHash) {
        // En tablas pequeñas se muestra la grilla COMPLETA de direcciones
        // (para poder animar colisiones y sondeos en cualquier posición).
        const completa = (arr.tamano || 0) <= 200;
        if (completa) {
            fila.classList.add('completa');
        }
        arr.posiciones.forEach((valor, indice) => {
            const direccion = indice + 1;
            const tieneClave = valor !== -1;
            const tieneDesbordes = arr.desbordes && arr.desbordes[direccion];
            if (!completa && !tieneClave && !tieneDesbordes) {
                return;
            }
            const celda = crearCelda(indice, valor, 'Dir ' + direccion);
            if (tieneDesbordes) {
                const lista = document.createElement('div');
                lista.className = 'desbordes';
                (arr.desbordes[direccion] || []).forEach((clave) => {
                    const chip = document.createElement('span');
                    chip.className = 'chip';
                    chip.textContent = clave;
                    lista.appendChild(chip);
                });
                celda.appendChild(lista);
            }
            fila.appendChild(celda);
        });
        if (fila.children.length === 0) {
            const vacia = document.createElement('div');
            vacia.textContent = '(estructura vacía)';
            fila.appendChild(vacia);
        }
        return fila;
    }

    // Secuencial / Ordenada: una celda por espacio ocupado (compactas).
    const ocupados = arr.posiciones.map((valor, indice) => ({ indice, valor }))
        .filter((celda) => celda.valor !== -1);
    ocupados.forEach((celda) => {
        fila.appendChild(crearCelda(celda.indice, celda.valor,
            'Pos ' + celda.indice));
    });
    if (ocupados.length === 0) {
        const vacia = document.createElement('div');
        vacia.textContent = '(estructura vacía)';
        fila.appendChild(vacia);
    }
    return fila;
}

function crearCelda(indice, valor, etiqueta) {
    const celda = document.createElement('div');
    celda.className = 'celda ' + (valor !== -1 ? 'ocupada' : 'vacia');
    celda.dataset.indice = indice;
    celda.innerHTML = '<span class="indice">' + etiqueta + '</span>'
        + '<span class="valor">' + (valor === -1 ? '—' : valor) + '</span>';
    return celda;
}

function dibujarArbol(nodo) {
    const caja = document.createElement('div');
    caja.className = 'arbol';

    const cajaNodo = document.createElement('div');
    cajaNodo.className = 'nodo ' + (nodo.vacio ? 'vacio' : '');
    cajaNodo.innerHTML = '<span class="clave">'
        + (nodo.vacio ? '(vacío)' : nodo.clave) + '</span>'
        + (nodo.binario ? '<br><span class="bin">' + escapeHtml(nodo.binario) + '</span>' : '');
    caja.appendChild(cajaNodo);

    const ramas = document.createElement('div');
    ramas.className = 'ramas';
    if (nodo.izq) {
        const ramaIzq = document.createElement('div');
        ramaIzq.className = 'rama';
        ramaIzq.innerHTML = '<span class="etiqueta">bit 0</span>';
        ramaIzq.appendChild(dibujarArbol(nodo.izq));
        ramas.appendChild(ramaIzq);
    }
    if (nodo.der) {
        const ramaDer = document.createElement('div');
        ramaDer.className = 'rama';
        ramaDer.innerHTML = '<span class="etiqueta">bit 1</span>';
        ramaDer.appendChild(dibujarArbol(nodo.der));
        ramas.appendChild(ramaDer);
    }
    if (nodo.izq || nodo.der) {
        caja.appendChild(ramas);
    }
    return caja;
}

// ====================================================================
// UTILIDADES
// ====================================================================

function escapeHtml(texto) {
    return String(texto).replace(/[&<>"']/g, (c) => {
        const mapa = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
        return mapa[c];
    });
}

// ====================================================================
// ARRANQUE Y EVENTOS
// ====================================================================

// --- Navegación principal ---

// --- Menú de navegación superior ---
document.getElementById('navBtnInicio').addEventListener('click', () => {
    cerrarDesplegablesNav();
    volverInicio();
});
document.getElementById('navBtnInternas').addEventListener('click', (evento) => {
    evento.stopPropagation();
    alternarDesplegableNav(evento.currentTarget);
});
document.getElementById('navBtnExternas').addEventListener('click', (evento) => {
    evento.stopPropagation();
    alternarDesplegableNav(evento.currentTarget);
});

// Opciones internas del menú superior.
document.getElementById('navOpLineal').addEventListener('click', () =>
    navegarDesdeNav(() => abrirMetodo('LINEAL')));
document.getElementById('navOpBinaria').addEventListener('click', () =>
    navegarDesdeNav(() => abrirMetodo('BINARIA')));
document.getElementById('navOpTransformacion').addEventListener('click', () =>
    navegarDesdeNav(abrirTransformacion));
document.getElementById('navOpHuffman').addEventListener('click', () =>
    navegarDesdeNav(abrirHuffman));
document.getElementById('navOpArbolDigital').addEventListener('click', () =>
    navegarDesdeNav(abrirArbolDigital));
document.getElementById('navOpResiduosLetras').addEventListener('click', () =>
    navegarDesdeNav(abrirResiduosLetras));
document.getElementById('navOpResiduosMultiples').addEventListener('click', () =>
    navegarDesdeNav(abrirResiduosMultiples));

// Opción externa del menú superior.
document.getElementById('navOpExternasDinamicas').addEventListener('click', () =>
    navegarDesdeNav(() => navegarA('vista-externas',
        ['Algoritmos de búsqueda', 'Búsquedas externas'])));

// Cierra los desplegables al hacer clic en cualquier otra parte.
document.addEventListener('click', (evento) => {
    if (!evento.target.closest('.nav-desplegable')) {
        cerrarDesplegablesNav();
    }
});

document.getElementById('btnVerAlgoritmos').addEventListener('click', () => {
    navegarA('vista-algoritmos', ['Algoritmos de búsqueda']);
});
document.getElementById('btnVerGrafos').addEventListener('click', () => {
    navegarA('vista-grafos-menu', ['Grafos']);
});
document.getElementById('btnVerInternas').addEventListener('click', () => {
    navegarA('vista-internas', ['Algoritmos de búsqueda', 'Búsquedas internas']);
});
document.getElementById('btnVerExternas').addEventListener('click', () => {
    navegarA('vista-externas',
        ['Algoritmos de búsqueda', 'Búsquedas externas']);
});
/**
 * Configuración de escuchas de eventos para la navegación de índices.
 * Reemplaza los mensajes de "no implementado" por llamadas directas a las vistas correspondientes.
 */

// Índices entra directamente a la hoja de parámetros, sin submenú de tipos.
document.getElementById('btnVerIndices').addEventListener('click', () => {
    indAbrirTipo('PRIMARIO');
});
document.getElementById('btnVerTransformacion').addEventListener('click', () => {
    abrirTransformacion();
});
document.getElementById('btnVerResiduos').addEventListener('click', () => {
    navegarA('vista-residuos',
        ['Algoritmos de búsqueda', 'Búsquedas internas', 'Búsquedas por residuos']);
});

// --- Botones de navegación superior ---
document.getElementById('navBtnVolver').addEventListener('click', volver);

// --- Hojas: métodos de búsqueda ---
document.querySelectorAll('[data-metodo]').forEach((boton) => {
    boton.addEventListener('click', () => abrirMetodo(boton.dataset.metodo));
});

// --- Configuración de la hoja ---
document.getElementById('btnIniciarMetodo').addEventListener('click', aplicarMetodo);

// --- Operaciones ---
document.getElementById('btnInsertar').addEventListener('click', () => operarClave('insertar'));
document.getElementById('btnBuscar').addEventListener('click', () => operarClave('buscar'));
document.getElementById('btnEliminar').addEventListener('click', () => operarClave('eliminar'));

// --- Cargar / exportar estructura ---
document.getElementById('btnCargarEstructura').addEventListener('click', cargarEstructura);
document.getElementById('btnExportarEstructura').addEventListener('click', exportarEstructura);
document.getElementById('btnReiniciar').addEventListener('click', limpiarTodo);
document.getElementById('archivoInput').addEventListener('change', cargarArchivo);

recargarEstado().catch((error) => {
    const aviso = document.getElementById('mensaje');
    aviso.textContent = 'No se pudo contactar el servidor: ' + error.message;
    aviso.classList.add('error');
});

// ====================================================================
// ÍNDICES (PRIMARIOS, SECUNDARIOS, MULTINIVEL)
// ====================================================================

/** Estado de la última consulta /api/indices/estado. */
let indEstado = { configurado: false, digitos: 4, estructura: {} };

/** true mientras una animación o llamada de índices está en curso. */
let indAnimando = false;

/** Tipo activo de la hoja abierta ("PRIMARIO" | "SECUNDARIO" | "MULTINIVEL"). */
let indTipoActivo = 'PRIMARIO';

/** Recarga el estado de índices desde el servidor. */
async function indRecargarEstado() {
    indEstado = await llamarApi('/api/indices/estado');
    indPintarAviso();
    indDibujarCubetas();
    indDibujarTablas();
    indSimSincronizarEstado();
    return indEstado;
}

/**
 * Abre la hoja de índices mostrando la sección del tipo indicado y recarga
 * el estado vigente del archivo indexado.
 */
async function indAbrirTipo(tipo) {
    indTipoActivo = tipo;
    const migas = ['Algoritmos de búsqueda', 'Índices'];
    if (tipo === 'PRIMARIO') {
        migas.push('Primarios');
    } else if (tipo === 'SECUNDARIO') {
        migas.push('Secundarios');
    } else {
        migas.push('Multinivel');
    }

    indSimInicializar(tipo);

    document.getElementById('indListaPasos').innerHTML = '';
    document.getElementById('indEstadoAnimacion').textContent = '';

    try {
        await indRecargarEstado();
    } catch (error) {
        indMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    }

    if (indEstado.configurado) {
        indDigitos().value = indEstado.digitos;
        indCubetas().value = indEstado.estructura.numCubetas;
        indCapacidad().value = indEstado.estructura.capacidadCubeta;
        indRevelarOperaciones();
    }

    navegarA('vista-indicesmetodo', migas);

    if (indEstado.configurado) {
        setTimeout(indEnfocarTipo, 60);
    }
}

/** Hace scroll al esquema visual del tipo activo de índices. */
function indEnfocarTipo() {
    const panel = document.querySelector('#vista-indicesmetodo .ind-sim-panel');
    if (panel) {
        panel.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
}

/** Revela el área de operaciones (ya hay un archivo configurado). */
function indRevelarOperaciones() {
    document.getElementById('indZonaOperaciones').hidden = false;
}

/** Muestra un mensaje en el aviso del área de operaciones de índices. */
function indMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('indMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

/** Pinta el aviso de rango según los dígitos configurados. */
function indPintarAviso() {
    const aviso = document.getElementById('indAvisoRango');
    if (!indEstado.configurado) {
        aviso.textContent = 'No hay archivo configurado aún.';
        aviso.classList.add('error');
        return;
    }
    aviso.textContent = 'Rango válido de claves: '
        + indEstado.rangoMinimo + ' a ' + indEstado.rangoMaximo
        + ' (claves de ' + indEstado.digitos + ' dígito(s)).';
    aviso.classList.remove('error', 'exito');
}

/** Bloquea o desbloquea los botones de la hoja de índices. */
function indBloquearBotones(bloquear) {
    const ids = ['indBtnIniciar', 'indBtnInsertar', 'indBtnEliminar',
        'indBtnBuscarPrimario', 'indBtnBuscarSecundario',
        'indBtnBuscarMultinivel', 'indBtnReiniciar'];
    ids.forEach((id) => {
        const boton = document.getElementById(id);
        if (boton) {
            boton.disabled = bloquear;
        }
    });
}

/** Añade una entrada al panel de proceso de la hoja de índices. */
function indAnadirLog(texto, esError) {
    const lista = document.getElementById('indListaPasos');
    const div = document.createElement('div');
    div.className = 'paso' + (esError ? ' error' : '');
    div.innerHTML = '<span class="detalle">' + escapeHtml(texto) + '</span>';
    lista.appendChild(div);
    lista.scrollTop = lista.scrollHeight;
}

/** Aplica la configuración del archivo indexado. */
async function indAplicar() {
    if (indAnimando) {
        return;
    }
    const digitos = document.getElementById('indDigitos').value.trim();
    const cubetas = document.getElementById('indCubetas').value.trim();
    const capacidad = document.getElementById('indCapacidad').value.trim();
    if (digitos === '' || cubetas === '' || capacidad === '') {
        indMostrarMensaje('Indique las cifras, el número de cubetas y su capacidad.', true);
        return;
    }
    indAnimando = true;
    indBloquearBotones(true);
    try {
        const ruta = '/api/indices/configurar?digitos=' + encodeURIComponent(digitos)
            + '&cubetas=' + encodeURIComponent(cubetas)
            + '&capacidad=' + encodeURIComponent(capacidad);
        const resultado = await llamarApi(ruta);
        if (!resultado.ok) {
            indMostrarMensaje(resultado.mensaje, true);
            return;
        }
        indMostrarMensaje(resultado.mensaje, false);
        indRevelarOperaciones();
        document.getElementById('indListaPasos').innerHTML = '';
        document.getElementById('indClave').value = '';
        await indRecargarEstado();
    } catch (error) {
        indMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    } finally {
        indAnimando = false;
        indBloquearBotones(false);
    }
}

/** Limpia la sección de índices y restaura la configuración por defecto. */
async function indReiniciar() {
    if (indAnimando) {
        return;
    }
    indAnimando = true;
    indBloquearBotones(true);
    try {
        await llamarApi('/api/indices/reiniciar');
        indDigitos().value = 4;
        indCubetas().value = 6;
        indCapacidad().value = 2;
        document.getElementById('indZonaOperaciones').hidden = true;
        document.getElementById('indListaPasos').innerHTML = '';
        document.getElementById('indVisualCubetas').innerHTML = '';
        document.getElementById('indEstadoEstructura').textContent = '';
        document.getElementById('indEstadoAnimacion').textContent = '';
        document.getElementById('indMensaje').textContent = '';
        document.getElementById('indMensaje').classList.remove('error', 'exito');
        await indRecargarEstado();
        indMostrarMensaje('Sección de índices reiniciada.', false);
    } catch (error) {
        indMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        indAnimando = false;
        indBloquearBotones(false);
    }
}

/** Accesores cortos de los campos de configuración. */
function indDigitos() { return document.getElementById('indDigitos'); }
function indCubetas() { return document.getElementById('indCubetas'); }
function indCapacidad() { return document.getElementById('indCapacidad'); }

/** Ubica la cubeta que contiene una clave dentro del visual. */
function indUbicarCubeta(clave) {
    const objetivo = String(clave);
    const cubetas = document.querySelectorAll('#indVisualCubetas .cubeta');
    for (const cubeta of cubetas) {
        const chips = cubeta.querySelectorAll('.clave-ext, .clave-enlazada');
        for (const chip of chips) {
            if (chip.textContent.trim() === objetivo) {
                return cubeta;
            }
        }
    }
    return null;
}

/** Reproduce animada una búsqueda por índice resaltando cubetas y tablas. */
async function indAnimarBusqueda(pasos, encontrada, tipo, mensaje) {
    const pasosLog = document.getElementById('indListaPasos');
    pasosLog.innerHTML = '';

    indLimpiarResaltes();

    let previoCubeta = null;
    let previoFila = null;
    for (const paso of pasos) {
        if (previoCubeta) {
            previoCubeta.classList.remove('comparando');
            previoCubeta.classList.add('barrido');
        }
        if (previoFila) {
            previoFila.classList.remove('comparando');
        }
        document.getElementById('indEstadoAnimacion').textContent =
            'Paso ' + paso.numero + ': ' + paso.descripcion;

        const cubeta = paso.indice >= 0 ? document.querySelector(
            '#indVisualCubetas .cubeta[data-indice="' + paso.indice + '"]') : null;
        if (cubeta) {
            cubeta.classList.add('comparando');
            cubeta.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previoCubeta = cubeta;
        } else {
            previoCubeta = null;
        }

        const fila = indFilaDePaso(tipo, paso);
        if (fila) {
            fila.classList.add('comparando');
            fila.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previoFila = fila;
        } else {
            previoFila = null;
        }

        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        pasosLog.appendChild(div);
        pasosLog.scrollTop = pasosLog.scrollHeight;
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    document.getElementById('indEstadoAnimacion').textContent = '';

    const hallada = indUbicarCubeta(document.getElementById('indClave').value.trim());
    if (hallada) {
        hallada.classList.remove('comparando', 'barrido');
        hallada.classList.add('hallado');
    }

    if (tipo === 'PRIMARIO' && indEstado.estructura.indicePrimario) {
        indEncontrarFilaHallada('indTablaPrimario', tipo);
    } else if (tipo === 'SECUNDARIO'
            && indEstado.estructura.indiceSecundario) {
        indEncontrarFilaHallada('indTablaSecundario', tipo);
    } else if (tipo === 'MULTINIVEL'
            && indEstado.estructura.indiceMultinivel) {
        indEncontrarFilaHallada('indTablaMultinivel', tipo);
    }

    if (!encontrada) {
        indAnadirLog(mensaje, true);
        setTimeout(() => {
            if (hallada) {
                hallada.classList.remove('hallado');
            }
        }, 1500);
    }
    indAnadirLog((tipo === 'PRIMARIO' ? 'Resultado índice primario: '
        : tipo === 'SECUNDARIO' ? 'Resultado índice secundario: '
            : 'Resultado índice multinivel: ') + mensaje, !encontrada);
}

/** Devuelve la fila de la tabla del tipo activo que corresponde al paso. */
function indFilaDePaso(tipo, paso) {
    const clave = String(paso.claveComparada);
    let tabla;
    if (tipo === 'PRIMARIO') {
        tabla = document.getElementById('indTablaPrimario');
    } else if (tipo === 'SECUNDARIO') {
        tabla = document.getElementById('indTablaSecundario');
    } else {
        tabla = document.getElementById('indTablaMultinivel');
    }
    if (!tabla) {
        return null;
    }
    const filas = tabla.querySelectorAll('.ind-fila');
    for (const fila of filas) {
        const celda = fila.querySelector('.ind-celda-clave');
        if (celda && celda.textContent.trim() === clave) {
            return fila;
        }
    }
    return null;
}

/** Marca como hallada la fila de la tabla que contiene la clave buscada. */
function indEncontrarFilaHallada(tablaId, tipo) {
    const clave = document.getElementById('indClave').value.trim();
    const tabla = document.getElementById(tablaId);
    if (!tabla) {
        return;
    }
    const filas = tabla.querySelectorAll('.ind-fila');
    for (const fila of filas) {
        const celda = fila.querySelector('.ind-celda-clave');
        if (celda && celda.textContent.trim() === clave) {
            fila.classList.remove('comparando');
            fila.classList.add('hallado');
        }
    }
}

/** Quita todos los resaltes de cubetas, tablas y pasos previos. */
function indLimpiarResaltes() {
    document.querySelectorAll('#indVisualCubetas .cubeta').forEach((c) => {
        c.classList.remove('comparando', 'barrido', 'hallado', 'insertando');
    });
    document.querySelectorAll('.ind-tabla .ind-fila').forEach((f) => {
        f.classList.remove('comparando', 'hallado');
    });
}

/** Resalta la cubeta destino al insertar o eliminar una clave. */
async function indResaltarCubeta(clave) {
    const cubeta = indUbicarCubeta(clave);
    if (!cubeta) {
        return;
    }
    cubeta.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    cubeta.classList.add('insertando');
    await new Promise((resolver) => setTimeout(resolver, 800));
    cubeta.classList.remove('insertando');
}

/** Ejecuta una operación sobre el archivo indexado. */
async function indOperar(operacion, tipo) {
    if (indAnimando) {
        return;
    }
    const valor = document.getElementById('indClave').value.trim();
    if (valor === '') {
        indMostrarMensaje('Escriba una clave.', true);
        return;
    }
    if (parseInt(valor, 10) < parseInt(indEstado.rangoMinimo, 10)
            || parseInt(valor, 10) > parseInt(indEstado.rangoMaximo, 10)) {
        indMostrarMensaje('La clave ' + valor + ' está fuera del rango válido '
            + indEstado.rangoMinimo + '..' + indEstado.rangoMaximo + '.', true);
        return;
    }

    indAnimando = true;
    indBloquearBotones(true);
    try {
        let ruta;
        if (operacion === 'buscar') {
            ruta = '/api/indices/buscar?clave=' + encodeURIComponent(valor)
                + '&tipo=' + encodeURIComponent(tipo.toLowerCase());
        } else {
            ruta = '/api/indices/' + operacion + '?clave=' + encodeURIComponent(valor);
        }
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            if (!resultado.ok) {
                indAnadirLog(resultado.mensaje, true);
                indMostrarMensaje(resultado.mensaje, true);
                return;
            }
            await indAnimarBusqueda(resultado.pasos || [],
                resultado.encontrada, tipo, resultado.mensaje);
            indMostrarMensaje(resultado.mensaje, !resultado.encontrada);
        } else {
            if (!resultado.ok) {
                indMostrarMensaje(resultado.mensaje, true);
                indAnadirLog(resultado.mensaje, true);
                return;
            }
            await indRecargarEstado();
            indAnadirLog(resultado.mensaje, false);
            indMostrarMensaje(resultado.mensaje, false);
            if (operacion === 'insertar') {
                await indResaltarCubeta(valor);
            }
        }
    } catch (error) {
        indMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    } finally {
        indAnimando = false;
        indBloquearBotones(false);
    }
}

/** Dibuja el archivo de cubetas en la hoja de índices. */
function indDibujarCubetas() {
    const estadoVisual = document.getElementById('indEstadoEstructura');
    const visual = document.getElementById('indVisualCubetas');

    const est = indEstado.estructura || {};
    if (!indEstado.configurado) {
        estadoVisual.textContent =
            'Aún no hay archivo indexado. Aplique la configuración para operar.';
        estadoVisual.classList.remove('error', 'exito');
        visual.innerHTML = '';
        return;
    }

    estadoVisual.textContent = 'Archivo: ' + est.numCubetas
        + ' cubeta(s), capacidad base ' + est.capacidadCubeta
        + ' | Hash: clave mod ' + est.numCubetas
        + ' | Claves insertadas: ' + est.cantidad + '.';
    estadoVisual.classList.remove('error', 'exito');

    visual.innerHTML = '';
    const cubetas = est.cubetas || [];
    const grilla = document.createElement('div');
    grilla.className = 'fila-celdas completa';
    cubetas.forEach((cubeta) => grilla.appendChild(indCrearCubeta(cubeta)));
    visual.appendChild(grilla);
}

/** Crea el elemento visual de una cubeta del archivo indexado. */
function indCrearCubeta(cubeta) {
    const celda = document.createElement('div');
    celda.className = 'cubeta ' + (cubeta.cantidad > 0 ? 'ocupada' : 'vacia');
    celda.dataset.indice = cubeta.indice;

    const etiqueta = document.createElement('span');
    etiqueta.className = 'indice';
    etiqueta.textContent = 'Cubeta ' + cubeta.indice
        + ' (' + cubeta.cantidad + '/' + cubeta.capacidad + ')';
    celda.appendChild(etiqueta);

    const datos = cubeta.datos || [];
    if (datos.length === 0) {
        const vacia = document.createElement('span');
        vacia.className = 'valor';
        vacia.textContent = '—';
        celda.appendChild(vacia);
    } else {
        datos.forEach((clave, idx) => {
            const chip = document.createElement('span');
            chip.className = idx === 0 ? 'clave-ext' : 'clave-enlazada';
            chip.textContent = clave;
            celda.appendChild(chip);
        });
    }
    return celda;
}

/** Dibuja las tres tablas de índices (primario, secundario, multinivel). */
function indDibujarTablas() {
    const est = indEstado.estructura || {};
    const vacio =
        '<p class="ind-tabla-vacia">Sin entradas: inserte al menos una clave.</p>';

    // Índice primario
    const primario = est.indicePrimario || [];
    indRellenarTabla('indTablaPrimario', ['Clave del índice', 'Cubeta destino'],
        primario.map((e) => [e.clave, 'Cubeta ' + e.cubeta]),
        'indTablaPrimario', vacio);

    // Índice secundario
    const secundario = est.indiceSecundario || [];
    indRellenarTabla('indTablaSecundario', ['Clave', 'Cubeta', 'Posición'],
        secundario.map((e) => [e.clave, 'Cubeta ' + e.cubeta, 'Pos ' + e.posicion]),
        'indTablaSecundario', vacio);

    // Índice multinivel
    const multinivel = est.indiceMultinivel || [];
    indRellenarTabla('indTablaMultinivel',
        ['Clave del nivel superior', 'Entrada del índice primario'],
        multinivel.map((e) => [e.clave, 'Entrada ' + (e.posicionIndicePrimario + 1)]),
        'indTablaMultinivel', vacio);
}

/** Construye el HTML de una tabla de índices con sus filas. */
function indRellenarTabla(idContenedor, cabeceras, filas, idCorrelacion, vacio) {
    const contenedor = document.getElementById(idContenedor);
    if (!contenedor) {
        return;
    }
    if (filas.length === 0) {
        contenedor.innerHTML = vacio;
        return;
    }
    const tabla = document.createElement('table');
    tabla.className = 'ind-tabla';

    const thead = document.createElement('thead');
    const trCab = document.createElement('tr');
    cabeceras.forEach((cab) => {
        const th = document.createElement('th');
        th.textContent = cab;
        trCab.appendChild(th);
    });
    thead.appendChild(trCab);
    tabla.appendChild(thead);

    const tbody = document.createElement('tbody');
    filas.forEach((fila) => {
        const tr = document.createElement('tr');
        tr.className = 'ind-fila';
        const tdClave = document.createElement('td');
        tdClave.className = 'ind-celda-clave';
        tdClave.textContent = fila[0];
        tr.appendChild(tdClave);
        for (let i = 1; i < fila.length; i++) {
            const td = document.createElement('td');
            td.textContent = fila[i];
            tr.appendChild(td);
        }
        tbody.appendChild(tr);
    });
    tabla.appendChild(tbody);
    contenedor.innerHTML = '';
    contenedor.appendChild(tabla);
}

// --- Visualización de índices estilo VistaIndices.py (solo esta sección) ---

/** Claves reales guardadas en el archivo, recorriendo las cubetas. */
function indSimClavesDelEstado() {
    const cubetas = (indEstado.estructura || {}).cubetas || [];
    const claves = [];
    cubetas.forEach((cubeta) => {
        const cantidad = Number(cubeta.cantidad || 0);
        (cubeta.datos || []).slice(0, cantidad).forEach((clave) => {
            if (clave !== 0) {
                claves.push(String(clave));
            }
        });
    });
    return claves;
}

/** Entradas del índice según el tipo y nivel seleccionados. */
function indSimEntradasDelEstado(tipo) {
    const est = indEstado.estructura || {};
    const nivel = document.getElementById('indSimNiveles').value;
    if (nivel === 'Multinivel') {
        return (est.indiceMultinivel || []).map((entrada) =>
            entrada.clave + ' → E' + (entrada.posicionIndicePrimario + 1));
    }
    if (tipo === 'Secundario') {
        return (est.indiceSecundario || []).map((entrada) =>
            entrada.clave + ' → C' + entrada.cubeta + ' P' + entrada.posicion);
    }
    return (est.indicePrimario || []).map((entrada) =>
        entrada.clave + ' → C' + entrada.cubeta);
}

/** Refresca el esquema cuando cambian las claves del archivo indexado. */
function indSimSincronizarEstado() {
    if (indSimClavesDelEstado().length > 0) {
        indSimCalcular();
    } else {
        indSimInicializar(indTipoActivo);
    }
}

/** Deja el esquema en su estado inicial, sin datos calculados. */
function indSimInicializar(tipoActivo) {
    document.getElementById('indSimTipo').value =
        tipoActivo === 'SECUNDARIO' ? 'Secundario' : 'Primario';
    document.getElementById('indSimNiveles').value =
        tipoActivo === 'MULTINIVEL' ? 'Multinivel' : 'Un Nivel';
    document.getElementById('indSimMensaje').textContent = '';
    document.getElementById('indSimMensaje').classList.remove('error', 'exito');
    document.getElementById('indSimTabla').innerHTML = '';
    indSimDibujar(null);
}

/** Convierte una lista de textos en líneas SVG, con un límite visible. */
function indSimLineasSvg(lineas, x, y, maximo) {
    const visibles = lineas.slice(0, maximo);
    if (lineas.length > maximo) {
        visibles.push('… y ' + (lineas.length - maximo) + ' más');
    }
    if (visibles.length === 0) {
        return '<text class="ind-sim-claves" x="' + x + '" y="' + y
            + '">(sin datos)</text>';
    }
    return '<text class="ind-sim-claves" x="' + x + '" y="' + y + '">'
        + visibles.map((linea, indice) => '<tspan x="' + x + '" dy="'
            + (indice === 0 ? 0 : 15) + '">' + escapeHtml(linea) + '</tspan>').join('')
        + '</text>';
}

/** Dibuja el esquema "Índice / Archivo Principal" con sus bloques. */
function indSimDibujar(datos) {
    const lienzo = document.getElementById('indSimLienzo');
    if (!lienzo) {
        return;
    }
    if (!datos) {
        lienzo.innerHTML = `
            <svg class="ind-sim-svg" viewBox="0 0 640 500" role="img"
                 aria-label="Esquema de índices sin calcular">
                <text class="ind-sim-vacio" x="320" y="250">
                    Ingrese datos y presione Calcular
                </text>
            </svg>`;
        return;
    }
    const tipo = escapeHtml(datos.tipo);
    lienzo.innerHTML = `
        <svg class="ind-sim-svg" viewBox="0 0 640 500" role="img"
             aria-label="Esquema de índice ${tipo} y archivo principal">
            <text class="ind-sim-titulo" x="160" y="58">Índice ${tipo}</text>
            <rect class="ind-sim-borde" x="60" y="80" width="200" height="380"></rect>
            <rect class="ind-sim-borde" x="60" y="90" width="200" height="40"></rect>
            <text class="ind-sim-bloque" x="160" y="116">B1</text>
            <text class="ind-sim-claves-titulo" x="160" y="158">Entradas del índice</text>
            ${indSimLineasSvg(datos.entradas || [], 160, 180, 12)}
            <rect class="ind-sim-borde" x="60" y="410" width="200" height="40"></rect>
            <text class="ind-sim-bloque" x="160" y="436">B${datos.bloquesIdx}</text>

            <text class="ind-sim-titulo" x="480" y="58">Archivo Principal</text>
            <rect class="ind-sim-borde" x="380" y="80" width="200" height="380"></rect>
            <rect class="ind-sim-borde" x="380" y="85" width="200" height="50"></rect>
            <text class="ind-sim-bloque" x="480" y="116">B1</text>
            <text class="ind-sim-claves-titulo" x="480" y="158">Claves guardadas (${(datos.claves || []).length})</text>
            ${indSimLineasSvg(datos.claves || [], 480, 180, 12)}
            <rect class="ind-sim-borde" x="380" y="405" width="200" height="50"></rect>
            <text class="ind-sim-bloque" x="480" y="436">B${datos.bloquesDat}</text>

            <line class="ind-sim-linea" x1="260" y1="110" x2="380" y2="110"></line>
            <line class="ind-sim-linea" x1="260" y1="430" x2="380" y2="430"></line>
            <text class="ind-sim-etiqueta" x="350" y="122">${datos.rpb}</text>
            <text class="ind-sim-etiqueta" x="330" y="457">${datos.n}</text>
        </svg>`;
}

/** Llena la tabla "N. Est / Variable / Valor" del esquema. */
function indSimLlenarTabla(filas) {
    const cuerpo = document.getElementById('indSimTabla');
    if (!cuerpo) {
        return;
    }
    cuerpo.innerHTML = filas.map((fila) => '<tr>'
        + '<td>' + escapeHtml(fila[0]) + '</td>'
        + '<td>' + escapeHtml(fila[1]) + '</td>'
        + '<td>' + escapeHtml(String(fila[2])) + '</td>'
        + '</tr>').join('');
}

/** Calcula los parámetros del esquema y lo grafica, como en VistaIndices.py. */
function indSimCalcular() {
    const aviso = document.getElementById('indSimMensaje');
    const campos = {
        B: Number(document.getElementById('indSimBloque').value),
        n: Number(document.getElementById('indSimRegs').value),
        r: Number(document.getElementById('indSimTamReg').value),
        si: Number(document.getElementById('indSimTamInd').value)
    };
    const invalido = Object.values(campos).some((valor) =>
        !Number.isInteger(valor) || valor <= 0);
    if (invalido) {
        aviso.textContent = 'Ingrese solo números enteros positivos.';
        aviso.classList.add('error');
        aviso.classList.remove('exito');
        return;
    }
    const rpb = Math.floor(campos.B / campos.r);
    const fbi = Math.floor(campos.B / campos.si);
    if (rpb < 1 || fbi < 1) {
        aviso.textContent = 'El tamaño de bloque debe ser mayor que el registro '
            + 'y que la entrada de índice.';
        aviso.classList.add('error');
        aviso.classList.remove('exito');
        return;
    }
    aviso.textContent = '';
    aviso.classList.remove('error', 'exito');

    const tipo = document.getElementById('indSimTipo').value;
    const bloquesDat = Math.ceil(campos.n / rpb);
    const entradasIdx = tipo === 'Primario' ? bloquesDat : campos.n;
    const bloquesIdx = Math.ceil(entradasIdx / fbi);

    indSimDibujar({
        tipo, n: campos.n, rpb, bloquesDat, bloquesIdx,
        claves: indSimClavesDelEstado(),
        entradas: indSimEntradasDelEstado(tipo)
    });
    indSimLlenarTabla([
        ['1', 'Cant. Registros', campos.n],
        ['1', 'Reg. x Bloque', rpb],
        ['1', 'Total Bloques Data', bloquesDat],
        ['2', 'Entradas Índice (' + tipo + ')', entradasIdx],
        ['2', 'Índices x Bloque', fbi],
        ['2', 'Total Bloques Índice', bloquesIdx]
    ]);
}

// --- Eventos de la sección de índices ---
document.getElementById('indBtnIniciar').addEventListener('click', indAplicar);
document.getElementById('indBtnInsertar').addEventListener('click', () => indOperar('insertar'));
document.getElementById('indBtnEliminar').addEventListener('click', () => indOperar('eliminar'));
document.getElementById('indBtnReiniciar').addEventListener('click', indReiniciar);
document.getElementById('indBtnBuscarPrimario').addEventListener('click', () => indOperar('buscar', 'PRIMARIO'));
document.getElementById('indBtnBuscarSecundario').addEventListener('click', () => indOperar('buscar', 'SECUNDARIO'));
document.getElementById('indBtnBuscarMultinivel').addEventListener('click', () => indOperar('buscar', 'MULTINIVEL'));

// ====================================================================
// BÚSQUEDAS EXTERNAS (CUBETAS DINÁMICAS)
// ====================================================================

/** Estado de la última consulta /api/externo/estado. */
let extEstado = { seleccionHecha: false, estructura: {} };

/** Método de búsqueda externa de la hoja abierta. */
let extMetodoActual = null;

/**
 * true cuando la hoja externa abierta es la "Transformación de claves": ahí
 * el método real lo decide la función hash elegida (HASH MOD, HASH CUADRADO,
 * HASH TRUNCAMIENTO o HASH PLEGAMIENTO), que también fija DÓNDE se ubica cada
 * clave en las cubetas.
 */
let extEsTransformacion = false;

/** true mientras una animación externa está en curso. */
let extAnimando = false;

/** Recarga el estado externo desde el servidor. */
async function extRecargarEstado() {
    extEstado = await llamarApi('/api/externo/estado');
    extPintarAviso();
    extDibujar();
    return extEstado;
}

/** Muestra el método externo en la hoja y navega a su configuración. */
function extAbrirMetodo(nombre) {
    extMetodoActual = nombre;
    extEsTransformacion = false;
    document.getElementById('extFilaFuncion').hidden = true;
    const migas = ['Algoritmos de búsqueda', 'Búsquedas externas', nombre];

    document.getElementById('extTituloMetodo').textContent = nombre;
    document.getElementById('extAyudaMetodo').textContent = '';
    document.getElementById('extZonaOperaciones').hidden = true;
    document.getElementById('extArchivoInput').value = '';
    document.getElementById('extListaPasos').innerHTML = '';
    document.getElementById('extMensaje').textContent =
        'Aplique la configuración para comenzar a operar.';
    document.getElementById('extMensaje').classList.remove('error', 'exito');
    document.getElementById('extEstadoEstructura').textContent = '';
    document.getElementById('extVisualCubetas').innerHTML = '';
    document.getElementById('extEstadoAnimacion').textContent = '';

    navegarA('vista-externometodo', migas);
}

/**
 * Abre la hoja "Búsquedas externas dinámicas": el método (LINEAL/BINARIA) ya
 * viene elegido por el botón de entrada; aquí solo se configura el tipo de
 * estructura (TOTAL/PARCIAL) y los parámetros.
 */
function extAbrirDinamicas(metodo) {
    extMetodoActual = metodo || 'LINEAL';
    extEsTransformacion = false;
    document.getElementById('extFilaFuncion').hidden = true;
    document.getElementById('extTituloMetodo').textContent = 'Búsquedas externas dinámicas';
    document.getElementById('extAyudaMetodo').textContent =
        'Elija el tipo de estructura dinámica '
        + '(TOTAL duplica al expandir, PARCIAL crece un 50 %) y los parámetros.';
    document.getElementById('extZonaOperaciones').hidden = true;
    document.getElementById('extArchivoInput').value = '';
    document.getElementById('extListaPasos').innerHTML = '';
    document.getElementById('extMensaje').textContent =
        'Aplique la configuración para comenzar a operar.';
    document.getElementById('extMensaje').classList.remove('error', 'exito');
    document.getElementById('extEstadoEstructura').textContent = '';
    document.getElementById('extVisualCubetas').innerHTML = '';
    document.getElementById('extEstadoAnimacion').textContent = '';

    navegarA('vista-externometodo',
        ['Algoritmos de búsqueda', 'Búsquedas externas', 'Búsquedas externas dinámicas']);
}

/** Habilita el selector de función hash externo (al abrir la hoja se vuelve a preguntar). */
function extHabilitarFuncion() {
    document.querySelectorAll('input[name="extFuncionHash"]').forEach((radio) => {
        radio.disabled = false;
    });
}

/** Bloquea el selector de función hash externo (regla: inmodificable una vez aplicada). */
function extDeshabilitarFuncion() {
    document.querySelectorAll('input[name="extFuncionHash"]').forEach((radio) => {
        radio.disabled = true;
    });
}

/**
 * Abre la hoja "Búsqueda por transformación de claves" de las EXTERNAS: el
 * método real lo fija la función hash marcada (HASH MOD, HASH CUADRADO, HASH
 * TRUNCAMIENTO o HASH PLEGAMIENTO), que también decide en qué CUBETA vive
 * cada clave. La estructura conserva sus características externas.
 */
function extAbrirTransformacion() {
    extMetodoActual = 'TRANSFORMACION EXTERNA';
    extEsTransformacion = true;
    extHabilitarFuncion();
    document.getElementById('extFilaFuncion').hidden = false;
    document.getElementById('extTituloMetodo').textContent =
        'Búsqueda externa por transformación de claves';
    document.getElementById('extAyudaMetodo').textContent =
        'La función hash elegida define el método de búsqueda y decide '
        + 'DÓNDE se ubica cada clave en las cubetas (la estructura conserva '
        + 'su crecimiento dinámico, un espacio por cubeta y claves enlazadas). '
        + 'No puede cambiarse una vez aplicada la configuración.';
    document.getElementById('extZonaOperaciones').hidden = true;
    document.getElementById('extArchivoInput').value = '';
    document.getElementById('extListaPasos').innerHTML = '';
    document.getElementById('extMensaje').textContent =
        'Aplique la configuración para comenzar a operar.';
    document.getElementById('extMensaje').classList.remove('error', 'exito');
    document.getElementById('extEstadoEstructura').textContent = '';
    document.getElementById('extVisualCubetas').innerHTML = '';
    document.getElementById('extEstadoAnimacion').textContent = '';

    if (extEstado.seleccionHecha
            && ['HASH MOD', 'HASH CUADRADO', 'HASH TRUNCAMIENTO',
                'HASH PLEGAMIENTO'].includes(extEstado.metodo)) {
        const coincidente = document.querySelector(
            'input[name="extFuncionHash"][value="' + extEstado.funcion + '"]');
        if (coincidente) {
            coincidente.checked = true;
        }
    }

    navegarA('vista-externometodo',
        ['Algoritmos de búsqueda', 'Búsquedas externas',
            'Transformación de claves']);
}

/** Devuelve el método de búsqueda externo activo. */
function extMetodoActivo() {
    if (extEsTransformacion) {
        const marcada = document.querySelector(
            'input[name="extFuncionHash"]:checked');
        return marcada ? marcada.value : null;
    }
    return extMetodoActual;
}

/** Aplica dígitos y selecciona el método externo, luego revela las operaciones. */
async function extAplicar() {
    const digitos = document.getElementById('extDigitos').value.trim();
    if (digitos === '') {
        extMostrarMensaje('Indique la cantidad de dígitos de la clave.', true);
        return;
    }
    const metodo = extMetodoActivo();
    if (metodo === null) {
        extMostrarMensaje('Seleccione primero el método de búsqueda externa.', true);
        return;
    }
    try {
        const cubetasFila = document.getElementById('extNumCubetas').value.trim();
        const filas = document.getElementById('extFilas').value.trim();
        const tipoSel = document.querySelector('input[name="extTipo"]:checked');
        const tipo = tipoSel ? tipoSel.value : 'TOTAL';
        let rutaConfig = '/api/externo/configurar?digitos=' + digitos
            + '&tipo=' + encodeURIComponent(tipo);
        if (cubetasFila !== '' && filas !== '') {
            rutaConfig += '&cubetasPorFila=' + cubetasFila + '&filas=' + filas;
        } else if (cubetasFila !== '') {
            rutaConfig += '&numCubetas=' + cubetasFila;
        }
        const configurado = await llamarApi(rutaConfig);
        if (!configurado.ok) {
            extMostrarMensaje(configurado.mensaje, true);
            return;
        }
        const rutaSel = '/api/externo/seleccionar?metodo='
            + encodeURIComponent(metodo);
        const seleccionado = await llamarApi(rutaSel);
        if (!seleccionado.ok) {
            extMostrarMensaje(seleccionado.mensaje, true);
            return;
        }
        if (extEsTransformacion) {
            extDeshabilitarFuncion();
        }
        document.getElementById('extZonaOperaciones').hidden = false;
        document.getElementById('extListaPasos').innerHTML = '';
        await extRecargarEstado();
        extMostrarMensaje(seleccionado.mensaje, false);
        document.getElementById('extZonaOperaciones')
            .scrollIntoView({ block: 'start', behavior: 'smooth' });
    } catch (error) {
        extMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    }
}

function extMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('extMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

function extPintarAviso() {
    const aviso = document.getElementById('extAvisoRango');
    const estado = extEstado;
    if (!estado.seleccionHecha) {
        aviso.textContent = '';
        return;
    }
    aviso.textContent = 'Claves de ' + estado.digitos + ' dígito(s): rango '
        + estado.rangoMinimo + '..' + estado.rangoMaximo
        + ' | Método activo: ' + estado.metodo
        + ' | Hash: ' + (estado.funcion || 'HASH MOD')
        + ' | Estructura: ' + (estado.estructura.tipoEstructura || 'TOTAL') + '.';
    aviso.classList.remove('error', 'exito');
}

/** Bloquea o habilita los botones de operación externa durante la animación. */
function extBloquearBotones(bloquear) {
    ['extBtnInsertar', 'extBtnBuscar', 'extBtnEliminar', 'extBtnReiniciar'
    ].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Agrega una línea al registro del proceso externo. */
function extAnadirLog(texto, esError) {
    const contenedor = document.getElementById('extListaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Localiza la celda-cubeta que contiene una clave dada. */
function extUbicarCubeta(clave) {
    const objetivo = String(clave);
    const cubetas = document.querySelectorAll('#extVisualCubetas .cubeta');
    for (const cubeta of cubetas) {
        const chips = cubeta.querySelectorAll('.clave-ext');
        for (const chip of chips) {
            if (chip.textContent.trim() === objetivo) {
                return cubeta;
            }
        }
    }
    return null;
}

/**
 * Reproduce la búsqueda externa animada: ilumina la cubeta comparada en cada
 * paso y registra el detalle en el panel derecho.
 */
async function extAnimarBusqueda(pasos, encontrada) {
    const pasosLog = document.getElementById('extListaPasos');
    pasosLog.innerHTML = '';

    let previo = null;
    for (const paso of pasos) {
        if (previo) {
            previo.cubeta.classList.remove('comparando');
            previo.cubeta.classList.add('barrido');
        }
        document.getElementById('extEstadoAnimacion').textContent =
            'Paso ' + paso.numero + ': ' + paso.descripcion;
        const cubeta = document.querySelector(
            '#extVisualCubetas .cubeta[data-indice="' + paso.indice + '"]');
        if (cubeta) {
            cubeta.classList.add('comparando');
            cubeta.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previo = { cubeta };
        } else {
            previo = null;
        }
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        pasosLog.appendChild(div);
        pasosLog.scrollTop = pasosLog.scrollHeight;
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    if (previo) {
        previo.cubeta.classList.remove('comparando');
    }
    document.getElementById('extEstadoAnimacion').textContent = '';
}

/** Animación de inserción externa: resalta la cubeta destino. */
function extAnimarInsercion(detalle) {
    const cubeta = document.querySelector(
        '#extVisualCubetas .cubeta[data-indice="' + detalle.cubeta + '"]');
    if (!cubeta) {
        return;
    }
    cubeta.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    cubeta.classList.add(detalle.tipo === 'colision' ? 'colision' : 'insertando');
    setTimeout(() => {
        cubeta.classList.remove('colision', 'insertando');
    }, 900);
}

/** Operación externa genérica (insertar/buscar/eliminar). */
async function extOperar(operacion) {
    if (extAnimando) {
        return;
    }
    const valor = document.getElementById('extClave').value.trim();
    if (valor === '') {
        extMostrarMensaje('Escriba una clave.', true);
        return;
    }
    if (parseInt(valor, 10) < parseInt(extEstado.rangoMinimo, 10)
            || parseInt(valor, 10) > parseInt(extEstado.rangoMaximo, 10)) {
        extMostrarMensaje('La clave ' + valor + ' está fuera del rango válido '
            + extEstado.rangoMinimo + '..' + extEstado.rangoMaximo + '.', true);
        return;
    }

    extAnimando = true;
    extBloquearBotones(true);
    try {
        const ruta = '/api/externo/' + operacion + '?clave=' + encodeURIComponent(valor);
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            await extRecargarEstado();
            await extAnimarBusqueda(resultado.pasos || [], resultado.encontrada);
            if (resultado.encontrada) {
                const cubeta = document.querySelector(
                    '#extVisualCubetas .cubeta[data-indice="' + resultado.indice + '"]');
                if (cubeta) {
                    cubeta.classList.remove('comparando', 'barrido');
                    cubeta.classList.add('hallado');
                    cubeta.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
                    setTimeout(() => cubeta.classList.remove('hallado'), 2200);
                }
            }
            extAnadirLog(resultado.mensaje, !resultado.encontrada);
            extMostrarMensaje(resultado.mensaje, !resultado.encontrada);
        } else {
            document.getElementById('extListaPasos').innerHTML = '';
            if (!resultado.ok) {
                extAnadirLog(resultado.mensaje, true);
                extMostrarMensaje(resultado.mensaje, true);
                return;
            }
            await extRecargarEstado();
            if (operacion === 'insertar') {
                extAnimarInsercion({ cubeta: resultado.cubeta, tipo: resultado.tipo });
                if (resultado.tipo === 'colision') {
                    extAnadirLog('¡Colisión! La cubeta ' + resultado.cubeta
                        + ' ya contenía otra clave; quedan ENLAZADAS.', false);
                }
                if (resultado.expansionTotal && resultado.expansionTotal > 0) {
                    const reps = Intl.NumberFormat('es').format(
                        extEstado.estructura.cantidad);
                    const aviso = 'EXPANSIÓN: la estructura superó el 75% de '
                        + 'capacidad y se redimensionó a ' + resultado.expansionTotal
                        + ' cubetas, recalculando el hash con el nuevo total '
                        + '(' + reps + ' datos, incluyendo los enlazados).';
                    extAnadirLog(aviso, false);
                    extMostrarMensaje(aviso, false);
                    document.getElementById('extMensaje').classList.remove('error', 'exito');
                    document.getElementById('extMensaje').classList.add('exito');
                } else {
                    extAnadirLog(resultado.mensaje, false);
                    extMostrarMensaje(resultado.mensaje, false);
                }
            } else {
                extAnadirLog(resultado.mensaje, false);
                extMostrarMensaje(resultado.mensaje, false);
            }
        }
    } catch (error) {
        extMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    } finally {
        extAnimando = false;
        extBloquearBotones(false);
    }
}

/** Limpia la búsqueda externa y vuelve a la pantalla de métodos externos. */
async function extReiniciar() {
    if (extAnimando) {
        return;
    }
    extAnimando = true;
    extBloquearBotones(true);
    try {
        await llamarApi('/api/externo/reiniciar');
        extMetodoActual = null;
        extEsTransformacion = false;
        extHabilitarFuncion();
        document.getElementById('extFilaFuncion').hidden = true;
        const modRadio = document.querySelector(
            'input[name="extFuncionHash"][value="HASH MOD"]');
        if (modRadio) {
            modRadio.checked = true;
        }
        await extRecargarEstado();
        document.getElementById('extZonaOperaciones').hidden = true;
        document.getElementById('extListaPasos').innerHTML = '';
        document.getElementById('extVisualCubetas').innerHTML = '';
        document.getElementById('extEstadoEstructura').textContent = '';
        document.getElementById('extEstadoAnimacion').textContent = '';
        document.getElementById('extMensaje').textContent = '';
        document.getElementById('extMensaje').classList.remove('error', 'exito');
        document.getElementById('extDigitos').value = '4';
        document.getElementById('extNumCubetas').value = '4';
        document.getElementById('extFilas').value = '1';
        document.getElementById('extArchivoInput').value = '';
        const totalRadio = document.querySelector('input[name="extTipo"][value="TOTAL"]');
        if (totalRadio) {
            totalRadio.checked = true;
        }
        navegarA('vista-externas',
            ['Algoritmos de búsqueda', 'Búsquedas externas']);
    } catch (error) {
        extMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        extAnimando = false;
        extBloquearBotones(false);
    }
}

/** Descarga la estructura externa actual como archivo JSON. */
function extExportar() {
    const est = extEstado.estructura || {};
    if (!extEstado.seleccionHecha || !Array.isArray(est.cubetas)) {
        extMostrarMensaje('No hay estructura externa que exportar: aplique la configuración primero.', true);
        return;
    }
    const claves = [];
    est.cubetas.forEach((cubeta) => {
        (cubeta.datos || []).forEach((clave) => claves.push(clave));
    });
    const datos = {
        version: 1,
        digitos: extEstado.digitos,
        metodo: extEstado.metodo,
        tipo: est.tipoEstructura || 'TOTAL',
        filas: est.filas,
        cubetasPorFila: est.cubetasPorFila,
        claves: claves
    };
    const texto = JSON.stringify(datos, null, 2);
    descargarArchivo('estructura.json', texto);
    extMostrarMensaje('Estructura externa exportada: archivo "estructura.json" '
        + 'descargado con ' + claves.length + ' clave(s).', false);
}

/** Abre el selector de archivo para cargar la estructura exportada. */
function extCargar() {
    document.getElementById('extArchivoInput').click();
}

/**
 * Lee el archivo JSON elegido, reconstruye la configuración (filas y cifras)
 * y reinserta todas las claves para restaurar las cubetas.
 */
async function extCargarArchivo(evento) {
    const archivo = evento.target.files && evento.target.files[0];
    if (!archivo) {
        return;
    }
    try {
        const contenido = await archivo.text();
        const datos = JSON.parse(contenido);
        const claves = datos.claves;
        if (!Array.isArray(claves)) {
            throw new Error('El archivo no contiene la lista "claves".');
        }
        const digitos = datos.digitos;
        const filas = datos.filas;
        const cubetasPorFila = datos.cubetasPorFila;
        const metodo = datos.metodo;
        const tipo = datos.tipo || 'TOTAL';
        let ruta = '/api/externo/cargar?digitos=' + encodeURIComponent(digitos)
            + '&cubetasPorFila=' + encodeURIComponent(cubetasPorFila)
            + '&filas=' + encodeURIComponent(filas)
            + '&metodo=' + encodeURIComponent(metodo)
            + '&tipo=' + encodeURIComponent(tipo)
            + '&claves=' + encodeURIComponent(claves.join(','));
        const resultado = await llamarApi(ruta);
        extMetodoActual = datos.metodo;
        extEsTransformacion = false;
        extHabilitarFuncion();
        document.getElementById('extFilaFuncion').hidden = true;
        const radioTipo = document.querySelector(
            'input[name="extTipo"][value="' + tipo + '"]');
        if (radioTipo) {
            radioTipo.checked = true;
        }
        if (['HASH MOD', 'HASH CUADRADO', 'HASH TRUNCAMIENTO',
            'HASH PLEGAMIENTO'].includes(metodo)) {
            const radioFuncion = document.querySelector(
                'input[name="extFuncionHash"][value="' + metodo + '"]');
            if (radioFuncion) {
                radioFuncion.checked = true;
            }
        }
        document.getElementById('extArchivoInput').value = '';
        if (resultado.ok) {
            document.getElementById('extTituloMetodo').textContent = datos.metodo;
            document.getElementById('extZonaOperaciones').hidden = false;
            await extRecargarEstado();
            extMostrarMensaje(resultado.mensaje, false);
        } else {
            extMostrarMensaje(resultado.mensaje, true);
        }
    } catch (error) {
        extMostrarMensaje('Archivo inválido: ' + error.message, true);
        document.getElementById('extArchivoInput').value = '';
    }
}

/** Dibuja la grilla de cubetas de la estructura externa. */
function extDibujar() {
    const estadoVisual = document.getElementById('extEstadoEstructura');
    const visual = document.getElementById('extVisualCubetas');

    const est = extEstado.estructura || {};
    if (!extEstado.seleccionHecha) {
        estadoVisual.textContent = 'Aún no hay método externo activo. Aplique la configuración.';
        estadoVisual.classList.remove('error', 'exito');
        visual.innerHTML = '';
        return;
    }
    estadoVisual.textContent = 'Estructura: ' + (est.tipoEstructura || 'TOTAL')
        + ' | Hash: ' + (extEstado.funcion || 'HASH MOD')
        + ' | Cubetas: ' + est.numCubetas
        + ' (' + est.cubetasPorFila + ' por fila x ' + est.filas + ' fila(s))'
        + ' | Claves: ' + est.cantidad
        + ' | Capacidad base: ' + est.capacidadBase
        + ' | Densidad: ' + (est.densidadExpansion * 100).toFixed(2) + '%.';
    estadoVisual.classList.remove('error', 'exito');

    visual.innerHTML = '';

    const cubetas = est.cubetas || [];
    const porFila = Math.max(1, est.cubetasPorFila || cubetas.length);
    const filas = Math.max(1, est.filas || 1);

    const grilla = document.createElement('div');
    grilla.className = 'ext-grilla-externa';

    const filaCab = document.createElement('div');
    filaCab.className = 'ext-fila-col-indices';
    const celdaVacia = document.createElement('div');
    celdaVacia.className = 'ext-indice-fila';
    filaCab.appendChild(celdaVacia);
    for (let c = 0; c < porFila; c++) {
        const cab = document.createElement('div');
        cab.className = 'ext-indice-col';
        cab.textContent = c;
        filaCab.appendChild(cab);
    }
    grilla.appendChild(filaCab);

    for (let f = 0; f < filas; f++) {
        const filaEnvoltura = document.createElement('div');
        filaEnvoltura.className = 'ext-fila-con-indice';
        const indiceFila = document.createElement('div');
        indiceFila.className = 'ext-indice-fila';
        indiceFila.textContent = f;
        filaEnvoltura.appendChild(indiceFila);

        const grillaCubetas = document.createElement('div');
        grillaCubetas.className = 'fila-celdas completa';
        grillaCubetas.dataset.fila = f;
        const desde = f * porFila;
        const hasta = Math.min(cubetas.length, desde + porFila);
        for (let i = desde; i < hasta; i++) {
            grillaCubetas.appendChild(extCrearCubeta(cubetas[i]));
        }
        filaEnvoltura.appendChild(grillaCubetas);
        grilla.appendChild(filaEnvoltura);
    }
    visual.appendChild(grilla);
}

function extCrearCubeta(cubeta) {
    const celda = document.createElement('div');
    celda.className = 'cubeta ' + (cubeta.cantidad > 0 ? 'ocupada' : 'vacia');
    celda.dataset.indice = cubeta.indice;

    const slot = (cubeta.capacidad || 1) > 0 ? (cubeta.capacidad || 1) : 1;
    const ocupaSlot = cubeta.cantidad > 0 ? 1 : 0;

    const etiqueta = document.createElement('span');
    etiqueta.className = 'indice';
    etiqueta.textContent = 'Cubeta ' + cubeta.indice
        + ' (' + ocupaSlot + '/' + slot + ')';
    celda.appendChild(etiqueta);

    const datos = cubeta.datos || [];
    if (datos.length === 0) {
        const vacia = document.createElement('span');
        vacia.className = 'valor';
        vacia.textContent = '—';
        celda.appendChild(vacia);
    } else {
        datos.forEach((clave, idx) => {
            const chip = document.createElement('span');
            chip.className = idx === 0 ? 'clave-ext' : 'clave-enlazada';
            chip.textContent = clave;
            celda.appendChild(chip);
        });
        if (datos.length > 1) {
            const nota = document.createElement('span');
            nota.className = 'indice nota-enlazada';
            nota.textContent = '+' + (datos.length - 1) + ' enlazada(s)';
            celda.appendChild(nota);
        }
    }
    return celda;
}

// --- Eventos de búsquedas externas ---
document.querySelectorAll('[data-externo]').forEach((boton) => {
    boton.addEventListener('click', () => extAbrirMetodo(boton.dataset.externo));
});
document.getElementById('btnVerDinaLineal').addEventListener('click', () =>
    extAbrirDinamicas('LINEAL'));
document.getElementById('btnVerDinaBinaria').addEventListener('click', () =>
    extAbrirDinamicas('BINARIA'));
document.getElementById('btnVerDinaTransformacion').addEventListener('click',
    () => extAbrirTransformacion());
document.getElementById('extBtnIniciar').addEventListener('click', extAplicar);
document.getElementById('extBtnInsertar').addEventListener('click', () => extOperar('insertar'));
document.getElementById('extBtnBuscar').addEventListener('click', () => extOperar('buscar'));
document.getElementById('extBtnEliminar').addEventListener('click', () => extOperar('eliminar'));
document.getElementById('extBtnReiniciar').addEventListener('click', extReiniciar);
document.getElementById('extBtnExportar').addEventListener('click', extExportar);
document.getElementById('extBtnCargar').addEventListener('click', extCargar);
document.getElementById('extArchivoInput').addEventListener('change', extCargarArchivo);

// ====================================================================
// ÁRBOL DIGITAL DE LETRAS (BÚSQUEDA POR RESIDUOS A-Z)
// ====================================================================

/** Estado de la última consulta /api/letras/estado. */
let arbEstado = { seleccionHecha: false, estructura: {} };

/** true mientras una animación del árbol de letras está en curso. */
let arbAnimando = false;

/** Límites del zoom manual del árbol. */
const ARB_ESCALA_MIN = 0.05;
const ARB_ESCALA_MAX = 3;

/** true mientras el zoom queda en modo "Encajar" (auto-ajuste al espacio). */
let arbZoomAuto = true;

/** Factor de zoom manual vigente (usado si arbZoomAuto es false). */
let arbEscala = 1;

/** Recarga el estado del árbol de letras desde el servidor. */
async function arbRecargarEstado() {
    arbEstado = await llamarApi('/api/letras/estado');
    arbPintarAviso();
    arbActualizarResumen();
    arbDibujar();
    return arbEstado;
}

/** Lista las letras insertadas (recorrido en orden) en la tarjeta izquierda. */
function arbActualizarResumen() {
    const zona = document.getElementById('arbResumenLetras');
    if (!zona) {
        return;
    }
    const letras = [];
    (function recorrer(nodo) {
        if (!nodo) {
            return;
        }
        if (nodo.izq) {
            recorrer(nodo.izq);
        }
        if (nodo.letra) {
            letras.push(nodo.letra);
        }
        if (nodo.der) {
            recorrer(nodo.der);
        }
    })(arbEstado && arbEstado.estructura ? arbEstado.estructura.raiz : null);
    zona.innerHTML = '';
    if (!letras.length) {
        zona.textContent = '(vacío)';
        return;
    }
    letras.forEach((letra) => {
        const chip = document.createElement('span');
        chip.className = 'chip-letra';
        chip.textContent = letra;
        zona.appendChild(chip);
    });
}

/** Abre la hoja del árbol digital de letras desde el menú de residuos. */
function abrirArbolDigital() {
    document.getElementById('arbLetra').value = '';
    document.getElementById('arbMensaje').textContent =
        'Digite una letra A-Z para insertarla, buscarla o eliminarla.';
    document.getElementById('arbMensaje').classList.remove('error', 'exito');
    document.getElementById('arbEstadoEstructura').textContent = '';
    document.getElementById('arbEstadoAnimacion').textContent = '';
    document.getElementById('arbVisualArbol').innerHTML = '';
    document.getElementById('arbListaPasos').innerHTML = '';
    document.getElementById('arbZoomEtiqueta').textContent = 'Encajar';
    arbZoomAuto = true;
    arbEscala = 1;

    navegarA('vista-arboldigital',
        ['Algoritmos de búsqueda', 'Búsquedas internas',
            'Búsquedas por residuos', 'Árbol de búsqueda digital']);
    arbRecargarEstado().catch((error) => {
        arbMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    });
}

/** Muestra un aviso en la hoja del árbol de letras. */
function arbMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('arbMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

/** Bloquea o habilita los botones del árbol de letras durante la animación. */
function arbBloquearBotones(bloquear) {
    ['arbBtnInsertar', 'arbBtnBuscar', 'arbBtnEliminar', 'arbBtnReiniciar'
    ].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Agrega una línea al registro de proceso del árbol de letras. */
function arbAnadirLog(texto, esError) {
    const contenedor = document.getElementById('arbListaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/**
 * Lista los pasos de una inserción/eliminación de forma estática (sin
 * animación) en el panel de proceso del árbol de letras.
 */
function arbLogEstatico(pasos) {
    const contenedor = document.getElementById('arbListaPasos');
    contenedor.innerHTML = '';
    (pasos || []).forEach((paso) => {
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        contenedor.appendChild(div);
    });
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Actualiza el aviso de estado del árbol de letras. */
function arbPintarAviso() {
    const aviso = document.getElementById('arbEstadoEstructura');
    const cantidad = arbEstado.estructura.cantidad || 0;
    aviso.textContent = cantidad === 0
        ? 'El árbol está vacío: la primera letra digitada será la raíz.'
        : 'Letras colocadas: ' + cantidad + ' de 26.';
    aviso.classList.remove('error', 'exito');
}

/**
 * Dibuja el árbol digital de letras COMO UN GRAFO dentro de un marco con
 * zoom: cada nodo muestra su letra, posición y binario; los hijos quedan a
 * la izquierda (bit 0) y a la derecha (bit 1) de su padre unidos por una
 * LÍNEA. Si el árbol es más grande que el marco, se ENCAJA (reduce) para
 * verlo completo; si el usuario lo acerca, el marco permite desplazarse.
 *
 * El trazado usa un recorrido inorden para las columnas x y la profundidad
 * para la fila y; luego TODO el grafo se escala con un transform CSS para
 * que las líneas y los nodos crezcan/encogan juntos.
 */
function arbDibujar() {
    const visual = document.getElementById('arbVisualArbol');
    visual.innerHTML = '';
    const marco = document.getElementById('arbMarcoArbol');
    const raiz = arbEstado.estructura.raiz;
    if (!raiz) {
        visual.textContent = '(árbol sin nodos: inserte la primera letra)';
        document.getElementById('arbZoomEtiqueta').textContent = 'Encajar';
        return;
    }

    const AN = 110; // ancho del nodo
    const X_PASO = 150; // separación horizontal entre columnas
    const Y_PASO = 120; // separación vertical entre profundidades
    const PAD = 55;
    const altoNodo = 66;

    // 1) Calcular la posición de cada nodo: x = índice inorden, y = profundidad.
    const posiciones = [];
    let contadorX = 0;
    let maxProfundidad = 0;
    (function recorrer(nodo, profundidad) {
        if (!nodo) {
            return;
        }
        if (nodo.izq) {
            recorrer(nodo.izq, profundidad + 1);
        }
        posiciones.push({ nodo, x: contadorX, y: profundidad });
        contadorX++;
        maxProfundidad = Math.max(maxProfundidad, profundidad);
        if (nodo.der) {
            recorrer(nodo.der, profundidad + 1);
        }
    })(raiz, 0);

    const ancho = PAD * 2 + (contadorX - 1) * X_PASO + AN;
    const alto = PAD * 2 + maxProfundidad * Y_PASO + altoNodo;

    // 2) Escala vigente: "Encajar" reduce para que quepa; manual respeta.
    const escala = arbObtenerEscala(marco, ancho, alto);
    arbActualizarControlZoom(escala);

    const grafo = document.createElement('div');
    grafo.className = 'arbol-grafo';
    grafo.style.width = ancho + 'px';
    grafo.style.height = alto + 'px';

    // 3) SVG con las aristas (detrás de los nodos).
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arbol-lineas');
    svg.setAttribute('width', ancho);
    svg.setAttribute('height', alto);

    const porNodo = new Map();
    posiciones.forEach((pos) => porNodo.set(pos.nodo, pos));

    const centroX = (pos) => PAD + pos.x * X_PASO + AN / 2;
    const centroY = (pos) => PAD + pos.y * Y_PASO + altoNodo / 2;

    posiciones.forEach((pos) => {
        [['izq', '0'], ['der', '1']].forEach((par) => {
            const campo = par[0];
            const bit = par[1];
            const hijo = pos.nodo[campo];
            const posHijo = porNodo.get(hijo);
            if (!posHijo) {
                return;
            }
            const x1 = centroX(pos);
            const y1 = centroY(pos);
            const x2 = centroX(posHijo);
            const y2 = centroY(posHijo);

            const linea = document.createElementNS(
                'http://www.w3.org/2000/svg', 'line');
            linea.setAttribute('class', 'arbol-lado '
                + (bit === '0' ? 'lado0' : 'lado1'));
            linea.setAttribute('x1', x1);
            linea.setAttribute('y1', y1);
            linea.setAttribute('x2', x2);
            linea.setAttribute('y2', y2);
            svg.appendChild(linea);

            const etiqueta = document.createElementNS(
                'http://www.w3.org/2000/svg', 'text');
            etiqueta.setAttribute('class', 'arbol-bit '
                + (bit === '0' ? 'bit0' : 'bit1'));
            etiqueta.setAttribute('x', (x1 + x2) / 2);
            etiqueta.setAttribute('y', (y1 + y2) / 2 - 5);
            etiqueta.textContent = bit;
            svg.appendChild(etiqueta);
        });
    });

    grafo.appendChild(svg);

    // 4) Nodos posicionados sobre sus coordenadas.
    posiciones.forEach((pos) => {
        const nodoDom = arbConstruirNodo(pos.nodo);
        nodoDom.style.left = (PAD + pos.x * X_PASO) + 'px';
        nodoDom.style.top = (PAD + pos.y * Y_PASO) + 'px';
        grafo.appendChild(nodoDom);
    });

    // 5) Envoltorio de zoom: escala el grafo y centra si sobra espacio.
    const zoom = document.createElement('div');
    zoom.className = 'arbol-zoom';
    zoom.style.width = Math.round(ancho * escala) + 'px';
    zoom.style.height = Math.round(alto * escala) + 'px';
    zoom.style.transform = 'scale(' + escala + ')';

    const anchoMarco = Math.max(marco.clientWidth || 600, 100);
    const altoMarco = Math.max(marco.clientHeight || 500, 100);
    const sobraX = Math.max(0, Math.round((anchoMarco - ancho * escala) / 2));
    const sobraY = Math.max(0, Math.round((altoMarco - alto * escala) / 2));
    zoom.style.marginLeft = sobraX + 'px';
    zoom.style.marginTop = sobraY + 'px';

    zoom.appendChild(grafo);
    visual.appendChild(zoom);
}

/**
 * Devuelve la escala de dibujo: en modo "Encajar" calcula la que permite
 * ver el árbol completo dentro del marco; en modo manual devuelve la que el
 * usuario fijó (siempre recortada a los límites permitidos).
 */
function arbObtenerEscala(marco, ancho, alto) {
    let escala;
    if (arbZoomAuto) {
        const anchoMarco = Math.max(marco.clientWidth || 600, 100) - 28;
        const altoMarco = Math.max(marco.clientHeight || 500, 100) - 28;
        escala = Math.min(anchoMarco / ancho, altoMarco / alto, 1.25);
    } else {
        escala = arbEscala;
    }
    escala = Math.max(ARB_ESCALA_MIN,
        Math.min(ARB_ESCALA_MAX, escala));
    arbEscala = escala;
    return escala;
}

/** Muestra el porcentaje de zoom vigente en el control. */
function arbActualizarControlZoom(escala) {
    const etiqueta = document.getElementById('arbZoomEtiqueta');
    if (etiqueta) {
        etiqueta.textContent = Math.round(escala * 100) + ' %';
    }
}

/** Aleja el árbol un 20 % y sale del modo "Encajar". */
function arbZoomMenos() {
    arbZoomAuto = false;
    arbEscala = Math.max(ARB_ESCALA_MIN,
        Math.round(arbEscala * 0.8 * 100) / 100);
    arbDibujar();
}

/** Acerca el árbol un 25 % y sale del modo "Encajar". */
function arbZoomMas() {
    arbZoomAuto = false;
    arbEscala = Math.min(ARB_ESCALA_MAX,
        Math.round(arbEscala * 1.25 * 100) / 100);
    arbDibujar();
}

/** Vuelve al modo "Encajar": el árbol siempre cabe completo en el marco. */
function arbZoomEncajar() {
    arbZoomAuto = true;
    arbDibujar();
}

/** Construye el nodo visible del árbol de letras (sin layout). */
function arbConstruirNodo(nodo) {
    const caja = document.createElement('div');
    caja.className = 'nodoletras ' + (nodo.vacio ? 'vacio' : '');
    caja.dataset.letra = nodo.vacio ? '' : nodo.letra;
    caja.innerHTML = '<span class="letragrande">'
        + (nodo.vacio ? '&mdash;' : escapeHtml(nodo.letra)) + '</span>'
        + (nodo.vacio ? '' : '<br><span class="infodig">pos '
            + nodo.posicion + ' · bin ' + escapeHtml(nodo.binario) + '</span>');
    return caja;
}

/** Localiza el nodo visible del árbol de letras por su letra. */
function arbUbicarNodo(letra) {
    return document.querySelector(
        '#arbVisualArbol .nodoletras[data-letra="' + letra + '"]');
}

/**
 * Reproduce la búsqueda de una letra animada: ilumina cada nodo visitado y
 * registra el detalle en el panel derecho.
 */
async function arbAnimarBusqueda(pasos, encontrada, letra) {
    const pasosLog = document.getElementById('arbListaPasos');
    pasosLog.innerHTML = '';

    let previo = null;
    for (const paso of pasos) {
        if (previo) {
            previo.classList.remove('comparando');
            previo.classList.add('barrido');
        }
        document.getElementById('arbEstadoAnimacion').textContent =
            'Paso ' + paso.numero + ': ' + paso.descripcion;
        const nodo = paso.letra ? arbUbicarNodo(paso.letra) : null;
        if (nodo) {
            nodo.classList.add('comparando');
            nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previo = nodo;
        } else {
            previo = null;
        }
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        pasosLog.appendChild(div);
        pasosLog.scrollTop = pasosLog.scrollHeight;
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    if (previo) {
        previo.classList.remove('comparando');
    }

    if (encontrada) {
        const hallado = arbUbicarNodo(letra);
        if (hallado) {
            hallado.classList.remove('comparando', 'barrido');
            hallado.classList.add('hallado');
            hallado.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            setTimeout(() => hallado.classList.remove('hallado'), 2200);
        }
    }
    document.getElementById('arbEstadoAnimacion').textContent = '';
}

/** Resalta brevemente el nodo que acaba de insertarse o eliminarse. */
function arbResaltar(letra) {
    const nodo = arbUbicarNodo(letra) || document
        .querySelector('#arbVisualArbol .nodoletras.vacio');
    if (!nodo) {
        return;
    }
    nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    nodo.classList.add('insertando');
    setTimeout(() => nodo.classList.remove('insertando'), 1200);
}

/** Operación genérica del árbol de letras (insertar/buscar/eliminar). */
async function arbOperar(operacion) {
    if (arbAnimando) {
        return;
    }
    const valor = document.getElementById('arbLetra').value.trim();
    if (!/^[a-zA-Z]$/.test(valor)) {
        arbMostrarMensaje('Digite una sola letra A-Z.', true);
        return;
    }
    const letra = valor.toUpperCase();

    arbAnimando = true;
    arbBloquearBotones(true);
    try {
        const ruta = '/api/letras/' + operacion + '?letra=' + letra;
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            await arbRecargarEstado();
            await arbAnimarBusqueda(resultado.pasos || [], resultado.encontrada, letra);
            arbAnadirLog(resultado.mensaje, !resultado.encontrada);
            arbMostrarMensaje(resultado.mensaje, !resultado.encontrada);
        } else {
            document.getElementById('arbListaPasos').innerHTML = '';
            if (!resultado.ok) {
                arbAnadirLog(resultado.mensaje, true);
                arbMostrarMensaje(resultado.mensaje, true);
                return;
            }
            await arbRecargarEstado();
            arbLogEstatico(resultado.pasos);
            arbResaltar(letra);
            arbAnadirLog(resultado.mensaje, false);
            arbMostrarMensaje(resultado.mensaje, false);
        }
    } catch (error) {
        arbMostrarMensaje('Error conectando con el servidor: ' + error.message, true);
    } finally {
        arbAnimando = false;
        arbBloquearBotones(false);
    }
}

/** Limpia el árbol de letras y deja la hoja operativa de nuevo. */
async function arbReiniciar() {
    if (arbAnimando) {
        return;
    }
    arbAnimando = true;
    arbBloquearBotones(true);
    try {
        const resultado = await llamarApi('/api/letras/reiniciar');
        await arbRecargarEstado();
        document.getElementById('arbLetra').value = '';
        document.getElementById('arbListaPasos').innerHTML = '';
        document.getElementById('arbEstadoAnimacion').textContent = '';
        arbMostrarMensaje(resultado.mensaje, false);
    } catch (error) {
        arbMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        arbAnimando = false;
        arbBloquearBotones(false);
    }
}

// --- Eventos del árbol digital de letras ---
document.getElementById('btnVerArbolDigitalLetras').addEventListener('click', abrirArbolDigital);
document.getElementById('arbBtnInsertar').addEventListener('click', () => arbOperar('insertar'));
document.getElementById('arbBtnBuscar').addEventListener('click', () => arbOperar('buscar'));
document.getElementById('arbBtnEliminar').addEventListener('click', () => arbOperar('eliminar'));
document.getElementById('arbBtnReiniciar').addEventListener('click', arbReiniciar);
document.getElementById('arbLetra').addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
        arbOperar('insertar');
    }
});
document.getElementById('arbLetra').addEventListener('input', (evento) => {
    evento.target.value = evento.target.value
        .replace(/[^a-zA-Z]/g, '').slice(0, 1).toUpperCase();
});

// --- Zoom del árbol digital de letras ---
document.getElementById('arbZoomMenos').addEventListener('click', arbZoomMenos);
document.getElementById('arbZoomMas').addEventListener('click', arbZoomMas);
document.getElementById('arbZoomEncajar').addEventListener('click', arbZoomEncajar);
const arbMarco = document.getElementById('arbMarcoArbol');
arbMarco.addEventListener('wheel', (evento) => {
    if (!evento.ctrlKey) {
        return;
    }
    evento.preventDefault();
    arbZoomAuto = false;
    if (evento.deltaY < 0) {
        arbEscala = Math.min(ARB_ESCALA_MAX,
            Math.round(arbEscala * 1.15 * 100) / 100);
    } else {
        arbEscala = Math.max(ARB_ESCALA_MIN,
            Math.round(arbEscala * 0.87 * 100) / 100);
    }
    arbDibujar();
}, { passive: false });
arbMarco.addEventListener('dblclick', () => {
    arbZoomEncajar();
});

/* ======================================================================
 * ÁRBOL DE BÚSQUEDA POR RESIDUOS DE LETRAS (raíz vacía + nodos de enlace)
 * ======================================================================
 * Mismo motor de dibujo/animación que el árbol de letras, pero con su
 * propia estructura (raíz SIEMPRE vacía) y nodos de ENLACE por colisión.
 */

let resEstado = { seleccionHecha: false, estructura: {} };

/** true mientras una animación del árbol de residuos de letras está en curso. */
let resAnimando = false;

/** Límites del zoom manual del árbol de residuos de letras. */
const RES_ESCALA_MIN = 0.05;
const RES_ESCALA_MAX = 3;

/** true mientras el zoom queda en modo "Encajar" (auto-ajuste al espacio). */
let resZoomAuto = true;

/** Factor de zoom manual vigente (usado si resZoomAuto es false). */
let resEscala = 1;

/** Recarga el estado del árbol de residuos de letras desde el servidor. */
async function resRecargarEstado() {
    resEstado = await llamarApi('/api/residuos/estado');
    resPintarAviso();
    resActualizarResumen();
    resDibujar();
    return resEstado;
}

/** Lista las letras insertadas (recorrido en orden) en la tarjeta izquierda. */
function resActualizarResumen() {
    const zona = document.getElementById('resResumenLetras');
    if (!zona) {
        return;
    }
    const letras = [];
    (function recorrer(nodo) {
        if (!nodo) {
            return;
        }
        if (nodo.izq) {
            recorrer(nodo.izq);
        }
        if (nodo.letra) {
            letras.push(nodo.letra);
        }
        if (nodo.der) {
            recorrer(nodo.der);
        }
    })(resEstado && resEstado.estructura ? resEstado.estructura.raiz : null);
    zona.innerHTML = '';
    if (!letras.length) {
        zona.textContent = '(vacío)';
        return;
    }
    letras.forEach((letra) => {
        const chip = document.createElement('span');
        chip.className = 'chip-letra';
        chip.textContent = letra;
        zona.appendChild(chip);
    });
}

/** Abre la hoja de búsqueda por residuos de letras desde el menú. */
function abrirResiduosLetras() {
    document.getElementById('resLetra').value = '';
    document.getElementById('resMensaje').textContent =
        'Digite una letra A-Z para insertarla, buscarla o eliminarla (la '
        + 'raíz siempre está vacía; las colisiones generan enlaces).';
    document.getElementById('resMensaje').classList.remove('error', 'exito');
    document.getElementById('resEstadoEstructura').textContent = '';
    document.getElementById('resEstadoAnimacion').textContent = '';
    document.getElementById('resVisualArbol').innerHTML = '';
    document.getElementById('resListaPasos').innerHTML = '';
    document.getElementById('resZoomEtiqueta').textContent = 'Encajar';
    resZoomAuto = true;
    resEscala = 1;

    navegarA('vista-residuoletras',
        ['Algoritmos de búsqueda', 'Búsquedas internas',
            'Búsquedas por residuos', 'Búsqueda por residuos (letras)']);
    resRecargarEstado().catch((error) => {
        resMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    });
}

/** Muestra un aviso en la hoja de residuos de letras. */
function resMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('resMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

/** Bloquea o habilita los botones de residuos de letras durante la animación. */
function resBloquearBotones(bloquear) {
    ['resBtnInsertar', 'resBtnBuscar', 'resBtnEliminar', 'resBtnReiniciar'
    ].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Agrega una línea al registro de proceso de residuos de letras. */
function resAnadirLog(texto, esError) {
    const contenedor = document.getElementById('resListaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/**
 * Lista los pasos de una inserción/eliminación de forma estática (sin
 * animación) en el panel de proceso de residuos de letras.
 */
function resLogEstatico(pasos) {
    const contenedor = document.getElementById('resListaPasos');
    contenedor.innerHTML = '';
    (pasos || []).forEach((paso) => {
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        contenedor.appendChild(div);
    });
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Actualiza el aviso de estado de residuos de letras. */
function resPintarAviso() {
    const aviso = document.getElementById('resEstadoEstructura');
    const cantidad = resEstado.estructura.cantidad || 0;
    aviso.textContent = cantidad === 0
        ? 'El árbol está vacío: la RAÍZ es siempre un nodo vacío (enlace '
            + 'permanente) y ninguna letra se ubica en ella.'
        : 'Letras colocadas: ' + cantidad + ' de 26.';
    aviso.classList.remove('error', 'exito');
}

/**
 * Dibuja el árbol de residuos de letras COMO UN GRAFO (mismo motor que el
 * árbol de letras). Cada nodo muestra su letra/posición/binario; los nodos
 * VACÍOS normales usan estilo punteado y los nodos de ENLACE (bloqueados)
 * usan un estilo punteado anaranjado distinto. La raíz se dibuja siempre.
 */
function resDibujar() {
    const visual = document.getElementById('resVisualArbol');
    visual.innerHTML = '';
    const marco = document.getElementById('resMarcoArbol');
    const raiz = resEstado.estructura.raiz;
    if (!raiz) {
        visual.textContent = '(árbol sin nodos: inserte la primera letra)';
        document.getElementById('resZoomEtiqueta').textContent = 'Encajar';
        return;
    }

    const AN = 110;
    const X_PASO = 150;
    const Y_PASO = 120;
    const PAD = 55;
    const altoNodo = 66;

    const posiciones = [];
    let contadorX = 0;
    let maxProfundidad = 0;
    (function recorrer(nodo, profundidad) {
        if (!nodo) {
            return;
        }
        if (nodo.izq) {
            recorrer(nodo.izq, profundidad + 1);
        }
        posiciones.push({ nodo, x: contadorX, y: profundidad });
        contadorX++;
        maxProfundidad = Math.max(maxProfundidad, profundidad);
        if (nodo.der) {
            recorrer(nodo.der, profundidad + 1);
        }
    })(raiz, 0);

    const ancho = PAD * 2 + (contadorX - 1) * X_PASO + AN;
    const alto = PAD * 2 + maxProfundidad * Y_PASO + altoNodo;

    const escala = resObtenerEscala(marco, ancho, alto);
    resActualizarControlZoom(escala);

    const grafo = document.createElement('div');
    grafo.className = 'arbol-grafo';
    grafo.style.width = ancho + 'px';
    grafo.style.height = alto + 'px';

    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arbol-lineas');
    svg.setAttribute('width', ancho);
    svg.setAttribute('height', alto);

    const porNodo = new Map();
    posiciones.forEach((pos) => porNodo.set(pos.nodo, pos));

    const centroX = (pos) => PAD + pos.x * X_PASO + AN / 2;
    const centroY = (pos) => PAD + pos.y * Y_PASO + altoNodo / 2;

    posiciones.forEach((pos) => {
        [['izq', '0'], ['der', '1']].forEach((par) => {
            const campo = par[0];
            const bit = par[1];
            const hijo = pos.nodo[campo];
            const posHijo = porNodo.get(hijo);
            if (!posHijo) {
                return;
            }
            const x1 = centroX(pos);
            const y1 = centroY(pos);
            const x2 = centroX(posHijo);
            const y2 = centroY(posHijo);

            const linea = document.createElementNS(
                'http://www.w3.org/2000/svg', 'line');
            linea.setAttribute('class', 'arbol-lado '
                + (bit === '0' ? 'lado0' : 'lado1'));
            linea.setAttribute('x1', x1);
            linea.setAttribute('y1', y1);
            linea.setAttribute('x2', x2);
            linea.setAttribute('y2', y2);
            svg.appendChild(linea);

            const etiqueta = document.createElementNS(
                'http://www.w3.org/2000/svg', 'text');
            etiqueta.setAttribute('class', 'arbol-bit '
                + (bit === '0' ? 'bit0' : 'bit1'));
            etiqueta.setAttribute('x', (x1 + x2) / 2);
            etiqueta.setAttribute('y', (y1 + y2) / 2 - 5);
            etiqueta.textContent = bit;
            svg.appendChild(etiqueta);
        });
    });

    grafo.appendChild(svg);

    posiciones.forEach((pos) => {
        const nodoDom = resConstruirNodo(pos.nodo);
        nodoDom.style.left = (PAD + pos.x * X_PASO) + 'px';
        nodoDom.style.top = (PAD + pos.y * Y_PASO) + 'px';
        grafo.appendChild(nodoDom);
    });

    const zoom = document.createElement('div');
    zoom.className = 'arbol-zoom';
    zoom.style.width = Math.round(ancho * escala) + 'px';
    zoom.style.height = Math.round(alto * escala) + 'px';
    zoom.style.transform = 'scale(' + escala + ')';

    const anchoMarco = Math.max(marco.clientWidth || 600, 100);
    const altoMarco = Math.max(marco.clientHeight || 500, 100);
    const sobraX = Math.max(0, Math.round((anchoMarco - ancho * escala) / 2));
    const sobraY = Math.max(0, Math.round((altoMarco - alto * escala) / 2));
    zoom.style.marginLeft = sobraX + 'px';
    zoom.style.marginTop = sobraY + 'px';

    zoom.appendChild(grafo);
    visual.appendChild(zoom);
}

/** Devuelve la escala de dibujo de residuos de letras. */
function resObtenerEscala(marco, ancho, alto) {
    let escala;
    if (resZoomAuto) {
        const anchoMarco = Math.max(marco.clientWidth || 600, 100) - 28;
        const altoMarco = Math.max(marco.clientHeight || 500, 100) - 28;
        escala = Math.min(anchoMarco / ancho, altoMarco / alto, 1.25);
    } else {
        escala = resEscala;
    }
    escala = Math.max(RES_ESCALA_MIN,
        Math.min(RES_ESCALA_MAX, escala));
    resEscala = escala;
    return escala;
}

/** Muestra el porcentaje de zoom vigente en el control. */
function resActualizarControlZoom(escala) {
    const etiqueta = document.getElementById('resZoomEtiqueta');
    if (etiqueta) {
        etiqueta.textContent = Math.round(escala * 100) + ' %';
    }
}

/** Aleja el árbol de residuos un 20 % y sale del modo "Encajar". */
function resZoomMenos() {
    resZoomAuto = false;
    resEscala = Math.max(RES_ESCALA_MIN,
        Math.round(resEscala * 0.8 * 100) / 100);
    resDibujar();
}

/** Acerca el árbol de residuos un 25 % y sale del modo "Encajar". */
function resZoomMas() {
    resZoomAuto = false;
    resEscala = Math.min(RES_ESCALA_MAX,
        Math.round(resEscala * 1.25 * 100) / 100);
    resDibujar();
}

/** Vuelve al modo "Encajar" en residuos de letras. */
function resZoomEncajar() {
    resZoomAuto = true;
    resDibujar();
}

/** Construye el nodo visible de residuos de letras (sin layout). */
function resConstruirNodo(nodo) {
    const caja = document.createElement('div');
    let clase = 'nodoletras ';
    if (nodo.enlace) {
        clase += 'enlace';
    } else if (nodo.vacio) {
        clase += 'vacio';
    }
    caja.className = clase;
    caja.dataset.letra = nodo.vacio || nodo.enlace ? '' : nodo.letra;
    const marca = nodo.enlace ? '&bull;&bull;&bull;' : '&mdash;';
    caja.innerHTML = '<span class="letragrande">'
        + (nodo.vacio || nodo.enlace ? marca : escapeHtml(nodo.letra))
        + '</span>'
        + ((nodo.vacio || nodo.enlace) ? '' : '<br><span class="infodig">pos '
            + nodo.posicion + ' · bin ' + escapeHtml(nodo.binario) + '</span>');
    return caja;
}

/** Localiza el nodo visible de residuos de letras por su letra. */
function resUbicarNodo(letra) {
    return document.querySelector(
        '#resVisualArbol .nodoletras[data-letra="' + letra + '"]');
}

/**
 * Reproduce la búsqueda de una letra animada (mismo motor que el árbol
 * de letras) en el árbol de residuos.
 */
async function resAnimarBusqueda(pasos, encontrada, letra) {
    const pasosLog = document.getElementById('resListaPasos');
    pasosLog.innerHTML = '';

    let previo = null;
    for (const paso of pasos) {
        if (previo) {
            previo.classList.remove('comparando');
            previo.classList.add('barrido');
        }
        document.getElementById('resEstadoAnimacion').textContent =
            'Paso ' + paso.numero + ': ' + paso.descripcion;
        const nodo = paso.letra ? resUbicarNodo(paso.letra) : null;
        if (nodo) {
            nodo.classList.add('comparando');
            nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previo = nodo;
        } else {
            previo = null;
        }
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        pasosLog.appendChild(div);
        pasosLog.scrollTop = pasosLog.scrollHeight;
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    if (previo) {
        previo.classList.remove('comparando');
    }

    if (encontrada) {
        const hallado = resUbicarNodo(letra);
        if (hallado) {
            hallado.classList.remove('comparando', 'barrido');
            hallado.classList.add('hallado');
            hallado.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            setTimeout(() => hallado.classList.remove('hallado'), 2200);
        }
    }
    document.getElementById('resEstadoAnimacion').textContent = '';
}

/** Resalta brevemente el nodo que acaba de insertarse o eliminarse. */
function resResaltar(letra) {
    const nodo = resUbicarNodo(letra)
        || document.querySelector('#resVisualArbol .nodoletras.vacio');
    if (!nodo) {
        return;
    }
    nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    nodo.classList.add('insertando');
    setTimeout(() => nodo.classList.remove('insertando'), 1200);
}

/** Operación genérica de residuos de letras (insertar/buscar/eliminar). */
async function resOperar(operacion) {
    if (resAnimando) {
        return;
    }
    const valor = document.getElementById('resLetra').value.trim();
    if (!/^[a-zA-Z]$/.test(valor)) {
        resMostrarMensaje('Digite una sola letra A-Z.', true);
        return;
    }
    const letra = valor.toUpperCase();

    resAnimando = true;
    resBloquearBotones(true);
    try {
        const ruta = '/api/residuos/' + operacion + '?letra=' + letra;
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            await resRecargarEstado();
            await resAnimarBusqueda(resultado.pasos || [], resultado.encontrada, letra);
            resAnadirLog(resultado.mensaje, !resultado.encontrada);
            resMostrarMensaje(resultado.mensaje, !resultado.encontrada);
        } else {
            document.getElementById('resListaPasos').innerHTML = '';
            if (!resultado.ok) {
                resAnadirLog(resultado.mensaje, true);
                resMostrarMensaje(resultado.mensaje, true);
                return;
            }
            await resRecargarEstado();
            resLogEstatico(resultado.pasos);
            resResaltar(letra);
            resAnadirLog(resultado.mensaje, false);
            resMostrarMensaje(resultado.mensaje, false);
        }
    } catch (error) {
        resMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    } finally {
        resAnimando = false;
        resBloquearBotones(false);
    }
}

/** Limpia el árbol de residuos de letras y deja la hoja operativa. */
async function resReiniciar() {
    if (resAnimando) {
        return;
    }
    resAnimando = true;
    resBloquearBotones(true);
    try {
        const resultado = await llamarApi('/api/residuos/reiniciar');
        await resRecargarEstado();
        document.getElementById('resLetra').value = '';
        document.getElementById('resListaPasos').innerHTML = '';
        document.getElementById('resEstadoAnimacion').textContent = '';
        resMostrarMensaje(resultado.mensaje, false);
    } catch (error) {
        resMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        resAnimando = false;
        resBloquearBotones(false);
    }
}

// --- Eventos de residuos de letras ---
document.getElementById('btnVerResiduosLetras').addEventListener('click', () =>
    abrirResiduosLetras());
document.getElementById('resBtnInsertar').addEventListener('click', () => resOperar('insertar'));
document.getElementById('resBtnBuscar').addEventListener('click', () => resOperar('buscar'));
document.getElementById('resBtnEliminar').addEventListener('click', () => resOperar('eliminar'));
document.getElementById('resBtnReiniciar').addEventListener('click', resReiniciar);
document.getElementById('resLetra').addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
        resOperar('insertar');
    }
});
document.getElementById('resLetra').addEventListener('input', (evento) => {
    evento.target.value = evento.target.value
        .replace(/[^a-zA-Z]/g, '').slice(0, 1).toUpperCase();
});

// --- Zoom de residuos de letras ---
document.getElementById('resZoomMenos').addEventListener('click', resZoomMenos);
document.getElementById('resZoomMas').addEventListener('click', resZoomMas);
document.getElementById('resZoomEncajar').addEventListener('click', resZoomEncajar);
const resMarco = document.getElementById('resMarcoArbol');
resMarco.addEventListener('wheel', (evento) => {
    if (!evento.ctrlKey) {
        return;
    }
    evento.preventDefault();
    resZoomAuto = false;
    if (evento.deltaY < 0) {
        resEscala = Math.min(RES_ESCALA_MAX,
            Math.round(resEscala * 1.15 * 100) / 100);
    } else {
        resEscala = Math.max(RES_ESCALA_MIN,
            Math.round(resEscala * 0.87 * 100) / 100);
    }
    resDibujar();
}, { passive: false });
resMarco.addEventListener('dblclick', () => {
    resZoomEncajar();
});

/* ======================================================================
 * ÁRBOL DE BÚSQUEDA POR RESIDUOS MÚLTIPLES
 * (raíz vacía + esqueleto fijo de enlaces 4→4→2 + letras)
 * ======================================================================
 */

let mulEstado = { seleccionHecha: false, estructura: {} };

/** true mientras una animación del árbol de residuos múltiples está en curso. */
let mulAnimando = false;

/** Límites del zoom manual del árbol de residuos múltiples. */
const MUL_ESCALA_MIN = 0.05;
const MUL_ESCALA_MAX = 3;

/** true mientras el zoom queda en modo "Encajar". */
let mulZoomAuto = true;

/** Factor de zoom manual vigente (usado si mulZoomAuto es false). */
let mulEscala = 1;

/** Recarga el estado del árbol de residuos múltiples desde el servidor. */
async function mulRecargarEstado() {
    mulEstado = await llamarApi('/api/multiples/estado');
    mulPintarAviso();
    mulActualizarResumen();
    mulDibujar();
    return mulEstado;
}

/** Lista las letras insertadas (recorrido en orden) en la tarjeta izquierda. */
function mulActualizarResumen() {
    const zona = document.getElementById('mulResumenLetras');
    if (!zona) {
        return;
    }
    const letras = [];
    (function recorrer(nodo) {
        if (!nodo) {
            return;
        }
        (nodo.hijos || []).forEach((h) => recorrer(h));
        if (nodo.letra) {
            letras.push(nodo.letra);
        }
    })(mulEstado && mulEstado.estructura ? mulEstado.estructura.raiz : null);
    zona.innerHTML = '';
    if (!letras.length) {
        zona.textContent = '(vacío)';
        return;
    }
    letras.forEach((letra) => {
        const chip = document.createElement('span');
        chip.className = 'chip-letra';
        chip.textContent = letra;
        zona.appendChild(chip);
    });
}

/** Abre la hoja de residuos múltiples desde el menú de residuos. */
function abrirResiduosMultiples() {
    document.getElementById('mulLetra').value = '';
    document.getElementById('mulMensaje').textContent =
        'Digite una letra A-Z para insertarla, buscarla o eliminarla.';
    document.getElementById('mulMensaje').classList.remove('error', 'exito');
    document.getElementById('mulEstadoEstructura').textContent = '';
    document.getElementById('mulEstadoAnimacion').textContent = '';
    document.getElementById('mulVisualArbol').innerHTML = '';
    document.getElementById('mulListaPasos').innerHTML = '';
    document.getElementById('mulZoomEtiqueta').textContent = 'Encajar';
    mulZoomAuto = true;
    mulEscala = 1;

    navegarA('vista-residuomultiples',
        ['Algoritmos de búsqueda', 'Búsquedas internas',
            'Búsquedas por residuos', 'Árbol de búsqueda por residuos múltiples']);
    mulRecargarEstado().catch((error) => {
        mulMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    });
}

/** Muestra un aviso en la hoja de residuos múltiples. */
function mulMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('mulMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

/** Bloquea o habilita los botones de residuos múltiples durante la operación. */
function mulBloquearBotones(bloquear) {
    ['mulBtnInsertar', 'mulBtnBuscar', 'mulBtnEliminar', 'mulBtnReiniciar'
    ].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Agrega una línea al registro de proceso de residuos múltiples. */
function mulAnadirLog(texto, esError) {
    const contenedor = document.getElementById('mulListaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Lista los pasos de forma estática (sin animación) en residuos múltiples. */
function mulLogEstatico(pasos) {
    const contenedor = document.getElementById('mulListaPasos');
    contenedor.innerHTML = '';
    (pasos || []).forEach((paso) => {
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        contenedor.appendChild(div);
    });
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Actualiza el aviso de estado de residuos múltiples. */
function mulPintarAviso() {
    const aviso = document.getElementById('mulEstadoEstructura');
    const cantidad = mulEstado.estructura.cantidad || 0;
    aviso.textContent = cantidad === 0
        ? 'El árbol está vacío: la RAÍZ y el esqueleto de enlaces ya están '
            + 'creados; solo falta insertar letras.'
        : 'Letras colocadas: ' + cantidad + ' de 26.';
    aviso.classList.remove('error', 'exito');
}

/**
 * Dibuja el árbol de residuos múltiples COMO UN GRAFO. Cada nodo puede tener
 * 4 o 2 hijos (o ser hoja con letra). El trazado hace un recorrido que asigna
 * x por hoja (las hojas reparten el ancho) y coloca cada nodo interno en el
 * punto medio de sus hijos; la profundidad da la fila y. Las aristas se
 * etiquetan con el enlace del hijo (00, 01, 10, 11, 0 o 1).
 */
function mulDibujar() {
    const visual = document.getElementById('mulVisualArbol');
    visual.innerHTML = '';
    const marco = document.getElementById('mulMarcoArbol');
    const raiz = mulEstado.estructura.raiz;
    if (!raiz) {
        visual.textContent = '(árbol sin nodos)';
        document.getElementById('mulZoomEtiqueta').textContent = 'Encajar';
        return;
    }

    const AN = 78; // ancho del nodo
    const X_PASO = 118; // separación horizontal entre columnas de hojas
    const Y_PASO = 132; // separación vertical entre profundidades
    const PAD = 40;
    const altoNodo = 64;

    // 1) Asignar posiciones: x = punto medio de los hijos (hojas reparten X).
    // El nivel 3 (nodos 0/1) SOLO se dibuja cuando tiene letra; los nodos sin
    // descendencia visible (o hojas) se tratan como hojas del trazado.
    const posMap = new Map();
    let xLeaves = 0;
    let maxProf = 0;
    (function recorrer(nodo, prof, ruta) {
        // Nivel 3: hoja que se muestra únicamente si guarda una letra.
        if (nodo.nivel === 3) {
            if (!nodo.letra) {
                return null;
            }
            posMap.set(nodo, { x: xLeaves, y: prof, ruta: ruta });
            xLeaves++;
            maxProf = Math.max(maxProf, prof);
            return { left: xLeaves - 1, right: xLeaves - 1 };
        }
        let left = Infinity;
        let right = -Infinity;
        let tieneHijos = false;
        (nodo.hijos || []).forEach((hijo) => {
            if (!hijo) {
                return;
            }
            const span = recorrer(hijo, prof + 1,
                ruta + (hijo.etiqueta || ''));
            if (span) {
                left = Math.min(left, span.left);
                right = Math.max(right, span.right);
                tieneHijos = true;
            }
        });
        if (!tieneHijos) {
            // Sin descendencia visible: se traza como hoja propia.
            posMap.set(nodo, { x: xLeaves, y: prof, ruta: ruta });
            xLeaves++;
            maxProf = Math.max(maxProf, prof);
            return { left: xLeaves - 1, right: xLeaves - 1 };
        }
        const x = (left + right) / 2;
        posMap.set(nodo, { x: x, y: prof, ruta: ruta });
        maxProf = Math.max(maxProf, prof);
        return { left: left, right: right };
    })(raiz, 0, '');

    const ancho = PAD * 2 + (xLeaves - 1) * X_PASO + AN;
    const alto = PAD * 2 + maxProf * Y_PASO + altoNodo;

    const escala = mulObtenerEscala(marco, ancho, alto);
    mulActualizarControlZoom(escala);

    const grafo = document.createElement('div');
    grafo.className = 'arbol-grafo';
    grafo.style.width = ancho + 'px';
    grafo.style.height = alto + 'px';

    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arbol-lineas');
    svg.setAttribute('width', ancho);
    svg.setAttribute('height', alto);

    const centroX = (p) => PAD + p.x * X_PASO + AN / 2;
    const centroY = (p) => PAD + p.y * Y_PASO + altoNodo / 2;

    posMap.forEach((pos, nodo) => {
        const hijos = nodo.hijos || [];
        hijos.forEach((hijo) => {
            if (!hijo) {
                return;
            }
            const posHijo = posMap.get(hijo);
            if (!posHijo) {
                return;
            }
            const x1 = centroX(pos);
            const y1 = centroY(pos);
            const x2 = centroX(posHijo);
            const y2 = centroY(posHijo);

            const linea = document.createElementNS(
                'http://www.w3.org/2000/svg', 'line');
            linea.setAttribute('class', 'arbol-lado lado0');
            linea.setAttribute('x1', x1);
            linea.setAttribute('y1', y1);
            linea.setAttribute('x2', x2);
            linea.setAttribute('y2', y2);
            svg.appendChild(linea);

            const etiqueta = document.createElementNS(
                'http://www.w3.org/2000/svg', 'text');
            etiqueta.setAttribute('class', 'arbol-bit bit0');
            etiqueta.setAttribute('x', (x1 + x2) / 2);
            etiqueta.setAttribute('y', (y1 + y2) / 2 - 5);
            etiqueta.textContent = hijo.etiqueta || '';
            svg.appendChild(etiqueta);
        });
    });

    grafo.appendChild(svg);

    posMap.forEach((pos, nodo) => {
        const nodoDom = mulConstruirNodo(nodo, pos.ruta);
        nodoDom.style.left = (PAD + pos.x * X_PASO) + 'px';
        nodoDom.style.top = (PAD + pos.y * Y_PASO) + 'px';
        grafo.appendChild(nodoDom);
    });

    const zoom = document.createElement('div');
    zoom.className = 'arbol-zoom';
    zoom.style.width = Math.round(ancho * escala) + 'px';
    zoom.style.height = Math.round(alto * escala) + 'px';
    zoom.style.transform = 'scale(' + escala + ')';

    const anchoMarco = Math.max(marco.clientWidth || 600, 100);
    const altoMarco = Math.max(marco.clientHeight || 500, 100);
    const sobraX = Math.max(0, Math.round((anchoMarco - ancho * escala) / 2));
    const sobraY = Math.max(0, Math.round((altoMarco - alto * escala) / 2));
    zoom.style.marginLeft = sobraX + 'px';
    zoom.style.marginTop = sobraY + 'px';

    zoom.appendChild(grafo);
    visual.appendChild(zoom);
}

/** Devuelve la escala de dibujo de residuos múltiples. */
function mulObtenerEscala(marco, ancho, alto) {
    let escala;
    if (mulZoomAuto) {
        const anchoMarco = Math.max(marco.clientWidth || 600, 100) - 28;
        const altoMarco = Math.max(marco.clientHeight || 500, 100) - 28;
        escala = Math.min(anchoMarco / ancho, altoMarco / alto, 1.25);
    } else {
        escala = mulEscala;
    }
    escala = Math.max(MUL_ESCALA_MIN,
        Math.min(MUL_ESCALA_MAX, escala));
    mulEscala = escala;
    return escala;
}

/** Muestra el porcentaje de zoom vigente en el control. */
function mulActualizarControlZoom(escala) {
    const etiqueta = document.getElementById('mulZoomEtiqueta');
    if (etiqueta) {
        etiqueta.textContent = Math.round(escala * 100) + ' %';
    }
}

/** Aleja el árbol de residuos múltiples un 20 %. */
function mulZoomMenos() {
    mulZoomAuto = false;
    mulEscala = Math.max(MUL_ESCALA_MIN,
        Math.round(mulEscala * 0.8 * 100) / 100);
    mulDibujar();
}

/** Acerca el árbol de residuos múltiples un 25 %. */
function mulZoomMas() {
    mulZoomAuto = false;
    mulEscala = Math.min(MUL_ESCALA_MAX,
        Math.round(mulEscala * 1.25 * 100) / 100);
    mulDibujar();
}

/** Vuelve al modo "Encajar" en residuos múltiples. */
function mulZoomEncajar() {
    mulZoomAuto = true;
    mulDibujar();
}

/** Construye el nodo visible de residuos múltiples (sin layout). */
function mulConstruirNodo(nodo, ruta) {
    const caja = document.createElement('div');
    caja.dataset.ruta = ruta || '';

    let clase = 'nodo-mul ';
    let contenido;
    let dataLetra = '';
    if (nodo.nivel === 0) {
        clase += 'raiz';
        contenido = 'Raíz';
    } else if (nodo.nivel === 3) {
        // Hoja: muestra su enlace (0/1) como texto pequeño y la letra grande.
        dataLetra = nodo.letra || '';
        if (nodo.letra) {
            clase += 'letra';
            contenido = escapeHtml(nodo.letra);
        } else {
            contenido = '&mdash;';
        }
    } else {
        // Nodos de enlace de nivel 1 y 2.
        contenido = escapeHtml(nodo.etiqueta);
    }
    caja.className = clase;
    if (dataLetra) {
        caja.dataset.letra = dataLetra;
    }
    caja.innerHTML = '<span class="letragrande">' + contenido + '</span>'
        + (nodo.nivel === 3 && nodo.letra ? '<br><span class="infodig">pos '
            + nodo.posicion + '</span>' : '');
    return caja;
}

/** Localiza el nodo visible de residuos múltiples por su letra. */
function mulUbicarLetra(letra) {
    return document.querySelector(
        '#mulVisualArbol .nodo-mul[data-letra="' + letra + '"]');
}

/** Localiza el nodo visible de residuos múltiples por su ruta. */
function mulUbicarRuta(ruta) {
    return document.querySelector('#mulVisualArbol .nodo-mul[data-ruta="'
        + ruta + '"]');
}

/**
 * Reproduce la búsqueda de una letra animada en el árbol de residuos
 * múltiples: resalta cada nodo (enlace o hoja) visitado según su ruta.
 */
async function mulAnimarBusqueda(pasos, encontrada, letra) {
    const pasosLog = document.getElementById('mulListaPasos');
    pasosLog.innerHTML = '';

    let previo = null;
    for (const paso of pasos) {
        if (previo) {
            previo.classList.remove('comparando');
        }
        document.getElementById('mulEstadoAnimacion').textContent =
            'Paso ' + paso.numero + ': ' + paso.descripcion;
        let nodo = null;
        if (paso.ruta && paso.ruta !== '') {
            nodo = mulUbicarRuta(paso.ruta);
        }
        if (nodo) {
            nodo.classList.add('comparando');
            nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            previo = nodo;
        } else {
            previo = null;
        }
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        pasosLog.appendChild(div);
        pasosLog.scrollTop = pasosLog.scrollHeight;
        await new Promise((resolver) => setTimeout(resolver, 520));
    }
    if (previo) {
        previo.classList.remove('comparando');
    }

    if (encontrada) {
        const hallado = mulUbicarLetra(letra);
        if (hallado) {
            hallado.classList.remove('comparando');
            hallado.classList.add('hallado');
            hallado.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            setTimeout(() => hallado.classList.remove('hallado'), 2200);
        }
    }
    document.getElementById('mulEstadoAnimacion').textContent = '';
}

/** Resalta brevemente el nodo que acaba de insertarse o eliminarse. */
function mulResaltar(letra) {
    const nodo = mulUbicarLetra(letra);
    if (!nodo) {
        return;
    }
    nodo.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    nodo.classList.add('insertando');
    setTimeout(() => nodo.classList.remove('insertando'), 1200);
}

/** Operación genérica de residuos múltiples (insertar/buscar/eliminar). */
async function mulOperar(operacion) {
    if (mulAnimando) {
        return;
    }
    const valor = document.getElementById('mulLetra').value.trim();
    if (!/^[a-zA-Z]$/.test(valor)) {
        mulMostrarMensaje('Digite una sola letra A-Z.', true);
        return;
    }
    const letra = valor.toUpperCase();

    mulAnimando = true;
    mulBloquearBotones(true);
    try {
        const ruta = '/api/multiples/' + operacion + '?letra=' + letra;
        const resultado = await llamarApi(ruta);

        if (operacion === 'buscar') {
            await mulRecargarEstado();
            await mulAnimarBusqueda(resultado.pasos || [], resultado.encontrada, letra);
            mulAnadirLog(resultado.mensaje, !resultado.encontrada);
            mulMostrarMensaje(resultado.mensaje, !resultado.encontrada);
        } else {
            document.getElementById('mulListaPasos').innerHTML = '';
            if (!resultado.ok) {
                mulAnadirLog(resultado.mensaje, true);
                mulMostrarMensaje(resultado.mensaje, true);
                return;
            }
            await mulRecargarEstado();
            mulLogEstatico(resultado.pasos);
            mulResaltar(letra);
            mulAnadirLog(resultado.mensaje, false);
            mulMostrarMensaje(resultado.mensaje, false);
        }
    } catch (error) {
        mulMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    } finally {
        mulAnimando = false;
        mulBloquearBotones(false);
    }
}

/** Limpia el árbol de residuos múltiples y deja la hoja operativa. */
async function mulReiniciar() {
    if (mulAnimando) {
        return;
    }
    mulAnimando = true;
    mulBloquearBotones(true);
    try {
        const resultado = await llamarApi('/api/multiples/reiniciar');
        await mulRecargarEstado();
        document.getElementById('mulLetra').value = '';
        document.getElementById('mulListaPasos').innerHTML = '';
        document.getElementById('mulEstadoAnimacion').textContent = '';
        mulMostrarMensaje(resultado.mensaje, false);
    } catch (error) {
        mulMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        mulAnimando = false;
        mulBloquearBotones(false);
    }
}

// --- Eventos de residuos múltiples ---
document.getElementById('btnVerResiduosMultiples').addEventListener('click', () =>
    abrirResiduosMultiples());
document.getElementById('mulBtnInsertar').addEventListener('click', () => mulOperar('insertar'));
document.getElementById('mulBtnBuscar').addEventListener('click', () => mulOperar('buscar'));
document.getElementById('mulBtnEliminar').addEventListener('click', () => mulOperar('eliminar'));
document.getElementById('mulBtnReiniciar').addEventListener('click', mulReiniciar);
document.getElementById('mulLetra').addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
        mulOperar('insertar');
    }
});
document.getElementById('mulLetra').addEventListener('input', (evento) => {
    evento.target.value = evento.target.value
        .replace(/[^a-zA-Z]/g, '').slice(0, 1).toUpperCase();
});

// --- Zoom de residuos múltiples ---
document.getElementById('mulZoomMenos').addEventListener('click', mulZoomMenos);
document.getElementById('mulZoomMas').addEventListener('click', mulZoomMas);
document.getElementById('mulZoomEncajar').addEventListener('click', mulZoomEncajar);
const mulMarco = document.getElementById('mulMarcoArbol');
mulMarco.addEventListener('wheel', (evento) => {
    if (!evento.ctrlKey) {
        return;
    }
    evento.preventDefault();
    mulZoomAuto = false;
    if (evento.deltaY < 0) {
        mulEscala = Math.min(MUL_ESCALA_MAX,
            Math.round(mulEscala * 1.15 * 100) / 100);
    } else {
        mulEscala = Math.max(MUL_ESCALA_MIN,
            Math.round(mulEscala * 0.87 * 100) / 100);
    }
    mulDibujar();
}, { passive: false });
mulMarco.addEventListener('dblclick', () => {
    mulZoomEncajar();
});

/* ======================================================================
 * ÁRBOL DE HUFFMAN
 * (compresión por frecuencias: palabra → tabla → ecuación → árbol)
 * ======================================================================
 */

let huffEstado = { seleccionHecha: false, estructura: { procesada: false } };

/** true mientras una operación del árbol de Huffman está en curso. */
let huffAnimando = false;

/** Límites del zoom manual del árbol de Huffman. */
const HUFF_ESCALA_MIN = 0.05;
const HUFF_ESCALA_MAX = 3;

/** true mientras el zoom queda en modo "Encajar". */
let huffZoomAuto = true;

/** Factor de zoom manual vigente (usado si huffZoomAuto es false). */
let huffEscala = 1;

/** Recarga el estado del árbol de Huffman desde el servidor. */
async function huffRecargarEstado() {
    huffEstado = await llamarApi('/api/huffman/estado');
    huffPintarAviso();
    huffDibujarTabla();
    huffLogEstatico(huffEstado.estructura.pasos || []);
    huffDibujar();
    return huffEstado;
}

/** Abre la hoja del árbol de Huffman y recarga su estado. */
function abrirHuffman() {
    document.getElementById('huffPalabra').value = '';
    document.getElementById('huffMensaje').textContent = '';
    document.getElementById('huffMensaje').classList.remove('error', 'exito');
    document.getElementById('huffListaPasos').innerHTML = '';

    navegarA('vista-huffman',
        ['Algoritmos de búsqueda', 'Búsquedas internas', 'Árbol de Huffman']);
    huffRecargarEstado().catch((error) => {
        huffMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    });
}

/** Muestra un aviso en la hoja del árbol de Huffman. */
function huffMostrarMensaje(texto, esError) {
    const aviso = document.getElementById('huffMensaje');
    aviso.textContent = texto;
    aviso.classList.remove('error', 'exito');
    aviso.classList.add(esError ? 'error' : 'exito');
}

/** Bloquea o habilita los botones del árbol de Huffman durante la operación. */
function huffBloquearBotones(bloquear) {
    ['huffBtnProcesar', 'huffBtnReiniciar'].forEach((id) => {
        document.getElementById(id).disabled = bloquear;
    });
}

/** Agrega una línea al registro de proceso del árbol de Huffman. */
function huffAnadirLog(texto, esError) {
    const contenedor = document.getElementById('huffListaPasos');
    const div = document.createElement('div');
    div.className = 'paso ' + (esError ? 'error' : 'encontrado');
    div.innerHTML = '<span class="numero">' + (esError ? 'Error' : 'Hecho')
        + '</span><span class="detalle">' + escapeHtml(texto) + '</span>';
    contenedor.appendChild(div);
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Lista los pasos del proceso de forma estática (sin animación). */
function huffLogEstatico(pasos) {
    const contenedor = document.getElementById('huffListaPasos');
    contenedor.innerHTML = '';
    if (!pasos || pasos.length === 0) {
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">—</span><span class="detalle">'
            + 'Aún no hay proceso: digite una palabra y pulse Generar '
            + 'árbol.</span>';
        contenedor.appendChild(div);
        return;
    }
    pasos.forEach((paso) => {
        const div = document.createElement('div');
        div.className = 'paso';
        div.innerHTML = '<span class="numero">Paso ' + paso.numero
            + '</span><span class="detalle">' + escapeHtml(paso.descripcion)
            + '</span>';
        contenedor.appendChild(div);
    });
    contenedor.scrollTop = contenedor.scrollHeight;
}

/** Actualiza el aviso de estado del árbol de Huffman. */
function huffPintarAviso() {
    const aviso = document.getElementById('huffEstadoEstructura');
    const est = huffEstado.estructura;
    if (!est.procesada) {
        aviso.textContent = 'Sin palabra procesada todavía: digite una '
            + 'palabra (letras y "_") y pulse Generar árbol.';
        aviso.classList.remove('error', 'exito');
        return;
    }
    const caracteres = (est.tabla || []).length;
    aviso.textContent = 'Palabra: "' + est.palabra + '" (' + est.total
        + ' caracteres; ' + caracteres + ' distintos).';
    aviso.classList.remove('error', 'exito');
}

/** Frecuencia corta con 3 decimales (punto como separador). */
function huffTextoFrecuencia(valor) {
    return (Math.round(valor * 1000) / 1000).toFixed(3);
}

/** Dibuja la tabla de frecuencias y la ecuación agrupada. */
function huffDibujarTabla() {
    const cuerpo = document.getElementById('huffCuerpoTabla');
    const ecuacion = document.getElementById('huffEcuacion');
    const est = huffEstado.estructura;
    cuerpo.innerHTML = '';
    if (!est.procesada) {
        ecuacion.textContent = '(—)';
        const fila = document.createElement('tr');
        fila.innerHTML = '<td colspan="4">(vacío)</td>';
        cuerpo.appendChild(fila);
        return;
    }
    ecuacion.textContent = est.ecuacion || '(—)';
    const total = est.total || 1;
    (est.tabla || []).forEach((fila) => {
        const tr = document.createElement('tr');
        const caracter = fila.caracter === '_' ? '_' : fila.caracter;
        const porcentaje = Math.round(fila.frecuencia * 100);
        tr.innerHTML = '<td class="huff-car">' + escapeHtml(caracter)
            + '</td><td>' + fila.cantidad + '</td><td>' + fila.cantidad + '/'
            + total + ' · ' + porcentaje + '%</td><td><code>'
            + escapeHtml(fila.codigo || '—') + '</code></td>';
        cuerpo.appendChild(tr);
    });
}

/**
 * Dibuja el árbol de Huffman COMO UN GRAFO. Es un árbol binario: el trazado
 * recorre en orden (izquierda → raíz → derecha) asignando x por hoja y la
 * profundidad da la fila y. Las aristas se etiquetan con el bit (0 o 1).
 */
function huffDibujar() {
    const visual = document.getElementById('huffVisualArbol');
    visual.innerHTML = '';
    const marco = document.getElementById('huffMarcoArbol');
    const est = huffEstado.estructura;
    if (!est.procesada || !est.raiz) {
        visual.textContent = '(aún no se ha generado el árbol)';
        document.getElementById('huffZoomEtiqueta').textContent = 'Encajar';
        return;
    }
    const raiz = est.raiz;

    const AN = 112; // ancho del nodo
    const X_PASO = 132; // separación horizontal entre hojas
    const Y_PASO = 120; // separación vertical entre profundidades
    const PAD = 56;
    const altoNodo = 66;

    // 1) Recorrido en orden: x secuencial por hoja, y = profundidad.
    const posiciones = [];
    let contadorX = 0;
    let maxProfundidad = 0;
    (function recorrer(nodo, profundidad) {
        if (!nodo) {
            return;
        }
        recorrer(nodo.izq, profundidad + 1);
        posiciones.push({ nodo: nodo, x: contadorX, y: profundidad });
        contadorX++;
        if (profundidad > maxProfundidad) {
            maxProfundidad = profundidad;
        }
        recorrer(nodo.der, profundidad + 1);
    })(raiz, 0);

    const ancho = PAD * 2 + (contadorX - 1) * X_PASO + AN;
    const alto = PAD * 2 + maxProfundidad * Y_PASO + altoNodo;

    const escala = huffObtenerEscala(marco, ancho, alto);
    huffActualizarControlZoom(escala);

    const grafo = document.createElement('div');
    grafo.className = 'arbol-grafo';
    grafo.style.width = ancho + 'px';
    grafo.style.height = alto + 'px';

    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arbol-lineas');
    svg.setAttribute('width', ancho);
    svg.setAttribute('height', alto);

    const centroX = (p) => PAD + p.x * X_PASO + AN / 2;
    const centroY = (p) => PAD + p.y * Y_PASO + altoNodo / 2;

    posiciones.forEach((pos) => {
        const nodo = pos.nodo;
        [['izq', '0'], ['der', '1']].forEach((par) => {
            const hijo = nodo[par[0]];
            if (!hijo) {
                return;
            }
            const posHijo = posiciones.find((p) => p.nodo === hijo);
            if (!posHijo) {
                return;
            }
            const x1 = centroX(pos);
            const y1 = centroY(pos);
            const x2 = centroX(posHijo);
            const y2 = centroY(posHijo);

            const linea = document.createElementNS(
                'http://www.w3.org/2000/svg', 'line');
            linea.setAttribute('class',
                'arbol-lado ' + (par[1] === '0' ? 'lado0' : 'lado1'));
            linea.setAttribute('x1', x1);
            linea.setAttribute('y1', y1);
            linea.setAttribute('x2', x2);
            linea.setAttribute('y2', y2);
            svg.appendChild(linea);

            const etiqueta = document.createElementNS(
                'http://www.w3.org/2000/svg', 'text');
            etiqueta.setAttribute('class',
                'arbol-bit ' + (par[1] === '0' ? 'bit0' : 'bit1'));
            etiqueta.setAttribute('x', (x1 + x2) / 2);
            etiqueta.setAttribute('y', (y1 + y2) / 2 - 5);
            etiqueta.textContent = par[1];
            svg.appendChild(etiqueta);
        });
    });

    grafo.appendChild(svg);

    posiciones.forEach((pos) => {
        const nodoDom = huffConstruirNodo(pos.nodo);
        nodoDom.style.left = (PAD + pos.x * X_PASO) + 'px';
        nodoDom.style.top = (PAD + pos.y * Y_PASO) + 'px';
        grafo.appendChild(nodoDom);
    });

    const zoom = document.createElement('div');
    zoom.className = 'arbol-zoom';
    zoom.style.width = Math.round(ancho * escala) + 'px';
    zoom.style.height = Math.round(alto * escala) + 'px';
    zoom.style.transform = 'scale(' + escala + ')';

    const anchoMarco = Math.max(marco.clientWidth || 600, 100);
    const altoMarco = Math.max(marco.clientHeight || 500, 100);
    const sobraX = Math.max(0, Math.round((anchoMarco - ancho * escala) / 2));
    const sobraY = Math.max(0, Math.round((altoMarco - alto * escala) / 2));
    zoom.style.marginLeft = sobraX + 'px';
    zoom.style.marginTop = sobraY + 'px';

    zoom.appendChild(grafo);
    visual.appendChild(zoom);
}

/** Devuelve la escala de dibujo del árbol de Huffman. */
function huffObtenerEscala(marco, ancho, alto) {
    let escala;
    if (huffZoomAuto) {
        const anchoMarco = Math.max(marco.clientWidth || 600, 100) - 28;
        const altoMarco = Math.max(marco.clientHeight || 500, 100) - 28;
        escala = Math.min(anchoMarco / ancho, altoMarco / alto, 1.25);
    } else {
        escala = huffEscala;
    }
    escala = Math.max(HUFF_ESCALA_MIN, Math.min(HUFF_ESCALA_MAX, escala));
    huffEscala = escala;
    return escala;
}

/** Muestra el porcentaje de zoom vigente en el control. */
function huffActualizarControlZoom(escala) {
    const etiqueta = document.getElementById('huffZoomEtiqueta');
    if (etiqueta) {
        etiqueta.textContent = Math.round(escala * 100) + ' %';
    }
}

/** Aleja el árbol de Huffman un 20 %. */
function huffZoomMenos() {
    huffZoomAuto = false;
    huffEscala = Math.max(HUFF_ESCALA_MIN,
        Math.round(huffEscala * 0.8 * 100) / 100);
    huffDibujar();
}

/** Acerca el árbol de Huffman un 25 %. */
function huffZoomMas() {
    huffZoomAuto = false;
    huffEscala = Math.min(HUFF_ESCALA_MAX,
        Math.round(huffEscala * 1.25 * 100) / 100);
    huffDibujar();
}

/** Vuelve al modo "Encajar" en el árbol de Huffman. */
function huffZoomEncajar() {
    huffZoomAuto = true;
    huffDibujar();
}

/** Construye el nodo visible del árbol de Huffman (sin layout). */
function huffConstruirNodo(nodo) {
    const caja = document.createElement('div');
    if (nodo.caracter) {
        // Hoja: carácter grande + frecuencia pequeña.
        caja.className = 'nodo-huff hoja';
        caja.dataset.letra = nodo.caracter;
        const porcentaje = Math.round(nodo.frecuencia * 100);
        caja.innerHTML = '<span class="letragrande">'
            + escapeHtml(nodo.caracter) + '</span><br><span class="infodig">'
            + porcentaje + '% (' + huffTextoFrecuencia(nodo.frecuencia)
            + ')</span>';
    } else {
        // Nodo interno: frecuencia acumulada + subecuación.
        caja.className = 'nodo-huff interno';
        caja.title = nodo.expresion || '';
        caja.innerHTML = '<span class="letragrande">'
            + huffTextoFrecuencia(nodo.frecuencia)
            + '</span><br><span class="expresion">'
            + escapeHtml(nodo.expresion || '') + '</span>';
    }
    return caja;
}

/** Procesa la palabra digitada y genera el árbol de Huffman. */
async function huffProcesar() {
    if (huffAnimando) {
        return;
    }
    const valor = document.getElementById('huffPalabra').value.trim();
    if (!/^[a-zA-Z_]+$/.test(valor)) {
        huffMostrarMensaje('Solo se admiten letras A-Z y el guion bajo "_".',
            true);
        return;
    }
    huffAnimando = true;
    huffBloquearBotones(true);
    try {
        const resultado = await llamarApi('/api/huffman/procesar?palabra='
            + encodeURIComponent(valor.toUpperCase()));
        if (!resultado.ok) {
            huffMostrarMensaje(resultado.mensaje, true);
            return;
        }
        await huffRecargarEstado();
        huffMostrarMensaje(resultado.mensaje, false);
    } catch (error) {
        huffMostrarMensaje('Error conectando con el servidor: '
            + error.message, true);
    } finally {
        huffAnimando = false;
        huffBloquearBotones(false);
    }
}

/** Limpia el árbol de Huffman y deja la hoja operativa. */
async function huffReiniciar() {
    if (huffAnimando) {
        return;
    }
    huffAnimando = true;
    huffBloquearBotones(true);
    try {
        const resultado = await llamarApi('/api/huffman/reiniciar');
        await huffRecargarEstado();
        document.getElementById('huffPalabra').value = '';
        huffMostrarMensaje(resultado.mensaje, false);
    } catch (error) {
        huffMostrarMensaje('Error limpiando: ' + error.message, true);
    } finally {
        huffAnimando = false;
        huffBloquearBotones(false);
    }
}

// --- Eventos del árbol de Huffman ---
document.getElementById('btnVerHuffman').addEventListener('click', () =>
    abrirHuffman());
document.getElementById('huffBtnProcesar').addEventListener('click',
    huffProcesar);
document.getElementById('huffBtnReiniciar').addEventListener('click',
    huffReiniciar);
document.getElementById('huffPalabra').addEventListener('keydown', (evento) => {
    if (evento.key === 'Enter') {
        huffProcesar();
    }
});
document.getElementById('huffPalabra').addEventListener('input', (evento) => {
    evento.target.value = evento.target.value
        .replace(/[^a-zA-Z_]/g, '').slice(0, 80).toUpperCase();
});

// --- Zoom del árbol de Huffman ---
document.getElementById('huffZoomMenos').addEventListener('click', huffZoomMenos);
document.getElementById('huffZoomMas').addEventListener('click', huffZoomMas);
document.getElementById('huffZoomEncajar').addEventListener('click', huffZoomEncajar);
const huffMarco = document.getElementById('huffMarcoArbol');
huffMarco.addEventListener('wheel', (evento) => {
    if (!evento.ctrlKey) {
        return;
    }
    evento.preventDefault();
    huffZoomAuto = false;
    if (evento.deltaY < 0) {
        huffEscala = Math.min(HUFF_ESCALA_MAX,
            Math.round(huffEscala * 1.15 * 100) / 100);
    } else {
        huffEscala = Math.max(HUFF_ESCALA_MIN,
            Math.round(huffEscala * 0.87 * 100) / 100);
    }
    huffDibujar();
}, { passive: false });
huffMarco.addEventListener('dblclick', () => {
    huffZoomEncajar();
});


// =====================================================================
// GRAFOS: editor, algoritmos, matrices, coloreado y conjuntos
// =====================================================================

/** Colores del módulo de coloreado del aplicativo de Python. */
const GRAFO_COLORES = [
    '#e63946', '#457b9d', '#ffb703', '#7209b7', '#2d6a4f',
    '#fb8500', '#4361ee', '#f72585', '#52b788', '#a8dadc'
];
const GRAFO_ESCALA_MIN = 0.35;
const GRAFO_ESCALA_MAX = 2.5;

let grafoDatos = { areas: [], grafos: {}, resultado: null, grafoResultado: null };
let grafoArea = 'principal';
let grafoCategoria = 'algoritmos';
let grafoGrupoOperaciones = 'uno';
let grafoZoomAuto = true;
let grafoEscala = 1;
let grafoSeleccion = null;
let grafoPendienteOrigen = null;
let grafoArrastre = null;

/** Construye la query string de una llamada a la API de grafos. */
function grafoQuery(parametros) {
    return Object.keys(parametros || {})
        .filter((clave) => parametros[clave] !== undefined && parametros[clave] !== null)
        .map((clave) => encodeURIComponent(clave) + '='
            + encodeURIComponent(String(parametros[clave])))
        .join('&');
}

/** Llama a un endpoint de grafos y devuelve el JSON completo del estado. */
async function grafoApi(ruta, parametros) {
    const consulta = grafoQuery(parametros);
    const datos = await llamarApi(ruta + (consulta ? '?' + consulta : ''));
    if (datos && datos.ok === false) {
        throw new Error(datos.mensaje || 'La operación de grafos no se pudo completar.');
    }
    return datos;
}

/** Muestra un mensaje en el panel de grafos. */
function grafoMensaje(texto, esError) {
    const caja = document.getElementById('grafoMensaje');
    caja.textContent = texto || '';
    caja.classList.toggle('error', Boolean(esError));
    caja.classList.toggle('exito', !esError && Boolean(texto));
}

/** Muestra el error de una petición sin romper la vista. */
function grafoMostrarError(error) {
    grafoMensaje(error && error.message ? error.message : String(error), true);
}

/** Ejecuta una acción y refresca lienzos, resultado y pasos. */
async function grafoAccion(ruta, parametros, mensajeAlterno) {
    try {
        grafoDatos = await grafoApi(ruta, parametros);
        const mensaje = grafoDatos.resultado && grafoDatos.resultado.mensaje;
        grafoMensaje(mensaje || mensajeAlterno || 'Operación ejecutada.', false);
        grafoPintar();
    } catch (error) {
        grafoMostrarError(error);
    }
}

/** Carga el estado completo del módulo degrafos. */
async function grafoCargarEstado() {
    try {
        grafoDatos = await grafoApi('/api/grafos/estado');
        grafoPintar();
    } catch (error) {
        grafoMostrarError(error);
    }
}

const GRAFO_TITULOS = {
    algoritmos: 'Algoritmos',
    arboles: 'Árboles',
    operaciones: 'Operaciones',
    matrices: 'Matrices',
    coloreado: 'Coloreado',
    independientes: 'Independientes',
    dominantes: 'Dominantes',
    pareamiento: 'Pareamiento'
};

/** Operaciones disponibles y el submenú al que pertenece cada una. */
/** @return true cuando la vista debe mostrar los dos grafos de trabajo. */
function grafoEsDosGrafos() {
    const operacion = GRAFO_OPERACIONES[document.getElementById('grafoOperacion').value];
    return grafoCategoria === 'operaciones'
        && (grafoGrupoOperaciones === 'dos'
            || (operacion && operacion.grupo === 'dos'));
}

const GRAFO_OPERACIONES = {
    fusion: { nombre: 'Fusión de vértices', grupo: 'uno' },
    eliminarVertice: { nombre: 'Eliminación de vértice', grupo: 'uno' },
    contraccion: { nombre: 'Contracción de arista', grupo: 'uno' },
    adicion: { nombre: 'Adición de arista', grupo: 'uno' },
    eliminarArista: { nombre: 'Eliminación de arista', grupo: 'uno' },
    complemento: { nombre: 'Complemento', grupo: 'uno' },
    union: { nombre: 'Unión', grupo: 'dos' },
    interseccion: { nombre: 'Intersección', grupo: 'dos' },
    sumaAnillos: { nombre: 'Suma anillo', grupo: 'dos' },
    suma: { nombre: 'Suma / Join', grupo: 'dos' },
    cartesiano: { nombre: 'Producto cartesiano', grupo: 'dos' },
    tensor: { nombre: 'Producto tensorial', grupo: 'dos' },
    composicion: { nombre: 'Composición', grupo: 'dos' }
};

/** Coloca el título del módulo terminal en la vista de trabajo. */
function grafoPonerTitulo(texto) {
    document.getElementById('grafoTituloVista').textContent = texto;
}

/** Abre la vista de trabajo de grafos con el módulo elegido en el menú. */
function grafoAbrir(categoria) {
    grafoSeleccion = null;
    grafoPendienteOrigen = null;
    grafoMensaje('');
    if (categoria) {
        grafoAplicarCategoria(categoria);
    }
    const etiqueta = GRAFO_TITULOS[categoria] || 'Grafos';
    grafoPonerTitulo(etiqueta);
    navegarA('vista-grafos', ['Grafos', etiqueta]);
    grafoCargarEstado();
}

/** Abre la vista de trabajo con un algoritmo de rutas preseleccionado. */
async function grafoAbrirAlgoritmo(algoritmo) {
    grafoAplicarCategoria('algoritmos');
    document.getElementById('grafoAlgoritmo').value = algoritmo;
    grafoArea = grafoAreaPorAlgoritmo(algoritmo);
    const etiquetas = {
        dijkstra: 'Dijkstra',
        bellman: 'Bellman-Ford',
        floyd: 'Floyd-Warshall'
    };
    grafoPonerTitulo(etiquetas[algoritmo] || algoritmo);
    navegarA('vista-grafos',
        ['Grafos', 'Algoritmos', etiquetas[algoritmo] || algoritmo]);
    grafoActualizarCamposAlgoritmo();
    await grafoCargarEstado();
    // El grafo se conserva, pero el resultado anterior se limpia:
    // ningún algoritmo se ejecuta hasta que el usuario presione Calcular.
    grafoDatos.resultado = null;
    grafoPintar();
    grafoMensaje('');
}

/** Abre la vista de trabajo con una operación de árbol preseleccionada. */
async function grafoAbrirArbol(operacion) {
    grafoAplicarCategoria('arboles');
    document.getElementById('grafoArbol').value = operacion;
    const etiquetas = {
        expansionMin: 'Expansión mínima (Kruskal)',
        expansionMax: 'Expansión máxima (Kruskal)',
        centro: 'Centro, radio y diámetro',
        distancia: 'Distancia entre árboles T1/T2'
    };
    grafoPonerTitulo(etiquetas[operacion] || operacion);
    navegarA('vista-grafos',
        ['Grafos', 'Árboles', etiquetas[operacion] || operacion]);
    await grafoCargarEstado();
    // El grafo se conserva; el resultado anterior se limpia hasta Calcular.
    grafoDatos.resultado = null;
    grafoPintar();
    grafoMensaje('');
}

/** Abre la vista de trabajo con un tipo de coloreado preseleccionado. */
async function grafoAbrirColoreado(analisis) {
    grafoAplicarCategoria('coloreado');
    document.getElementById('grafoColoreado').value = analisis;
    const etiquetas = {
        coloreadoVertices: 'Coloreado de vértices',
        coloreadoAristas: 'Coloreado de aristas'
    };
    grafoPonerTitulo(etiquetas[analisis] || analisis);
    navegarA('vista-grafos',
        ['Grafos', 'Coloreado', etiquetas[analisis] || analisis]);
    await grafoCargarEstado();
    // El grafo se conserva; el resultado anterior se limpia hasta Resolver.
    grafoDatos.resultado = null;
    grafoPintar();
    grafoMensaje('');
}

/** Abre la vista de trabajo con una operación de grafos preseleccionada. */
async function grafoAbrirOperacion(operacion) {
    grafoAplicarCategoria('operaciones');
    document.getElementById('grafoOperacion').value = operacion;
    const datos = GRAFO_OPERACIONES[operacion]
        || { nombre: operacion, grupo: 'uno' };
    grafoGrupoOperaciones = datos.grupo === 'dos' ? 'dos' : 'uno';
    const grupo = datos.grupo === 'dos' ? 'Operaciones de 2 grafos'
            : 'Operaciones de 1 grafo';
    grafoPonerTitulo(datos.nombre);
    navegarA('vista-grafos', ['Grafos', 'Operaciones', grupo, datos.nombre]);
    await grafoCargarEstado();
    // El grafo se conserva; el resultado anterior se limpia hasta ejecutar.
    grafoDatos.resultado = null;
    grafoPintar();
    grafoMensaje('');
}

/** @return grafo del área actualmente seleccionada. */
function grafoActual() {
    return (grafoDatos.grafos && grafoDatos.grafos[grafoArea])
        || { dirigido: false, v: [], a: [] };
}

/** @return grafo que debe verse: resultado cuando es un grafo nuevo. */
function grafoParaDibujar() {
    const resultado = grafoDatos.resultado;
    if (resultado && resultado.tipo === 'grafo' && resultado.grafo) {
        return { grafo: resultado.grafo, esResultado: true };
    }
    return { grafo: grafoActual(), esResultado: false };
}

/** Opciones de dibujo para el lienzo correspondiente a un área. */
function grafoOpcionesArea(area) {
    if (!grafoEsDosGrafos()) {
        return {};
    }
    return area === 'auxiliar'
        ? {
            visualId: 'grafoVisualAuxiliar',
            marcoId: 'grafoMarcoAuxiliar',
            markerId: 'grafoPuntaAux',
            area: 'auxiliar'
        }
        : {
            visualId: 'grafoVisualPrincipal',
            marcoId: 'grafoMarcoPrincipal',
            markerId: 'grafoPuntaPrincipal',
            area: 'principal'
        };
}

/** Muestra únicamente el panel del módulo elegido; los paneles fijos quedan visibles. */
function grafoPintarPaneles(esResultado) {
    const paneles = {
        algoritmos: 'grafoPanelAlgoritmos',
        arboles: 'grafoPanelArboles',
        operaciones: 'grafoPanelOperaciones',
        matrices: 'grafoPanelMatrices',
        coloreado: 'grafoPanelColoreado',
        independientes: 'grafoPanelIndependientes',
        dominantes: 'grafoPanelDominantes',
        pareamiento: 'grafoPanelPareamiento'
    };
    Object.keys(paneles).forEach((categoria) => {
        document.getElementById(paneles[categoria]).hidden = categoria !== grafoCategoria;
    });
    document.getElementById('grafoPanelEditor').hidden = false;
    document.getElementById('grafoPanelDisposicion').hidden = false;
    grafoActualizarCamposAlgoritmo();
    grafoActualizarCamposOperacion();
    document.querySelectorAll('[data-grafocategoria]').forEach((boton) => {
        boton.setAttribute('aria-pressed',
            boton.dataset.grafocategoria === grafoCategoria ? 'true' : 'false');
    });
    document.getElementById('grafoDirigido').checked = Boolean(grafoActual().dirigido);
    const titulo = esResultado && grafoDatos.resultado
        ? 'Resultado: ' + grafoDatos.resultado.titulo
        : grafoEsDosGrafos() ? 'Grafos 1 y 2' : 'Grafo compartido';
    document.getElementById('grafoTituloLienzo').textContent = titulo;
}

/** Muestra u oculta los dos lienzos y sincroniza nombres y área activa. */
function grafoSincronizarPestanas() {
    const dos = grafoEsDosGrafos();
    document.getElementById('vista-grafos').classList.toggle('grafo-modo-dos', dos);
    document.getElementById('grafoLienzoUnico').hidden = dos;
    document.getElementById('grafoDosGrafos').hidden = !dos;
    document.getElementById('grafoPanePrincipal')
        .classList.toggle('activo', grafoArea === 'principal');
    document.getElementById('grafoPaneAuxiliar')
        .classList.toggle('activo', grafoArea === 'auxiliar');
    const nombres = (grafoDatos && grafoDatos.nombres) || {};
    document.getElementById('grafoNombrePrincipal').value =
        nombres.principal || 'Grafo 1';
    document.getElementById('grafoNombreAuxiliar').value =
        nombres.auxiliar || 'Grafo 2';
}

/** Refresca toda la vista de grafos con el estado recibido. */
function grafoPintar() {
    grafoSincronizarPestanas();
    if (grafoEsDosGrafos()) {
        grafoPintarPaneles(false);
        const grafos = grafoDatos.grafos || {};
        grafoDibujar(grafos.principal || { v: [], a: [] }, false,
            grafoOpcionesArea('principal'));
        grafoDibujar(grafos.auxiliar || { v: [], a: [] }, false,
            grafoOpcionesArea('auxiliar'));
        grafoPintarResultado(grafoDatos.resultado);
        grafoPintarResultadoGrafo(grafoDatos.resultado);
        return;
    }
    const actual = grafoParaDibujar();
    grafoPintarPaneles(actual.esResultado);
    grafoDibujar(actual.grafo, actual.esResultado);
    grafoPintarResultado(grafoDatos.resultado);
    grafoPintarResultadoGrafo(null);
}

/** Dibuja el grafo con SVG para las aristas y nodos absolutos. */
function grafoDibujar(grafo, esResultado, opciones) {
    const cfg = opciones || {};
    const visual = document.getElementById(cfg.visualId || 'grafoVisual');
    const marco = document.getElementById(cfg.marcoId || 'grafoMarco');
    const area = cfg.area || grafoArea;
    const editable = !esResultado && cfg.editable !== false;
    const redibujar = () => grafoDibujar(grafo, esResultado, cfg);
    visual.innerHTML = '';
    const vertices = grafo.v || [];
    const aristas = grafo.a || [];
    if (vertices.length === 0) {
        visual.textContent = '(el lienzo está vacío: genere o agregue vértices)';
        document.getElementById('grafoZoomEtiqueta').textContent = 'Encajar';
        return;
    }

    const resultado = grafoDatos.resultado || {};
    const resaltadosV = new Set((resultado.resaltados && resultado.resaltados.vertices) || []);
    const resaltadosA = new Set((resultado.resaltados && resultado.resaltados.aristas) || []);
    const colores = resultado.colores || {};

    const PAD = 70;
    const ANCHO_NODO = 56;
    const ALTO_NODO = 56;
    const RADIO_NODO = ANCHO_NODO / 2;
    let minX = Infinity;
    let minY = Infinity;
    let maxX = -Infinity;
    let maxY = -Infinity;
    vertices.forEach((vertice) => {
        const x = Number.isFinite(vertice.x) ? vertice.x : 0;
        const y = Number.isFinite(vertice.y) ? vertice.y : 0;
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
    });
    const ancho = Math.max(460, maxX - minX + ANCHO_NODO + PAD * 2);
    const alto = Math.max(320, maxY - minY + ALTO_NODO + PAD * 2);
    const offsetX = PAD - minX;
    const offsetY = PAD - minY;
    const posiciones = {};
    vertices.forEach((vertice) => {
        posiciones[vertice.n] = {
            x: offsetX + (Number.isFinite(vertice.x) ? vertice.x : 0),
            y: offsetY + (Number.isFinite(vertice.y) ? vertice.y : 0)
        };
    });
    const centro = (nombre) => ({
        x: posiciones[nombre].x + ANCHO_NODO / 2,
        y: posiciones[nombre].y + ALTO_NODO / 2
    });

    const escala = grafoObtenerEscala(marco, ancho, alto);
    const zoom = document.createElement('div');
    zoom.className = 'arbol-zoom';
    zoom.style.width = Math.round(ancho * escala) + 'px';
    zoom.style.height = Math.round(alto * escala) + 'px';
    zoom.style.transform = 'scale(' + escala + ')';
    const anchoMarco = Math.max(marco.clientWidth || 600, 100);
    const altoMarco = Math.max(marco.clientHeight || 400, 100);
    zoom.style.marginLeft = Math.max(0, Math.round((anchoMarco - ancho * escala) / 2)) + 'px';
    zoom.style.marginTop = Math.max(0, Math.round((altoMarco - alto * escala) / 2)) + 'px';

    const lienzo = document.createElement('div');
    lienzo.className = 'grafo-lienzo';
    lienzo.style.width = ancho + 'px';
    lienzo.style.height = alto + 'px';

    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arbol-lineas');
    svg.setAttribute('width', ancho);
    svg.setAttribute('height', alto);

    const idPunta = cfg.markerId || 'grafoPunta';
    let defs = null;
    if (grafo.dirigido) {
        defs = document.createElementNS('http://www.w3.org/2000/svg', 'defs');
        const marker = document.createElementNS('http://www.w3.org/2000/svg', 'marker');
        marker.setAttribute('id', idPunta);
        marker.setAttribute('viewBox', '0 0 10 10');
        marker.setAttribute('refX', '9');
        marker.setAttribute('refY', '5');
        marker.setAttribute('markerWidth', '6');
        marker.setAttribute('markerHeight', '6');
        marker.setAttribute('orient', 'auto');
        const punta = document.createElementNS('http://www.w3.org/2000/svg', 'path');
        punta.setAttribute('d', 'M 0 0 L 10 5 L 0 10 z');
        punta.setAttribute('class', 'grafo-flecha');
        marker.appendChild(punta);
        defs.appendChild(marker);
        svg.appendChild(defs);
    }

    aristas.forEach((arista, indice) => {
        const a = posiciones[arista.v1];
        const b = posiciones[arista.v2];
        if (!a || !b) {
            return;
        }
        const resaltada = resaltadosA.has(indice);
        const colorManual = grafoColorDe(colores['e:' + arista.n]);
        let forma;
        if (arista.v1 === arista.v2) {
            const c = centro(arista.v1);
            forma = document.createElementNS('http://www.w3.org/2000/svg', 'path');
            forma.setAttribute('d', 'M ' + (c.x + 20) + ' ' + (c.y - 20)
                + ' Q ' + (c.x + 86) + ' ' + (c.y - 76)
                + ' ' + (c.x + 26) + ' ' + (c.y + 10));
            forma.setAttribute('fill', 'none');
        } else {
            const desde = centro(arista.v1);
            const hasta = centro(arista.v2);
            const recortado = grafoRecortar(desde.x, desde.y, hasta.x, hasta.y,
                    RADIO_NODO);
            forma = document.createElementNS('http://www.w3.org/2000/svg', 'line');
            forma.setAttribute('x1', recortado.x1);
            forma.setAttribute('y1', recortado.y1);
            forma.setAttribute('x2', recortado.x2);
            forma.setAttribute('y2', recortado.y2);
        }
        forma.setAttribute('class', 'grafo-linea'
            + (resaltada ? ' resaltada' : ''));
        if (colorManual) {
            // El estilo en línea gana sobre .grafo-linea.resaltada del CSS.
            forma.style.stroke = colorManual;
        }
        forma.style.pointerEvents = 'stroke';
        forma.addEventListener('click', (evento) => {
            evento.stopPropagation();
            if (!editable) {
                return;
            }
            grafoArea = area;
            grafoSeleccion = { tipo: 'arista', nombre: arista.n };
            redibujar();
        });
        svg.appendChild(forma);

        if (grafo.dirigido && arista.v1 !== arista.v2) {
            let idPuntaArista = idPunta;
            if (colorManual && defs) {
                idPuntaArista = idPunta + '-' + indice;
                const marcador = document.createElementNS(
                        'http://www.w3.org/2000/svg', 'marker');
                marcador.setAttribute('id', idPuntaArista);
                marcador.setAttribute('viewBox', '0 0 10 10');
                marcador.setAttribute('refX', '9');
                marcador.setAttribute('refY', '5');
                marcador.setAttribute('markerWidth', '6');
                marcador.setAttribute('markerHeight', '6');
                marcador.setAttribute('orient', 'auto');
                const puntaArista = document.createElementNS(
                        'http://www.w3.org/2000/svg', 'path');
                puntaArista.setAttribute('d', 'M 0 0 L 10 5 L 0 10 z');
                puntaArista.setAttribute('class', 'grafo-flecha');
                puntaArista.style.fill = colorManual;
                marcador.appendChild(puntaArista);
                defs.appendChild(marcador);
            }
            forma.setAttribute('marker-end', 'url(#' + idPuntaArista + ')');
        }
        const etiqueta = document.createElementNS('http://www.w3.org/2000/svg', 'text');
        etiqueta.setAttribute('class', 'grafo-etiqueta');
        etiqueta.setAttribute('x', (posiciones[arista.v1].x + posiciones[arista.v2].x
            + ANCHO_NODO) / 2);
        etiqueta.setAttribute('y', (posiciones[arista.v1].y + posiciones[arista.v2].y
            + ALTO_NODO) / 2 - 8);
        etiqueta.textContent = arista.n + (Number(arista.p) !== 1
            ? ' (' + Number(arista.p) + ')' : '');
        svg.appendChild(etiqueta);
    });
    lienzo.appendChild(svg);

    vertices.forEach((vertice) => {
        const pos = posiciones[vertice.n];
        const nodo = document.createElement('div');
        nodo.className = 'grafo-nodo';
        nodo.style.left = pos.x + 'px';
        nodo.style.top = pos.y + 'px';
        nodo.textContent = vertice.n;
        nodo.title = vertice.n + ' — doble clic para renombrar';
        if (resaltadosV.has(vertice.n)) {
            nodo.classList.add('resaltado');
        }
        const colorManual = grafoColorDe(colores[vertice.n]);
        if (colorManual) {
            nodo.style.background = colorManual;
            nodo.style.borderColor = colorManual;
            nodo.style.color = '#ffffff';
        }
        if (grafoSeleccion && grafoSeleccion.tipo === 'vertice'
                && grafoSeleccion.nombre === vertice.n) {
            nodo.classList.add('seleccionado');
        }
        if (grafoPendienteOrigen && grafoPendienteOrigen.area === area
                && grafoPendienteOrigen.nombre === vertice.n) {
            nodo.classList.add('pendiente');
        }
        if (editable) {
            nodo.addEventListener('click', (evento) => {
                evento.stopPropagation();
                grafoArea = area;
                grafoSincronizarPestanas();
                if (evento.ctrlKey) {
                    grafoControlClic(vertice.n);
                    return;
                }
                grafoSeleccion = { tipo: 'vertice', nombre: vertice.n };
                redibujar();
            });
            nodo.addEventListener('dblclick', (evento) => {
                evento.stopPropagation();
                grafoRenombrarVertice(vertice.n);
            });
            nodo.addEventListener('mousedown', (evento) => {
                if (evento.button !== 0) {
                    return;
                }
                evento.preventDefault();
                grafoArrastre = {
                    nombre: vertice.n,
                    inicioX: evento.clientX,
                    inicioY: evento.clientY,
                    x: vertice.x || 0,
                    y: vertice.y || 0,
                    escala: escala,
                    nodo: nodo,
                    movido: false
                };
            });
        }
        lienzo.appendChild(nodo);
    });

    zoom.appendChild(lienzo);
    visual.appendChild(zoom);
}

/** Acorta la línea para que no tape el círculo del vértice. */
function grafoRecortar(x1, y1, x2, y2, radio) {
    const dx = x2 - x1;
    const dy = y2 - y1;
    const distancia = Math.hypot(dx, dy) || 1;
    const ux = dx / distancia;
    const uy = dy / distancia;
    return {
        x1: x1 + ux * radio,
        y1: y1 + uy * radio,
        x2: x2 - ux * radio,
        y2: y2 - uy * radio
    };
}

/** Traduce el índice de color del resultado a un color hexadecimal. */
function grafoColorDe(indice) {
    if (indice === undefined || indice === null) {
        return null;
    }
    return GRAFO_COLORES[Number(indice) % GRAFO_COLORES.length];
}

/** Escala de dibujo, con el mismo comportamiento que el árbol de Huffman. */
function grafoObtenerEscala(marco, ancho, alto) {
    let escala;
    if (grafoZoomAuto) {
        const anchoMarco = Math.max(marco.clientWidth || 600, 100) - 28;
        const altoMarco = Math.max(marco.clientHeight || 400, 100) - 28;
        escala = Math.min(anchoMarco / ancho, altoMarco / alto, 1.25);
    } else {
        escala = grafoEscala;
    }
    escala = Math.max(GRAFO_ESCALA_MIN, Math.min(GRAFO_ESCALA_MAX, escala));
    grafoEscala = escala;
    document.getElementById('grafoZoomEtiqueta').textContent = Math.round(escala * 100) + ' %';
    return escala;
}

/** Ctrl+clic: primer vértice como origen, segundo como destino. */
function grafoControlClic(nombre) {
    if (!grafoPendienteOrigen || grafoPendienteOrigen.area !== grafoArea) {
        grafoPendienteOrigen = { area: grafoArea, nombre: nombre };
        grafoMensaje('Origen ' + nombre + ' seleccionado. Haga Ctrl+clic en el destino.', false);
        grafoDibujar(grafoActual(), false, grafoOpcionesArea(grafoArea));
        return;
    }
    const origen = grafoPendienteOrigen.nombre;
    grafoPendienteOrigen = null;
    const sugerido = 'e' + grafoActual().a.length;
    const nombreArista = prompt('Nombre de la arista:', sugerido);
    if (!nombreArista) {
        return;
    }
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: 'arista',
        nombre: nombreArista,
        origen: origen,
        destino: nombre,
        peso: document.getElementById('grafoPeso').value || '1'
    });
}

/** Secciones plegables usadas por los resultados de conjuntos. */
const GRAFO_SECCIONES_RESULTADOS = {
    'Conjuntos dominantes': [
        { clave: 'Número de Dominación γ(G):', titulo: 'Resumen', abierto: true },
        { clave: 'Conjuntos Dominantes Mínimos (γ):', titulo: 'Mínimos (γ)', abierto: true },
        { clave: 'Independientes (i):', titulo: 'Independientes', abierto: false },
        { clave: 'Conexos:', titulo: 'Conexos', abierto: false },
        { clave: 'Totales:', titulo: 'Totales', abierto: false },
        {
            clave: 'Todos los Conjuntos Dominantes Encontrados:',
            titulo: 'Todos los dominantes',
            abierto: false
        }
    ],
    'Independencia de vértices': [
        { clave: 'Número de Independencia α(G):', titulo: 'Resumen', abierto: true },
        {
            clave: 'Conjuntos Independientes Máximos:',
            titulo: 'Máximos (α)',
            abierto: true
        },
        {
            clave: 'Conjuntos Independientes Maximales:',
            titulo: 'Maximales',
            abierto: false
        },
        {
            clave: 'Conjuntos Dominantes (Muestra):',
            titulo: 'Dominantes (muestra)',
            abierto: false
        }
    ],
    'Independencia de aristas': [
        { clave: "Número de Independencia α'(G):", titulo: 'Resumen', abierto: true },
        { clave: 'Conjuntos Máximos:', titulo: "Máximos (α')", abierto: true },
        { clave: 'Conjuntos Maximales:', titulo: 'Maximales', abierto: false }
    ]
};

/** Organiza los resultados de conjuntos en secciones plegables. */
function grafoPintarLineasAgrupadas(caja, resultado) {
    const secciones = GRAFO_SECCIONES_RESULTADOS[resultado.titulo];
    if (!secciones) {
        return false;
    }
    const grupos = [];
    (resultado.lineas || []).forEach((linea) => {
        const definicion = secciones.find((seccion) =>
            linea.startsWith(seccion.clave));
        if (definicion) {
            grupos.push({ definicion, lineas: [] });
            return;
        }
        const grupo = grupos.length
            ? grupos[grupos.length - 1]
            : { definicion: secciones[0], lineas: [] };
        if (!grupos.length) {
            grupos.push(grupo);
        }
        if (linea.trim() !== (resultado.mensaje || '').trim()) {
            grupo.lineas.push(linea);
        }
    });
    grupos.forEach((grupo) => {
        if (grupo.definicion.titulo === 'Resumen' && grupo.lineas.length === 0) {
            return;
        }
        const detalles = document.createElement('details');
        detalles.className = 'grafo-resultado-seccion';
        detalles.open = grupo.definicion.abierto;
        const sumario = document.createElement('summary');
        const etiqueta = document.createElement('span');
        etiqueta.textContent = grupo.definicion.titulo;
        const conteo = document.createElement('span');
        conteo.className = 'grafo-seccion-conteo';
        const cantidad = grupo.lineas.filter((linea) =>
            linea.trim() !== 'No existe').length;
        conteo.textContent = grupo.definicion.titulo === 'Resumen'
            ? '' : String(cantidad);
        sumario.append(etiqueta, conteo);
        detalles.appendChild(sumario);
        grupo.lineas.forEach((linea) => {
            const parrafo = document.createElement('div');
            parrafo.className = 'grafo-resultado-linea';
            parrafo.textContent = linea;
            detalles.appendChild(parrafo);
        });
        caja.appendChild(detalles);
    });
    return true;
}

/** Secciones del procedimiento de conjuntos dominantes. */
const GRAFO_SECCIONES_PASOS_DOMINANTES = [
    { clave: 'Definición:', titulo: 'Resumen', abierto: true },
    { clave: 'Enumeración:', titulo: 'Resumen', abierto: true },
    { clave: 'Mínimos (γ):', titulo: 'Mínimos (γ)', abierto: true },
    { clave: 'Independientes:', titulo: 'Independientes', abierto: false },
    { clave: 'Conexos:', titulo: 'Conexos', abierto: false },
    { clave: 'Totales:', titulo: 'Totales', abierto: false },
    { clave: 'Todos los dominantes:', titulo: 'Todos los dominantes', abierto: false }
];

/** Organiza los pasos de dominantes en las mismas secciones del resultado. */
function grafoPintarPasosDominantes(contenedor, resultado) {
    if (resultado.titulo !== 'Conjuntos dominantes'
            || !(resultado.pasos || []).length) {
        return false;
    }
    const grupos = [];
    (resultado.pasos || []).slice(-100).forEach((paso) => {
        const definicion = GRAFO_SECCIONES_PASOS_DOMINANTES.find((seccion) =>
            (paso.descripcion || '').startsWith(seccion.clave))
            || (grupos.length ? grupos[grupos.length - 1].definicion
                    : GRAFO_SECCIONES_PASOS_DOMINANTES[0]);
        let grupo = grupos.find((actual) =>
            actual.definicion.titulo === definicion.titulo);
        if (!grupo) {
            grupo = { definicion, pasos: [] };
            grupos.push(grupo);
        }
        grupo.pasos.push(paso);
    });
    grupos.forEach((grupo) => {
        const detalles = document.createElement('details');
        detalles.className = 'grafo-resultado-seccion';
        detalles.open = grupo.definicion.abierto;
        const sumario = document.createElement('summary');
        const etiqueta = document.createElement('span');
        etiqueta.textContent = grupo.definicion.titulo;
        const conteo = document.createElement('span');
        conteo.className = 'grafo-seccion-conteo';
        conteo.textContent = String(grupo.pasos.length);
        sumario.append(etiqueta, conteo);
        detalles.appendChild(sumario);
        grupo.pasos.forEach((paso) => {
            const bloque = document.createElement('div');
            bloque.className = 'paso';
            const titulo = document.createElement('strong');
            titulo.textContent = 'Paso ' + paso.numero + ' — ';
            bloque.appendChild(titulo);
            bloque.appendChild(document.createTextNode(paso.descripcion || ''));
            detalles.appendChild(bloque);
        });
        contenedor.appendChild(detalles);
    });
    return true;
}

/** Dibuja el reporte, los pasos y las matrices del último resultado. */
function grafoPintarResultado(resultado) {
    const caja = document.getElementById('grafoResultado');
    const pasos = document.getElementById('grafoListaPasos');
    const matrices = document.getElementById('grafoMatrices');
    pasos.innerHTML = '';
    matrices.innerHTML = '';
    caja.textContent = '';
    caja.classList.toggle('error', Boolean(resultado) && resultado.tipo === 'error');
    if (!resultado) {
        caja.textContent = 'Seleccione una operación.';
        return;
    }
    const resumen = document.createElement('strong');
    resumen.textContent = (resultado.titulo ? resultado.titulo + ': ' : '')
        + (resultado.mensaje || '');
    caja.appendChild(resumen);
    if (!grafoPintarLineasAgrupadas(caja, resultado)) {
        (resultado.lineas || []).forEach((linea) => {
            const parrafo = document.createElement('div');
            parrafo.className = 'grafo-resultado-linea';
            parrafo.textContent = linea;
            caja.appendChild(parrafo);
        });
    }
    const pasosParaPintar = (resultado.pasos || []).slice();
    if (pasosParaPintar.length === 0) {
        pasosParaPintar.push({
            numero: 1,
            descripcion: (resultado.titulo ? resultado.titulo + ': ' : '')
                + (resultado.mensaje || 'Acción ejecutada correctamente.')
        });
    }
    if (!grafoPintarPasosDominantes(pasos, resultado)) {
        pasosParaPintar.slice(-100).forEach((paso) => {
            const bloque = document.createElement('div');
            bloque.className = 'paso';
            const titulo = document.createElement('strong');
            titulo.textContent = 'Paso ' + paso.numero + ' — ';
            bloque.appendChild(titulo);
            bloque.appendChild(document.createTextNode(paso.descripcion));
            pasos.appendChild(bloque);
        });
    }
    (resultado.matrices || []).forEach((matriz) => {
        const tarjeta = document.createElement('div');
        tarjeta.className = 'grafo-matriz-tarjeta';
        const titulo = document.createElement('h4');
        titulo.textContent = matriz.titulo;
        tarjeta.appendChild(titulo);
        const tabla = document.createElement('table');
        tabla.className = 'grafo-tabla';
        const cabecera = document.createElement('tr');
        const esquina = document.createElement('th');
        esquina.className = 'grafo-esquina';
        cabecera.appendChild(esquina);
        (matriz.columnas || []).forEach((columna) => {
            const th = document.createElement('th');
            th.textContent = columna;
            cabecera.appendChild(th);
        });
        const thead = document.createElement('thead');
        thead.appendChild(cabecera);
        tabla.appendChild(thead);
        const tbody = document.createElement('tbody');
        (matriz.valores || []).forEach((fila, i) => {
            const tr = document.createElement('tr');
            const th = document.createElement('th');
            th.textContent = (matriz.filas && matriz.filas[i]) || '';
            tr.appendChild(th);
            fila.forEach((valor) => {
                const td = document.createElement('td');
                td.textContent = valor;
                tr.appendChild(td);
            });
            tbody.appendChild(tr);
        });
        tabla.appendChild(tbody);
        tarjeta.appendChild(tabla);
        matrices.appendChild(tarjeta);
    });
}

/** Dibuja el grafo devuelto por una operación de 2 grafos, si lo hay. */
function grafoPintarResultadoGrafo(resultado) {
    const caja = document.getElementById('grafoResultadoGrafo');
    const visual = document.getElementById('grafoVisualResultado');
    const grafos = resultado && resultado.grafo && resultado.grafo.v;
    if (!grafoEsDosGrafos() || !resultado || resultado.tipo !== 'grafo'
            || !grafos || grafos.length === 0) {
        caja.hidden = true;
        visual.innerHTML = '';
        return;
    }
    caja.hidden = false;
    document.getElementById('grafoResultadoGrafoTitulo').textContent =
        'Grafo resultante: ' + (resultado.titulo || 'operación');
    grafoDibujar(resultado.grafo, true, {
        visualId: 'grafoVisualResultado',
        marcoId: 'grafoMarcoResultado',
        markerId: 'grafoPuntaResultado',
        area: 'resultado'
    });
}

// --- Controles del editor ---

function grafoValorCantidad() {
    return document.getElementById('grafoCantidad').value.trim();
}

function grafoGenerar() {
    const cantidad = grafoValorCantidad();
    if (!/^\d+$/.test(cantidad)) {
        grafoMensaje('Escriba la cantidad de vértices que desea generar.', true);
        return;
    }
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: 'generar',
        cantidad: cantidad,
        tipo: document.getElementById('grafoTipoNombre').value
    });
}

/** Devuelve A, B, ..., Z, AA... para un índice empezando en 1. */
function grafoNombreLetra(indice) {
    let nombre = '';
    let valor = indice;
    while (valor > 0) {
        valor--;
        nombre = String.fromCharCode(65 + (valor % 26)) + nombre;
        valor = Math.floor(valor / 26);
    }
    return nombre;
}

function grafoAgregarVertice() {
    const total = grafoActual().v.length;
    const tipo = document.getElementById('grafoTipoNombre').value;
    const nombre = document.getElementById('grafoNombreVertice').value.trim()
        || (tipo === 'letras' ? grafoNombreLetra(total + 1) : String(total + 1));
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea, accion: 'vertice', nombre: nombre,
        x: 80 + (total % 5) * 140,
        y: 80 + Math.floor(total / 5) * 120
    });
    document.getElementById('grafoNombreVertice').value = '';
}

function grafoAgregarArista() {
    const nombre = document.getElementById('grafoNombreArista').value.trim()
        || 'e' + grafoActual().a.length;
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: 'arista',
        nombre: nombre,
        origen: document.getElementById('grafoOrigen').value.trim(),
        destino: document.getElementById('grafoDestino').value.trim(),
        peso: document.getElementById('grafoPeso').value || '1'
    });
    document.getElementById('grafoNombreArista').value = '';
}

function grafoRenombrarVertice(anterior) {
    const nuevo = prompt('Nuevo nombre:', anterior);
    if (!nuevo || nuevo === anterior) {
        return;
    }
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea, accion: 'renombrar', nombre: anterior, nuevo: nuevo
    });
}

function grafoRenombrarSeleccion() {
    if (!grafoSeleccion || grafoSeleccion.tipo !== 'vertice') {
        grafoMensaje('Seleccione un vértice para renombrarlo.', true);
        return;
    }
    grafoRenombrarVertice(grafoSeleccion.nombre);
}

function grafoEliminarSeleccion() {
    if (!grafoSeleccion) {
        grafoMensaje('Seleccione un vértice o una arista en el lienzo.', true);
        return;
    }
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: grafoSeleccion.tipo === 'vertice' ? 'eliminarVertice' : 'eliminarArista',
        nombre: grafoSeleccion.nombre
    }).then(() => { grafoSeleccion = null; });
}

async function grafoGuardar() {
    try {
        const datos = await grafoApi('/api/grafos/exportar', { cual: grafoArea });
        const contenido = JSON.stringify(JSON.parse(datos.json), null, 2);
        const enlace = document.createElement('a');
        enlace.href = URL.createObjectURL(new Blob([contenido],
            { type: 'application/json' }));
        enlace.download = 'grafo-' + grafoArea + '.json';
        enlace.click();
        URL.revokeObjectURL(enlace.href);
        grafoMensaje('Grafo guardado correctamente.', false);
    } catch (error) {
        grafoMostrarError(error);
    }
}

function grafoCargarArchivo(evento) {
    const archivo = evento.target.files[0];
    if (!archivo) {
        return;
    }
    const lector = new FileReader();
    lector.onload = () => grafoAccion('/api/grafos/cargar', {
        cual: grafoArea, json: lector.result
    }, 'Grafo cargado correctamente.');
    lector.onerror = () => grafoMensaje('No se pudo leer el archivo.', true);
    lector.readAsText(archivo);
    evento.target.value = '';
}

// --- Operaciones, algoritmos y análisis ---

function grafoCampoObligatorio(id, mensaje) {
    const valor = document.getElementById(id).value.trim();
    if (!valor) {
        throw new Error(mensaje);
    }
    return valor;
}

function grafoEjecutarOperacion() {
    grafoArea = 'principal';
    const operacion = document.getElementById('grafoOperacion').value;
    const parametros = { operacion: operacion };
    try {
        if (operacion === 'fusion') {
            parametros.v1 = grafoCampoObligatorio('grafoNombreVertice',
                'Escriba el primer vértice.');
            parametros.v2 = grafoCampoObligatorio('grafoNombreVertice2',
                'Escriba el segundo vértice.');
        } else if (operacion === 'eliminarVertice') {
            parametros.nombre = grafoCampoObligatorio('grafoNombreVertice',
                'Escriba el nombre del vértice.');
        } else if (operacion === 'contraccion'
                || operacion === 'eliminarArista') {
            parametros.nombre = grafoCampoObligatorio('grafoNombreArista',
                'Escriba el nombre del elemento.');
        } else if (operacion === 'adicion') {
            parametros.nombre = grafoCampoObligatorio('grafoNombreArista',
                'Escriba el nombre de la arista.');
            parametros.origen = grafoCampoObligatorio('grafoOrigen', 'Escriba el origen.');
            parametros.destino = grafoCampoObligatorio('grafoDestino', 'Escriba el destino.');
            parametros.peso = document.getElementById('grafoPeso').value || '1';
        }
        grafoAccion('/api/grafos/operacion', parametros);
    } catch (error) {
        grafoMostrarError(error);
    }
}

/** Todas las operaciones trabajan sobre el mismo grafo compartido. */
function grafoAreaPorAlgoritmo() {
    return 'principal';
}

function grafoEjecutarAlgoritmo() {
    const algoritmo = document.getElementById('grafoAlgoritmo').value;
    grafoArea = grafoAreaPorAlgoritmo(algoritmo);
    grafoAccion('/api/grafos/algoritmo', {
        algoritmo: algoritmo,
        origen: document.getElementById('grafoAlgoritmoOrigen').value.trim(),
        destino: document.getElementById('grafoAlgoritmoDestino').value.trim(),
        k: document.getElementById('grafoK').value || '0'
    });
}

function grafoEjecutarArbol() {
    const algoritmo = document.getElementById('grafoArbol').value;
    grafoArea = grafoAreaPorAlgoritmo(algoritmo);
    grafoAccion('/api/grafos/algoritmo', { algoritmo: algoritmo });
}

function grafoEjecutarMatriz() {
    grafoArea = 'principal';
    grafoAccion('/api/grafos/matriz', {
        tipo: document.getElementById('grafoMatriz').value
    });
}

function grafoEjecutarAnalisis(nombre) {
    grafoArea = 'principal';
    grafoAccion('/api/grafos/analisis', { analisis: nombre });
}

function grafoColorManual() {
    if (!grafoSeleccion) {
        grafoMensaje('Seleccione un vértice o arista en el lienzo.', true);
        return;
    }
    const objeto = grafoSeleccion.tipo === 'arista'
        ? 'e:' + grafoSeleccion.nombre : grafoSeleccion.nombre;
    grafoAccion('/api/grafos/analisis', {
        analisis: 'manual',
        objeto: objeto,
        color: document.getElementById('grafoColor').value
    }, 'Color aplicado.');
}

function grafoZoomMenos() {
    grafoZoomAuto = false;
    grafoEscala = Math.max(GRAFO_ESCALA_MIN, Math.round(grafoEscala * 0.8 * 100) / 100);
    grafoPintar();
}

function grafoZoomMas() {
    grafoZoomAuto = false;
    grafoEscala = Math.min(GRAFO_ESCALA_MAX, Math.round(grafoEscala * 1.25 * 100) / 100);
    grafoPintar();
}

function grafoZoomEncajar() {
    grafoZoomAuto = true;
    grafoPintar();
}

// --- Registro de eventos del módulo ---

/** Aplica un módulo del menú de grafos sobre el grafo compartido. */
function grafoAplicarCategoria(categoria) {
    grafoCategoria = categoria;
    if (categoria === 'operaciones') {
        grafoGrupoOperaciones = 'uno';
    }
    grafoArea = 'principal';
    grafoSeleccion = null;
    grafoPendienteOrigen = null;
}

/** Selecciona un módulo del menú de grafos y refresca la vista de trabajo. */
function grafoSeleccionarCategoria(categoria) {
    grafoAplicarCategoria(categoria);
    grafoPintar();
}

document.querySelectorAll('[data-grafocategoria]').forEach((boton) => {
    boton.addEventListener('click', () => {
        const categoria = boton.dataset.grafocategoria;
        if (categoria === 'algoritmos') {
            navegarA('vista-grafos-algoritmos', ['Grafos', 'Algoritmos']);
        } else if (categoria === 'arboles') {
            navegarA('vista-grafos-arboles', ['Grafos', 'Árboles']);
        } else if (categoria === 'operaciones') {
            navegarA('vista-grafos-operaciones', ['Grafos', 'Operaciones']);
        } else if (categoria === 'coloreado') {
            navegarA('vista-grafos-coloreado', ['Grafos', 'Coloreado']);
        } else {
            grafoAbrir(categoria);
        }
    });
});

document.querySelectorAll('[data-grafaalgoritmo]').forEach((boton) => {
    boton.addEventListener('click', () => {
        grafoAbrirAlgoritmo(boton.dataset.grafaalgoritmo);
    });
});

document.querySelectorAll('[data-grafaarbol]').forEach((boton) => {
    boton.addEventListener('click', () => {
        grafoAbrirArbol(boton.dataset.grafaarbol);
    });
});

document.querySelectorAll('[data-grafacoloreado]').forEach((boton) => {
    boton.addEventListener('click', () => {
        grafoAbrirColoreado(boton.dataset.grafacoloreado);
    });
});

document.querySelectorAll('[data-grafogrupo]').forEach((boton) => {
    boton.addEventListener('click', () => {
        const grupo = boton.dataset.grafogrupo;
        const dos = grupo === 'dos';
        grafoGrupoOperaciones = dos ? 'dos' : 'uno';
        navegarA(dos ? 'vista-grafos-operaciones-dos'
                : 'vista-grafos-operaciones-uno',
                ['Grafos', 'Operaciones',
                    dos ? 'Operaciones de 2 grafos' : 'Operaciones de 1 grafo']);
    });
});

document.querySelectorAll('[data-grafoperacion]').forEach((boton) => {
    boton.addEventListener('click', () => {
        grafoAbrirOperacion(boton.dataset.grafoperacion);
    });
});

/** Aplica el nombre visible de uno de los dos grafos de trabajo. */
function grafoNombrar(area) {
    const id = area === 'auxiliar' ? 'grafoNombreAuxiliar' : 'grafoNombrePrincipal';
    grafoAccion('/api/grafos/editar', {
        cual: area,
        accion: 'nombrar',
        nombre: document.getElementById(id).value.trim()
    });
}

/** Elige qué grafos de los dos se editará con la barra superior. */
function grafoSeleccionarArea(area) {
    grafoArea = area;
    grafoSeleccion = null;
    grafoSincronizarPestanas();
    grafoMensaje('Editando ' + (area === 'auxiliar' ? 'Grafo 2' : 'Grafo 1') + '.', false);
}

document.querySelectorAll('#grafoNombrePrincipal, #grafoNombreAuxiliar')
    .forEach((campo) => {
        campo.addEventListener('keydown', (evento) => {
            if (evento.key === 'Enter') {
                evento.preventDefault();
                grafoNombrar(campo.id === 'grafoNombreAuxiliar'
                    ? 'auxiliar' : 'principal');
            }
        });
    });
document.getElementById('grafoBtnNombrePrincipal').addEventListener('click',
    () => grafoNombrar('principal'));
document.getElementById('grafoBtnNombreAuxiliar').addEventListener('click',
    () => grafoNombrar('auxiliar'));
document.getElementById('grafoBtnUsarPrincipal').addEventListener('click',
    () => grafoSeleccionarArea('principal'));
document.getElementById('grafoBtnUsarAuxiliar').addEventListener('click',
    () => grafoSeleccionarArea('auxiliar'));

document.getElementById('grafoBtnGenerar').addEventListener('click', grafoGenerar);
document.getElementById('grafoBtnVertice').addEventListener('click', grafoAgregarVertice);
document.getElementById('grafoBtnArista').addEventListener('click', grafoAgregarArista);
document.getElementById('grafoBtnRenombrar').addEventListener('click', grafoRenombrarSeleccion);
document.getElementById('grafoBtnEliminar').addEventListener('click', grafoEliminarSeleccion);
document.getElementById('grafoBtnLimpiar').addEventListener('click', () => {
    grafoAccion('/api/grafos/editar', { cual: grafoArea, accion: 'limpiar' });
});
document.getElementById('grafoBtnDirigido').addEventListener('click', () => {
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: 'dirigido',
        valor: document.getElementById('grafoDirigido').checked ? '1' : '0'
    });
});
document.getElementById('grafoBtnGuardar').addEventListener('click', grafoGuardar);
document.getElementById('grafoBtnPdf').addEventListener('click', async () => {
    try {
        const respuesta = await fetch('/api/grafos/pdf?cual='
            + encodeURIComponent(grafoArea), { method: 'POST' });
        if (!respuesta.ok) {
            throw new Error('El servidor respondió ' + respuesta.status);
        }
        const enlace = document.createElement('a');
        enlace.href = URL.createObjectURL(await respuesta.blob());
        enlace.download = 'grafo-' + grafoArea + '.pdf';
        enlace.click();
        URL.revokeObjectURL(enlace.href);
        grafoMensaje('PDF guardado correctamente.', false);
    } catch (error) {
        grafoMostrarError(error);
    }
});
document.getElementById('grafoBtnCargar').addEventListener('click', () => {
    document.getElementById('grafoArchivo').click();
});
document.getElementById('grafoArchivo').addEventListener('change', grafoCargarArchivo);
document.getElementById('grafoBtnCirculo').addEventListener('click', () => {
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea, accion: 'disponer', circulo: '1'
    });
});
document.getElementById('grafoBtnMalla').addEventListener('click', () => {
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea, accion: 'disponer', circulo: '0'
    });
});

function grafoActualizarCamposAlgoritmo() {
    const algoritmo = document.getElementById('grafoAlgoritmo').value;
    // El algoritmo ya viene elegido desde los botones del menú.
    document.getElementById('grafoCampoAlgoritmo').hidden = true;
    document.getElementById('grafoCampoK').hidden = algoritmo !== 'floyd';
}

/** Ajusta el panel "Nombres" para las operaciones que lo requieren. */
function grafoActualizarCamposOperacion() {
    const esOperacion = grafoCategoria === 'operaciones';
    const operacion = document.getElementById('grafoOperacion').value;
    const esAdicion = esOperacion && operacion === 'adicion';
    const soloArista = esOperacion && operacion === 'eliminarArista';
    const contraccion = esOperacion && operacion === 'contraccion';
    const soloVertice = esOperacion && operacion === 'eliminarVertice';
    const fusion = esOperacion && operacion === 'fusion';
    // La adición se hace con el botón "Agregar arista" de la barra superior.
    if (esOperacion) {
        document.getElementById('grafoBtnOperacion').hidden = esAdicion;
        document.getElementById('grafoPanelOperaciones').hidden = esAdicion;
    } else {
        document.getElementById('grafoBtnOperacion').hidden = false;
    }
    document.getElementById('grafoCampoNombreVertice').hidden = soloArista;
    document.getElementById('grafoCampoNombreVertice2').hidden = !fusion;
    document.getElementById('grafoCampoNombreArista').hidden = soloVertice || fusion;
    // En fusión se usan los campos de vértices, no los genéricos Origen/Destino.
    document.getElementById('grafoCampoOrigen').hidden = fusion;
    document.getElementById('grafoCampoDestino').hidden = fusion;
    document.getElementById('grafoEtiquetaNombreVertice').textContent = fusion
        ? 'Primer vértice (obligatorio)'
        : soloVertice ? 'Nombre del vértice (obligatorio)'
        : 'Nombre del vértice (opcional)';
    document.getElementById('grafoNombreVertice').placeholder = fusion ? '1' : 'Automático';
    document.getElementById('grafoEtiquetaNombreArista').textContent =
        soloArista || contraccion || esAdicion
            ? 'Nombre de la arista (obligatorio)'
            : 'Nombre de la arista (opcional)';
}

/** El resultado siempre es visible; los pasos se abren sólo si se piden. */
document.getElementById('grafoBtnProcedimiento').addEventListener('click', () => {
    const procedimiento = document.getElementById('grafoProcedimiento');
    const boton = document.getElementById('grafoBtnProcedimiento');
    const mostrar = procedimiento.hidden;
    procedimiento.hidden = !mostrar;
    boton.textContent = mostrar ? 'Ocultar procedimiento' : 'Procedimiento';
    boton.setAttribute('aria-expanded', String(mostrar));
});

document.getElementById('grafoAlgoritmo').addEventListener('change', (evento) => {
    grafoArea = grafoAreaPorAlgoritmo(evento.target.value);
    grafoActualizarCamposAlgoritmo();
    grafoPintar();
});
document.getElementById('grafoArbol').addEventListener('change', (evento) => {
    grafoArea = grafoAreaPorAlgoritmo(evento.target.value);
    grafoPintar();
});
document.getElementById('grafoBtnAlgoritmo').addEventListener('click', grafoEjecutarAlgoritmo);
document.getElementById('grafoBtnArbol').addEventListener('click', grafoEjecutarArbol);
document.getElementById('grafoBtnOperacion').addEventListener('click', grafoEjecutarOperacion);
document.getElementById('grafoBtnMatriz').addEventListener('click', grafoEjecutarMatriz);
document.getElementById('grafoBtnColoreado').addEventListener('click', () => {
    grafoEjecutarAnalisis(document.getElementById('grafoColoreado').value);
});
document.getElementById('grafoBtnColorManual').addEventListener('click', grafoColorManual);
document.getElementById('grafoBtnIndVertices').addEventListener('click',
    () => grafoEjecutarAnalisis('independenciaVertices'));
document.getElementById('grafoBtnIndAristas').addEventListener('click',
    () => grafoEjecutarAnalisis('independenciaAristas'));
document.getElementById('grafoBtnDominantes').addEventListener('click', () => {
    grafoEjecutarAnalisis('dominantes');
});
document.getElementById('grafoBtnPareamiento').addEventListener('click', () => {
    grafoEjecutarAnalisis('pareamiento');
});
document.getElementById('grafoZoomMenos').addEventListener('click', grafoZoomMenos);
document.getElementById('grafoZoomMas').addEventListener('click', grafoZoomMas);
document.getElementById('grafoZoomEncajar').addEventListener('click', grafoZoomEncajar);
document.getElementById('grafoMarco').addEventListener('wheel', (evento) => {
    if (!evento.ctrlKey) {
        return;
    }
    evento.preventDefault();
    grafoZoomAuto = false;
    grafoEscala = evento.deltaY < 0
        ? Math.min(GRAFO_ESCALA_MAX, Math.round(grafoEscala * 1.15 * 100) / 100)
        : Math.max(GRAFO_ESCALA_MIN, Math.round(grafoEscala * 0.87 * 100) / 100);
    grafoPintar();
}, { passive: false });
document.getElementById('grafoMarco').addEventListener('dblclick', grafoZoomEncajar);
document.getElementById('grafoMarco').addEventListener('click', () => {
    if (grafoPendienteOrigen) {
        grafoPendienteOrigen = null;
        grafoPintar();
    }
});

document.addEventListener('mousemove', (evento) => {
    if (!grafoArrastre) {
        return;
    }
    const dx = (evento.clientX - grafoArrastre.inicioX) / grafoArrastre.escala;
    const dy = (evento.clientY - grafoArrastre.inicioY) / grafoArrastre.escala;
    if (Math.abs(dx) + Math.abs(dy) > 2) {
        grafoArrastre.movido = true;
        grafoArrastre.nodo.style.left = (grafoArrastre.x + dx + 70) + 'px';
        grafoArrastre.nodo.style.top = (grafoArrastre.y + dy + 70) + 'px';
        grafoArrastre.xFinal = grafoArrastre.x + dx;
        grafoArrastre.yFinal = grafoArrastre.y + dy;
    }
});

document.addEventListener('mouseup', () => {
    if (!grafoArrastre) {
        return;
    }
    const arrastre = grafoArrastre;
    grafoArrastre = null;
    if (!arrastre.movido) {
        return;
    }
    grafoAccion('/api/grafos/editar', {
        cual: grafoArea,
        accion: 'mover',
        nombre: arrastre.nombre,
        x: Math.round(arrastre.xFinal),
        y: Math.round(arrastre.yFinal)
    }).then(() => { grafoSeleccion = null; });
});
