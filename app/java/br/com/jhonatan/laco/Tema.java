package br.com.jhonatan.laco;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Um conjunto de cores da interface (assets/temas.txt). `destaque`, `mudFundo` e `erroFundo` são para formas;
 * em texto, use a versão com `Texto`, que tem contraste para ser lida.
 */
final class Tema {
    final String id, nome;
    final boolean claro;
    final int fundo, texto, cursor, barra, linha, apagado, destaque, sobre, destaqueTexto, okTexto, okFundo, mudTexto, mudFundo, erroTexto, erroFundo;
    /** A barra de cima é escura nos dois temas. */
    final int topo, noTopo;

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
        sobre = cor(f[10]);
        destaqueTexto = cor(f[11]);
        okTexto = cor(f[12]);
        okFundo = cor(f[13]);
        mudTexto = cor(f[14]);
        mudFundo = cor(f[15]);
        erroTexto = cor(f[16]);
        erroFundo = cor(f[17]);
        topo = claro ? texto : barra;
        noTopo = claro ? fundo : texto;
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
        Tema t = por(c, Dados.prefs(c).getString("cores", "claro"));
        return t != null ? t : todos(c).get(0); // quem usava um tema antigo passa para o claro
    }

    private static Tema por(Context c, String id) {
        for (Tema t : todos(c)) if (t.id.equals(id)) return t;
        return null;
    }
}
