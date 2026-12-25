package br.com.jhonatan.laco;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** Um conjunto de cores da interface (assets/temas.txt). */
final class Tema {
    final String id, nome;
    final boolean claro;
    final int fundo, texto, cursor, barra, linha, apagado, destaque;
    final int[] cores = new int[16];

    private static List<Tema> todos;

    private Tema(String l) {
        String[] f = l.split("\\|");
        id = f[0];
        nome = f[1];
        claro = f[2].equals("1");
        fundo = cor(f[3]);
        texto = cor(f[4]);
        cursor = cor(f[5]);
        barra = cor(f[6]);
        linha = cor(f[7]);
        apagado = cor(f[8]);
        destaque = cor(f[9]);
        String[] c = f[10].split(" ");
        for (int i = 0; i < 16; i++) cores[i] = cor(c[i]);
    }

    private static int cor(String h) { return 0xff000000 | Integer.parseInt(h, 16); }

    static List<Tema> todos(Context c) {
        if (todos == null) {
            List<Tema> l = new ArrayList<Tema>();
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("temas.txt"), "UTF-8"));
                String s;
                while ((s = r.readLine()) != null) if (!s.isEmpty()) l.add(new Tema(s));
                r.close();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            todos = l;
        }
        return todos;
    }

    static Tema atual(Context c) {
        Tema t = por(c, Dados.prefs(c).getString("cores", "dracula"));
        return t != null ? t : todos(c).get(0);
    }

    /** O tema com esse id, ou null. */
    static Tema por(Context c, String id) {
        for (Tema t : todos(c)) if (t.id.equals(id)) return t;
        return null;
    }
}
