package View;

import Controller.GestorGrafos;
import Model.grafos.Arista;
import Model.grafos.Grafo;
import Model.grafos.Matriz;
import Model.grafos.PasoGrafo;
import Model.grafos.ResultadoGrafo;
import Model.grafos.Vertice;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Genera un PDF con el grafo, el resultado, el procedimiento y las matrices.
 * Usa únicamente el JDK: escribe un PDF 1.4 con fuentes Type1 estándar.
 */
public final class PdfGrafo {

    private static final int ANCHO = 595;
    private static final int ALTO = 842;
    private static final int MARGEN = 48;
    private static final int RADIO = 11;

    private final List<String> paginas = new ArrayList<>();
    private StringBuilder pagina;
    private int y;

    private PdfGrafo() {
        // Solo se usa desde generar().
    }

    /** Construye el PDF del área indicada con el estado actual del gestor. */
    public static byte[] generar(GestorGrafos gestor, String area) {
        PdfGrafo pdf = new PdfGrafo();
        pdf.nuevaPagina("REPORTE DE GRAFOS");

        Grafo grafo = gestor.getGrafo(area);
        pdf.seccion("Grafo (" + (area == null ? "principal" : area) + ")");
        pdf.dibujarGrafo(grafo);
        pdf.linea("Tipo: " + (grafo.isDirigido() ? "dirigido" : "no dirigido"), 10);
        pdf.linea("Vértices: " + grafo.getVertices().size()
                + "   Aristas: " + grafo.getAristas().size(), 10);
        for (Vertice vertice : grafo.getVertices().values()) {
            pdf.linea("  " + vertice.getNombre() + "  (x=" + numero(vertice.getX())
                    + ", y=" + numero(vertice.getY()) + ")", 9);
        }
        for (Arista arista : grafo.getAristas()) {
            pdf.linea("  " + arista.getNombre() + ": " + arista.getOrigen()
                    + " -> " + arista.getDestino() + "  peso " + numero(arista.getPeso()), 9);
        }

        ResultadoGrafo resultado = gestor.getResultado();
        pdf.seccion("Resultado");
        if (resultado == null) {
            pdf.linea("No hay resultado calculado.", 10);
        } else {
            String titulo = resultado.getTitulo() == null ? "" : resultado.getTitulo();
            String mensaje = resultado.getMensaje() == null ? "" : resultado.getMensaje();
            pdf.linea(titulo + (titulo.isEmpty() || mensaje.isEmpty() ? "" : ": ")
                    + mensaje, 11);
            for (String linea : resultado.getLineas()) {
                pdf.linea(linea, 10);
            }
            if (!resultado.getMatrices().isEmpty()) {
                pdf.seccion("Matrices");
                for (Matriz matriz : resultado.getMatrices()) {
                    pdf.linea(matriz.getTitulo(), 10);
                    pdf.dibujarMatriz(matriz);
                }
            }
        }

        pdf.seccion("Procedimiento");
        if (resultado == null || resultado.getPasos().isEmpty()) {
            pdf.linea("No hay pasos registrados.", 10);
        } else {
            for (PasoGrafo paso : resultado.getPasos()) {
                pdf.linea(paso.getNumero() + ". " + paso.getDescripcion(), 9);
            }
        }
        pdf.cerrar();
        return pdf.ensamblar();
    }

    // ------------------------------------------------------------------
    // DIBUJO
    // ------------------------------------------------------------------

    private void nuevaPagina(String titulo) {
        cerrar();
        pagina = new StringBuilder();
        y = ALTO - MARGEN;
        pagina.append("0.16 0.35 0.27 rg\n");
        texto(titulo, MARGEN, y, 17);
        y -= 24;
        pagina.append("0 0 0 rg\n");
    }

    /** Registra la página terminada antes de abrir la siguiente. */
    private void cerrar() {
        if (pagina != null) {
            paginas.add(pagina.toString());
            pagina = null;
        }
    }

    private void seccion(String titulo) {
        y -= 12;
        if (y < 90) {
            nuevaPagina("REPORTE DE GRAFOS (continuación)");
        }
        pagina.append("0.90 0.95 0.93 rg ")
                .append(MARGEN).append(' ').append(y - 4)
                .append(" 500 18 re f\n0 0 0 rg\n");
        texto(titulo, MARGEN + 6, y, 12);
        y -= 24;
    }

    /** Escribe una línea con ajuste de ancho y salto de página automático. */
    private void linea(String valor, int tamano) {
        String limpio = sanear(valor == null ? "" : valor);
        int maximo = Math.max(20, (ANCHO - 2 * MARGEN) / (tamano / 2 + 1));
        for (String parte : envolver(limpio, maximo)) {
            if (y < MARGEN + 8) {
                nuevaPagina("REPORTE DE GRAFOS (continuación)");
            }
            texto(parte, MARGEN, y, tamano);
            y -= tamano + 4;
        }
    }

    private void dibujarGrafo(Grafo grafo) {
        List<Vertice> vertices = new ArrayList<>(grafo.getVertices().values());
        if (vertices.isEmpty()) {
            linea("(el grafo está vacío)", 10);
            return;
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (Vertice v : vertices) {
            minX = Math.min(minX, v.getX());
            minY = Math.min(minY, v.getY());
            maxX = Math.max(maxX, v.getX());
            maxY = Math.max(maxY, v.getY());
        }
        double altoCaja = 170;
        double escala = Math.min(460 / Math.max(maxX - minX, 1),
                altoCaja / Math.max(maxY - minY, 1));
        escala = Math.min(escala, 2.5);
        double baseX = MARGEN + (500 - (maxX - minX) * escala) / 2;
        double baseY = y - altoCaja + (altoCaja - (maxY - minY) * escala) / 2;
        Map<String, double[]> puntos = new LinkedHashMap<>();
        for (Vertice v : vertices) {
            puntos.put(v.getNombre(), new double[]{
                baseX + (v.getX() - minX) * escala,
                baseY + (v.getY() - minY) * escala
            });
        }

        double[] centro = new double[2];
        for (Arista arista : grafo.getAristas()) {
            double[] a = puntos.get(arista.getOrigen());
            double[] b = puntos.get(arista.getDestino());
            if (a == null || b == null) {
                continue;
            }
            double[] recorte = recortar(a, b);
            pagina.append("0.54 0.66 0.60 RG 1.2 w\n")
                    .append(f(recorte[0])).append(' ').append(f(recorte[1]))
                    .append(" m ").append(f(recorte[2])).append(' ')
                    .append(f(recorte[3])).append(" l S\n");
            if (grafo.isDirigido()) {
                flecha(recorte[0], recorte[1], recorte[2], recorte[3]);
            }
        }
        centro[0] = 0;
        for (Vertice v : vertices) {
            double[] p = puntos.get(v.getNombre());
            circulo(p[0], p[1], RADIO);
            String nombre = sanear(v.getNombre());
            if (nombre.length() > 6) {
                nombre = nombre.substring(0, 6);
            }
            texto(nombre, p[0] - nombre.length() * 3, p[1] - 4, 9);
        }
        y -= altoCaja + 16;
    }

    private static double[] recortar(double[] a, double[] b) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double distancia = Math.hypot(dx, dy);
        if (distancia == 0) {
            distancia = 1;
        }
        double ux = dx / distancia;
        double uy = dy / distancia;
        return new double[]{a[0] + ux * RADIO, a[1] + uy * RADIO,
            b[0] - ux * (RADIO + 3), b[1] - uy * (RADIO + 3)};
    }

    private void flecha(double x1, double y1, double x2, double y2) {
        double angulo = Math.atan2(y2 - y1, x2 - x1);
        double longitud = 7;
        for (double lado : new double[]{-0.5, 0.5}) {
            double a = angulo + Math.PI + lado;
            pagina.append("0.54 0.66 0.60 RG 1.2 w\n")
                    .append(f(x2)).append(' ').append(f(y2)).append(" m ")
                    .append(f(x2 + longitud * Math.cos(a))).append(' ')
                    .append(f(y2 + longitud * Math.sin(a))).append(" l S\n");
        }
    }

    private void circulo(double x, double c, double r) {
        double k = r * 0.5523;
        pagina.append("0.92 0.96 0.94 rg 0.18 0.42 0.31 RG 1.2 w\n")
                .append(f(x + r)).append(' ').append(f(c)).append(" m ")
                .append(f(x + r)).append(' ').append(f(c + k)).append(' ')
                .append(f(x + k)).append(' ').append(f(c + r)).append(' ')
                .append(f(x)).append(' ').append(f(c + r)).append(" c ")
                .append(f(x - k)).append(' ').append(f(c + r)).append(' ')
                .append(f(x - r)).append(' ').append(f(c + k)).append(' ')
                .append(f(x - r)).append(' ').append(f(c)).append(" c ")
                .append(f(x - r)).append(' ').append(f(c - k)).append(' ')
                .append(f(x - k)).append(' ').append(f(c - r)).append(' ')
                .append(f(x)).append(' ').append(f(c - r)).append(" c ")
                .append(f(x + k)).append(' ').append(f(c - r)).append(' ')
                .append(f(x + r)).append(' ').append(f(c - k)).append(' ')
                .append(f(x + r)).append(' ').append(f(c)).append(" c h B\n");
    }

    private void dibujarMatriz(Matriz matriz) {
        String[] columnas = matriz.getColumnas();
        StringBuilder cabecera = new StringBuilder("      ");
        for (String columna : columnas) {
            cabecera.append(' ').append(pad(sanear(columna), 8));
        }
        linea(cabecera.toString(), 8);
        String[] filas = matriz.getFilas();
        String[][] valores = matriz.getValores();
        for (int i = 0; i < filas.length; i++) {
            StringBuilder fila = new StringBuilder(pad(sanear(filas[i]), 6));
            for (int j = 0; j <columnas.length && j < valores[i].length; j++) {
                fila.append(' ').append(pad(sanear(valores[i][j]), 8));
            }
            linea(fila.toString(), 8);
        }
    }

    // ------------------------------------------------------------------
    // TEXTO Y PDF
    // ------------------------------------------------------------------

    private void texto(String valor, double x, double y, int tamano) {
        pagina.append("BT /F1 ").append(tamano).append(" Tf ")
                .append(f(x)).append(' ').append(f(y)).append(" Td (")
                .append(esc(sanear(valor))).append(") Tj ET\n");
    }

    private static List<String> envolver(String texto, int maximo) {
        List<String> partes = new ArrayList<>();
        String[] palabras = texto.split("\\s+");
        StringBuilder parte = new StringBuilder();
        for (String palabra : palabras) {
            if (palabra.isEmpty()) {
                continue;
            }
            if (parte.length() > 0 && parte.length() + 1 + palabra.length() > maximo) {
                partes.add(parte.toString());
                parte = new StringBuilder();
            }
            while (palabra.length() > maximo) {
                partes.add(palabra.substring(0, maximo));
                palabra = palabra.substring(maximo);
            }
            if (parte.length() > 0) {
                parte.append(' ');
            }
            parte.append(palabra);
        }
        partes.add(parte.toString());
        return partes;
    }

    private static String esc(String texto) {
        StringBuilder salida = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                salida.append('\\').append(c);
            } else if (c >= 32 && c < 127 || c >= 160 && c < 256) {
                salida.append(c);
            } else {
                salida.append('?');
            }
        }
        return salida.toString();
    }

    /** Convierte símbolos no representables en Helvetica a texto ASCII. */
    private static String sanear(String texto) {
        return texto.replace("→", "->").replace("←", "<-")
                .replace("—", "-").replace("–", "-")
                .replace("∞", "inf").replace("≥", ">=")
                .replace("≤", "<=").replace("·", "*")
                .replace("⚡", "").replace("✓", "ok");
    }

    private static String pad(String texto, int ancho) {
        if (texto.length() >= ancho) {
            return texto.substring(0, ancho);
        }
        StringBuilder salida = new StringBuilder(texto);
        while (salida.length() < ancho) {
            salida.append(' ');
        }
        return salida.toString();
    }

    private static String numero(double valor) {
        if (Double.isInfinite(valor)) {
            return "inf";
        }
        if (valor == Math.rint(valor)) {
            return String.valueOf((long) valor);
        }
        return String.valueOf(Math.round(valor * 100) / 100.0);
    }

    private static String f(double valor) {
        return String.format(java.util.Locale.ROOT, "%.2f", valor);
    }

    private byte[] ensamblar() {
        int numeroPaginas = paginas.size();
        int[] desplazamientos = new int[3 + numeroPaginas * 2];
        StringBuilder aux = new StringBuilder();
        aux.append("%PDF-1.4\n");
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        escribir(salida, aux.toString());

        aux.setLength(0);
        aux.append("<< /Type /Catalog /Pages 2 0 R >>");
        desplazamientos[0] = salida.size();
        escribirObjeto(salida, 1, aux.toString());

        aux.setLength(0);
        aux.append("<< /Type /Pages /Kids [");
        for (int i = 0; i < numeroPaginas; i++) {
            aux.append(4 + i).append(" 0 R ");
        }
        aux.append("] /Count ").append(numeroPaginas).append(" >>");
        desplazamientos[1] = salida.size();
        escribirObjeto(salida, 2, aux.toString());

        aux.setLength(0);
        aux.append("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica"
                + " /Encoding /WinAnsiEncoding >>");
        desplazamientos[2] = salida.size();
        escribirObjeto(salida, 3, aux.toString());

        for (int i = 0; i < numeroPaginas; i++) {
            aux.setLength(0);
            aux.append("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ")
                    .append(ANCHO).append(' ').append(ALTO)
                    .append("] /Resources << /Font << /F1 3 0 R >> >> /Contents ")
                    .append(4 + numeroPaginas + i).append(" 0 R >>");
            desplazamientos[3 + i] = salida.size();
            escribirObjeto(salida, 4 + i, aux.toString());
        }
        for (int i = 0; i < numeroPaginas; i++) {
            String contenido = paginas.get(i);
            aux.setLength(0);
            aux.append("<< /Length ")
                    .append(contenido.getBytes(StandardCharsets.ISO_8859_1).length)
                    .append(" >>\nstream\n").append(contenido).append("\nendstream");
            desplazamientos[3 + numeroPaginas + i] = salida.size();
            escribirObjeto(salida, 4 + numeroPaginas + i, aux.toString());
        }

        int inicioXref = salida.size();
        aux.setLength(0);
        aux.append("xref\n0 ").append(desplazamientos.length + 1)
                .append("\n0000000000 65535 f \n");
        for (int desplazamiento : desplazamientos) {
            aux.append(String.format(java.util.Locale.ROOT, "%010d 00000 n \n",
                    desplazamiento));
        }
        aux.append("trailer\n<< /Size ").append(desplazamientos.length + 1)
                .append(" /Root 1 0 R >>\nstartxref\n").append(inicioXref)
                .append("\n%%EOF\n");
        escribir(salida, aux.toString());
        return salida.toByteArray();
    }

    private static void escribirObjeto(ByteArrayOutputStream salida, int numero,
            String cuerpo) {
        StringBuilder aux = new StringBuilder();
        aux.append(numero).append(" 0 obj\n").append(cuerpo).append("\nendobj\n");
        escribir(salida, aux.toString());
    }

    private static void escribir(ByteArrayOutputStream salida, String texto) {
        byte[] bytes = texto.getBytes(StandardCharsets.ISO_8859_1);
        salida.write(bytes, 0, bytes.length);
    }
}
