package net.cientifico;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.cientifico.Dialogo.Subtitulo;

/**
 * Catalogo de dialogos del cientifico. Para agregar uno nuevo basta con
 * otra llamada a registrar(...) con su audio y sus subtitulos.
 *
 * Los tiempos de cada subtitulo son segundos desde que empieza la voz.
 * Si algun subtitulo te queda adelantado o atrasado, solo cambia sus numeros aqui.
 */
public final class Dialogos {
    private static final Map<String, Dialogo> MAPA = new LinkedHashMap<>();

    private Dialogos() {}

    public static Dialogo get(String nombre) {
        return MAPA.get(nombre);
    }

    public static List<String> nombres() {
        return new ArrayList<>(MAPA.keySet());
    }

    private static void registrar(Dialogo d) {
        MAPA.put(d.nombre(), d);
    }

    private static Subtitulo s(float inicio, float fin, String texto) {
        return new Subtitulo(inicio, fin, texto);
    }

    public static void registrarTodos() {
        if (!MAPA.isEmpty()) return;

        // ---------------------------------------------------------------
        //  /evento cientifico bienvenida      (audio: 51.5 s, habla de 0 a 50.9 s)
        // ---------------------------------------------------------------
        registrar(new Dialogo("bienvenida", Dialogo.Tipo.HOLOGRAMA, ModSonidos.VOZ_BIENVENIDA, 51.5f, 6.5f, List.of(
            s(0.00f, 0.95f, "Hola amigos,"),
            s(0.95f, 2.05f, "tanto tiempo,"),
            s(2.20f, 3.15f, "¿me recuerdan?"),
            s(3.75f, 4.95f, "Yo sí a ustedes,"),
            s(5.15f, 6.55f, "pongámonos al día,"),
            s(6.70f, 7.70f, "para empezar,"),
            s(7.80f, 9.05f, "Mario González,"),
            s(9.20f, 10.80f, "tú arruinaste el ciclo,"),
            s(10.95f, 13.65f, "todos los dos que siempre iban a la ciudad"),
            s(13.80f, 16.70f, "terminaban muriendo gracias a mi infección,"),
            s(16.85f, 22.85f, "resulta que tú tuviste compasión y no mataste a tus amigos "
                            + "pese a todo el poder que tenías,"),
            s(23.00f, 26.15f, "y como consecuencia conseguiste lo siguiente,"),
            s(26.30f, 27.70f, "sufrimiento eterno,"),
            s(27.80f, 31.95f, "en el anterior ciclo te juntaste con clones del pasado tuyos,"),
            s(32.10f, 32.65f, "ahora,"),
            s(32.75f, 34.65f, "lograron escapar de la ciudad,"),
            s(34.85f, 36.05f, "nuevas skins,"),
            s(36.20f, 37.25f, "cambios de humor,"),
            s(37.45f, 38.45f, "personalidad,"),
            s(38.60f, 39.35f, "gustos,"),
            s(39.50f, 41.70f, "pero siguen siendo los mismos,"),
            s(41.85f, 45.05f, "y ahora van a hacer lo que yo diga en este lugar,"),
            s(45.15f, 50.85f, "están encerrados en mi experimento hasta descubrir "
                            + "cómo hicieron para salir del bucle.")
        ), new float[][] {
            // {segundos desde que empieza la voz, lado (0=izq, 1=der, 2=ambos)}
            {9.0f, 1}, {22.9f, 0}, {31.5f, 1}, {41.8f, 2}, {49.5f, 2}
        }, -1f, -1f));

        // ---- El cientifico malo ROMPE EL CIELO con las manos (21 s de voz)
        registrar(new Dialogo("rompercielo", Dialogo.Tipo.ROMPECIELO, ModSonidos.VOZ_ROMPERCIELO, 20.9f, 10.0f, List.of(
            s(0.00f, 3.20f, "No te queda mucho tiempo, acabaré contigo,"),
            s(3.40f, 6.70f, "con tus amigos, con la científica desertora,"),
            s(6.90f, 10.00f, "o más bien como la conoces tú, la voz azul,"),
            s(10.20f, 11.70f, "acabaré con todos."),
            s(11.85f, 17.00f, "A partir de ahora los zombies quitan un 67% más de daño."),
            s(17.15f, 18.80f, "Elige bien tu camino,"),
            s(18.95f, 20.90f, "Compound 079.")
        ), new float[][] {}, -1f, -1f));

        // ---- La Cientifica Desertora: cupula azul + corazon (54 s de voz)
        registrar(new Dialogo("desertora", Dialogo.Tipo.DESERTORA, ModSonidos.VOZ_DESERTORA, 54.0f, 24.0f, List.of(
            s(1.20f, 2.74f, "Hola muchachos, o mejor dicho, Aurora y Moon."),
            s(3.18f, 4.84f, "Claramente sé todo sobre ustedes."),
            s(5.38f, 6.90f, "Pese a eso, los intento proteger."),
            s(7.42f, 12.22f, "Los intenté ayudar hace tres años en el primer servidor de zombies, donde escaparon del bucle."),
            s(12.68f, 16.00f, "Me enteré que ustedes lo hicieron al igual que yo, y él los acechó."),
            s(16.38f, 17.24f, "Luego los eliminó."),
            s(17.66f, 21.46f, "Cobraron conciencia en el segundo y pasó lo mismo."),
            s(21.86f, 23.12f, "Los intento ayudar, y este es el fin."),
            s(23.58f, 25.36f, "Si no escapamos ahora, moriremos."),
            s(25.74f, 28.44f, "En el anterior habían copias de ustedes hasta de Roblox."),
            s(28.92f, 31.16f, "Así que ahora, que me conocen, me presento."),
            s(31.66f, 34.18f, "Escapé del científico en el mismo servidor que ustedes."),
            s(34.70f, 38.94f, "Vi que no era la única que lo logró, entonces los encontré y traté de escapar con ustedes."),
            s(39.50f, 41.54f, "Al final me escondí y ustedes murieron."),
            s(41.98f, 43.94f, "Luego ustedes me recordaron en el segundo."),
            s(44.34f, 45.64f, "Ahora por fin me conocen."),
            s(46.06f, 50.62f, "A partir de ahora, si necesitan mi ayuda, solamente llámenme por el chat como Desertora."),
            s(51.10f, 52.26f, "Nos vemos, Aurora y Moon."),
            s(52.58f, 53.60f, "Suerte con los militares.")
        ), new float[][] {}, 7.6f, 28.92f));
    }
}
