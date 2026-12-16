package net.cientifico.client.modelo;

/** Recibe los cuadrilateros ya transformados (espacio de camara) y con color/sombra aplicados. */
public interface Sumidero {
    /** Un vertice de un quad: posicion en espacio de camara, UV normalizada y color RGBA (0..1). */
    void vertice(float x, float y, float z, float u, float v, float r, float g, float b, float a);
}
