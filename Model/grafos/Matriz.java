package Model.grafos;

import java.util.Arrays;

/** Matriz tabular con encabezados de filas y columnas. */
public class Matriz {

    private final String titulo;
    private final String[] filas;
    private final String[] columnas;
    private final String[][] valores;

    public Matriz(String titulo, String[] filas, String[] columnas,
            int[][] valores) {
        this.titulo = titulo;
        this.filas = filas;
        this.columnas = columnas;
        this.valores = new String[valores.length][valores.length == 0 ? 0
                : valores[0].length];
        for (int i = 0; i < valores.length; i++) {
            for (int j = 0; j < valores[i].length; j++) {
                this.valores[i][j] = String.valueOf(valores[i][j]);
            }
        }
    }

    public Matriz(String titulo, String[] filas, String[] columnas,
            String[][] valores) {
        this.titulo = titulo;
        this.filas = filas;
        this.columnas = columnas;
        this.valores = valores;
    }

    public String getTitulo() {
        return titulo;
    }

    public String[] getFilas() {
        return filas;
    }

    public String[] getColumnas() {
        return columnas;
    }

    public String[][] getValores() {
        return valores;
    }

    /** Asegura que la matriz sea rectangular antes de enviarla a la vista. */
    public void validar() {
        if (valores.length != filas.length) {
            throw new IllegalStateException(
                    "La matriz " + titulo + " tiene " + valores.length
                    + " filas pero " + filas.length + " encabezados.");
        }
        for (String[] fila : valores) {
            if (fila.length != columnas.length) {
                throw new IllegalStateException(
                        "La matriz " + titulo + " no es rectangular.");
            }
        }
    }

    @Override
    public String toString() {
        return titulo + Arrays.toString(valores);
    }
}
