package Model.grafos;

import java.util.ArrayList;
import java.util.List;

/**
 * Lector mínimo del formato JSON usado por el editor de grafos:
 * {"v":[{"n":"V1","x":100,"y":150}],"a":[{"n":"e1","v1":"V1","v2":"V2"}]}
 *
 * Es intencionalmente pequeño: el aplicativo no tiene librerías externas y
 * el JSON que llega siempre lo genera el propio navegador (JSON.stringify).
 */
public final class LectorJsonGrafo {

    private LectorJsonGrafo() {
    }

    public static Grafo leer(String json, boolean dirigido) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("El JSON del grafo está vacío.");
        }
        Grafo grafo = new Grafo(dirigido);
        String bloqueVertices = arreglo(json, "v");
        if (bloqueVertices == null) {
            throw new IllegalArgumentException(
                    "No se encontró una estructura de grafo compatible en el archivo JSON.");
        }
        for (String objeto : objetos(bloqueVertices)) {
            String nombre = campo(objeto, "n");
            double x = numero(campo(objeto, "x"));
            double y = numero(campo(objeto, "y"));
            if (nombre != null && !nombre.isBlank()) {
                grafo.agregarVertice(nombre, x, y);
            }
        }
        String bloqueAristas = arreglo(json, "a");
        if (bloqueAristas != null) {
            for (String objeto : objetos(bloqueAristas)) {
                String nombre = campo(objeto, "n");
                String v1 = campo(objeto, "v1");
                String v2 = campo(objeto, "v2");
                double peso = campo(objeto, "p") == null ? 1 : numero(campo(objeto, "p"));
                if (nombre != null && v1 != null && v2 != null) {
                    grafo.agregarArista(nombre, v1, v2, peso);
                }
            }
        }
        return grafo;
    }

    /** Extrae el contenido del arreglo asociado a una clave. */
    private static String arreglo(String json, String clave) {
        int posicion = buscarClave(json, clave);
        if (posicion < 0) {
            return null;
        }
        int inicio = json.indexOf('[', posicion);
        if (inicio < 0) {
            return null;
        }
        int nivel = 0;
        boolean cadena = false;
        boolean escape = false;
        for (int i = inicio; i < json.length(); i++) {
            char c = json.charAt(i);
            if (cadena) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    cadena = false;
                }
                continue;
            }
            if (c == '"') {
                cadena = true;
            } else if (c == '[') {
                nivel++;
            } else if (c == ']') {
                nivel--;
                if (nivel == 0) {
                    return json.substring(inicio + 1, i);
                }
            }
        }
        return null;
    }

    /** Divide el contenido de un arreglo en sus objetos {...} de nivel 1. */
    private static List<String> objetos(String arreglo) {
        List<String> resultado = new ArrayList<>();
        int inicio = -1;
        int nivel = 0;
        boolean cadena = false;
        boolean escape = false;
        for (int i = 0; i < arreglo.length(); i++) {
            char c = arreglo.charAt(i);
            if (cadena) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    cadena = false;
                }
                continue;
            }
            if (c == '"') {
                cadena = true;
            } else if (c == '{') {
                if (nivel == 0) {
                    inicio = i;
                }
                nivel++;
            } else if (c == '}') {
                nivel--;
                if (nivel == 0 && inicio >= 0) {
                    resultado.add(arreglo.substring(inicio + 1, i));
                    inicio = -1;
                }
            }
        }
        return resultado;
    }

    /** Devuelve el valor textual de una clave dentro de un objeto. */
    private static String campo(String objeto, String clave) {
        int posicion = buscarClave(objeto, clave);
        if (posicion < 0) {
            return null;
        }
        int inicio = posicion + 1;
        while (inicio < objeto.length()
                && Character.isWhitespace(objeto.charAt(inicio))) {
            inicio++;
        }
        if (inicio >= objeto.length()) {
            return null;
        }
        if (objeto.charAt(inicio) == '"') {
            StringBuilder valor = new StringBuilder();
            boolean escape = false;
            for (int i = inicio + 1; i < objeto.length(); i++) {
                char c = objeto.charAt(i);
                if (escape) {
                    valor.append(decodeEscape(c));
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    break;
                } else {
                    valor.append(c);
                }
            }
            return valor.toString();
        }
        int fin = inicio;
        while (fin < objeto.length() && ",}] \t\r\n".indexOf(objeto.charAt(fin)) < 0) {
            fin++;
        }
        return objeto.substring(inicio, fin);
    }

    private static char decodeEscape(char c) {
        switch (c) {
            case 'n': return '\n';
            case 'r': return '\r';
            case 't': return '\t';
            case 'b': return '\b';
            case 'f': return '\f';
            default: return c;
        }
    }

    /** Localiza el valor de una clave ("clave":) respetando cadenas. */
    private static int buscarClave(String texto, String clave) {
        String patron = "\"" + clave + "\"";
        boolean cadena = false;
        boolean escape = false;
        for (int i = 0; i <= texto.length() - patron.length(); i++) {
            char c = texto.charAt(i);
            if (cadena) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    cadena = false;
                }
                continue;
            }
            if (c == '"') {
                if (texto.startsWith(patron, i)) {
                    int colon = texto.indexOf(':', i + patron.length());
                    return colon < 0 ? -1 : colon;
                }
                cadena = true;
            }
        }
        return -1;
    }

    private static double numero(String valor) {
        if (valor == null || valor.isBlank()) {
            return 0;
        }
        try {
            return Double.parseDouble(valor.replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
