package net.cientifico.client.modelo;

/**
 * Parametros que mueven a la criatura en un instante dado. Los rellena el cliente cada frame
 * a partir del reloj del evento y de la envolvente de la voz.
 */
public final class Estado {
    /** Segundos desde que arranco el evento. */
    public float t;
    /** 0 = escondido en el fondo de la grieta, 1 = completamente asomado. */
    public float aparicion = 1f;
    /** Apertura de boca / energia de la voz (0..1), ya suavizada. */
    public float voz;
    /** Derivada positiva de la voz (golpes de enfasis) 0..1. */
    public float enfasis;
    /** Zarpazos: 0 = brazo en reposo, 1 = brazo totalmente extendido hacia la camara. */
    public float zarpazoI, zarpazoD;
    /** Destello de rayo 0..1 (ilumina la criatura). */
    public float flash;
    /** Sobresalto brusco (tics de la cabeza) 0..1. */
    public float tic;
    /** Cientifica: apertura del corazon con las manos (0..1). */
    public float abrir;
    /** Cientifica: gesto amable extra (saludo / manos al pecho) 0..1. */
    public float gesto;
    /** Villano: si es true, 'abrir' controla los brazos (0 = manos juntas, 1 = brazos abiertos tirando de la grieta). */
    public boolean controlAbrir;
    /** Semilla para variaciones. */
    public int semilla = 7;
}
