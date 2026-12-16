package net.cientifico;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Mensajes de chat de colores: ROJO = el cientifico malo, AZUL = la desertora. */
public final class Chat {
    public static final int ROJO = 0xFF4545;
    public static final int AZUL = 0x4DA6FF;

    private Chat() {}

    public static MutableComponent color(String texto, int rgb) {
        return Component.literal(texto).withStyle(Style.EMPTY.withColor(rgb));
    }

    public static MutableComponent malo(String texto) {
        return color("[Científico a Compound 079] ", ROJO).withStyle(Style.EMPTY.withColor(ROJO).withBold(true)).append(color(texto, ROJO));
    }

    public static MutableComponent bueno(String texto) {
        return color("[Desertora] ", AZUL).withStyle(Style.EMPTY.withColor(AZUL).withBold(true)).append(color(texto, AZUL));
    }

    /** Boton clicable que ejecuta un comando. */
    public static MutableComponent boton(String texto, String comando, int rgb) {
        return Component.literal(texto).withStyle(Style.EMPTY.withColor(rgb).withBold(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, comando)));
    }
}
