package net.cientifico;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;

/**
 * Un evento del cientifico.
 *
 * @param nombre      lo que se escribe en el comando (/evento cientifico <nombre>)
 * @param voz         sonido de la voz
 * @param duracionVoz duracion del audio en segundos
 * @param intro       segundos de animacion (cielo + grieta) antes de que empiece la voz
 * @param subtitulos  lineas con tiempos RELATIVOS al inicio de la voz
 * @param revelaNombre segundo (desde que empieza la voz) en que ella se presenta: hasta entonces el subtitulo dice "Voz azul"; -1 = no aplica
 * @param tipo        HOLOGRAMA (grieta en la pantalla), ROMPECIELO (el malo abre el cielo) o DESERTORA (cupula + corazon)
 * @param flashback   segundo (desde que empieza la voz) en que sale el recuerdo; -1 = ninguno
 * @param zarpazos    momentos (seg. desde que empieza la voz) en que un brazo sale de la grieta:
 *                    {inicio, lado} con lado 0 = izquierdo, 1 = derecho, 2 = ambos
 */
public record Dialogo(String nombre, Tipo tipo, Supplier<SoundEvent> voz, float duracionVoz, float intro,
                      List<Subtitulo> subtitulos, float[][] zarpazos, float flashback, float revelaNombre) {

    /** Que tipo de escena es. */
    public enum Tipo { HOLOGRAMA, ROMPECIELO, DESERTORA }


    /** Un subtitulo: aparece en [inicio, fin] segundos desde que empieza la voz. */
    public record Subtitulo(float inicio, float fin, String texto) {}

    public float inicioVoz() { return intro; }

    public float finVoz() { return intro + duracionVoz; }

    /** Cuando empieza a cerrarse la grieta. */
    public float inicioCierre() { return finVoz() + (tipo == Tipo.DESERTORA ? 1.5f : 0.6f); }

    /** Duracion total: cierre de la grieta + desvanecer el cielo. */
    public float total() { return inicioCierre() + (tipo == Tipo.DESERTORA ? 4.0f + 3.0f : 3.2f + 2.6f); }
}
