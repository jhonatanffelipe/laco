package br.com.jhonatan.laco;

import android.content.Context;
import android.graphics.Typeface;

/** Barlow, a letra da interface: comum, forte e a estreita dos títulos. */
final class Letras {
    final Typeface comum, forte, titulo, marca;

    Letras(Context c) {
        comum = de(c, "barlow-400");
        forte = de(c, "barlow-600");
        titulo = de(c, "barlow-sc-600");
        marca = de(c, "barlow-sc-700");
    }

    private static Typeface de(Context c, String n) { return Typeface.createFromAsset(c.getAssets(), "fonts/" + n + ".ttf"); }
}
