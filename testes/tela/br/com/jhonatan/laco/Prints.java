package br.com.jhonatan.laco;

import android.content.Context;
import android.content.res.AssetManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Desenha as telas de Telas.java com dados de exemplo, fora do Android (ver scripts/prints.sh). */
public final class Prints {
    static final float D = 1.5f;
    static File saida;

    static Repo repo(String nome, String pasta, boolean privado, int estado, String s, int n, int min) {
        Repo r = new Repo();
        r.nome = nome; r.pasta = "/storage/emulated/0/" + pasta; r.privado = privado;
        r.quando = min < 0 ? 0 : System.currentTimeMillis() - min * 60000L - 5000;
        if (estado == 0) { r.resumo = s; r.mudancas = n; }
        if (estado == 1) { r.resumo = s; r.erro = true; }
        if (estado == 2) { r.estado = Repo.RODANDO; r.etapa = s; r.porcento = n; }
        if (estado == 3) { r.estado = Repo.FILA; r.etapa = "Na fila"; }
        return r;
    }

    static List<Repo> lista(boolean anda) {
        return anda ? Arrays.asList(
            repo("joanaprado/site-da-padaria", "www/site-da-padaria", false, 2, "Enviando", 64, 60), repo("oficina-norte/controle-de-estoque", "trabalho/estoque", true, 2, "Juntando as alterações", -1, 60),
            repo("oficina-norte/api-pedidos", "trabalho/api-pedidos", true, 3, "", 0, 60), repo("joanaprado/receitas-da-vila", "www/receitas", false, 3, "", 0, 60), repo("joanaprado/caderno-de-campo", "Documents/caderno", true, 0, "1 commit recebido", 0, 0))
            : Arrays.asList(
            repo("oficina-norte/controle-de-estoque", "trabalho/estoque", true, 0, "1 commit enviado", 3, 65), repo("joanaprado/site-da-padaria", "www/site-da-padaria", false, 0, "2 commits enviados e 1 commit recebido", 0, 2),
            repo("oficina-norte/api-pedidos", "trabalho/api-pedidos", true, 1, "A branch main é protegida e não aceita envio direto.", 0, 2), repo("joanaprado/receitas-da-vila", "www/receitas", false, 0, "1 commit enviado, 1 commit recebido e 1 conflito resolvido", 0, 2),
            repo("joanaprado/caderno-de-campo", "Documents/caderno", true, 0, "Nada de novo", 1, 185), repo("joanaprado/mapa-das-trilhas", "www/trilhas", false, 0, "", 0, -1));
    }

    static Telas telas(String tema, int w, int h) {
        Context c = new Context();
        c.getResources().m.density = D; c.getResources().m.widthPixels = Math.round(w * D); c.getResources().m.heightPixels = Math.round(h * D);
        Tema t = null;
        for (Tema x : Tema.todos(c)) if (x.id.equals(tema)) t = x;
        Telas.Acoes a = (Telas.Acoes) Proxy.newProxyInstance(Prints.class.getClassLoader(), new Class<?>[]{Telas.Acoes.class}, (p, m, q) -> null);
        return new Telas(c, t, new Letras(c), a, Math.round(w * D));
    }

    static void grava(String nome, View v, int w, int h) throws Exception {
        TextView.cortados.clear();
        int W = Math.round(w * D), H = Math.round(h * D);
        v.mede(W, true, H, true); v.x = v.y = 0; v.arruma();
        BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        v.pinta(g);
        javax.imageio.ImageIO.write(b, "png", new File(saida, nome + ".png"));
        System.out.println(nome + " cortados: " + TextView.cortados);
    }

    static GitHub.Item item(String nome, String d, boolean p, int dias) {
        GitHub.Item i = new GitHub.Item();
        i.nome = nome; i.dono = nome.split("/")[0]; i.descricao = d; i.privado = p; i.atualizado = System.currentTimeMillis() - dias * 86400000L - 7200000;
        return i;
    }

    static View adicionar(Telas t, Tema m) {
        TextView b = t.texto("Buscar por nome", 17, m.apagado);
        b.setGravity(16);
        LinearLayout l = new LinearLayout(t.c);
        l.setOrientation(1);
        l.setBackgroundColor(m.fundo);
        l.addView(t.listaTopo(b, new ArrayList<String>(Arrays.asList("joanaprado", "oficina-norte")), "", "joanaprado"), new LinearLayout.LayoutParams(-1, -2));
        GitHub.Item[] q = {item("joanaprado/site-da-padaria", "Site e pedidos da padaria", false, 0), item("oficina-norte/controle-de-estoque", "Entradas, saídas e inventário", true, 0), item("oficina-norte/api-pedidos", "", true, 1), item("joanaprado/receitas-da-vila", "Receitas de família", false, 3), item("joanaprado/poesias", "", false, 12), item("oficina-norte/painel-da-fabrica", "Telas da linha de produção", true, 20)};
        for (int i = 0; i < q.length; i++) {
            View r = new View(t.c);
            r.setBackgroundColor(m.linha);
            l.addView(t.item(q[i], i < 2), new LinearLayout.LayoutParams(-1, -2));
            l.addView(r, new LinearLayout.LayoutParams(-1, 1));
        }
        return l;
    }

    public static void main(String[] a) throws Exception {
        AssetManager.pasta = new File(a[0]); saida = new File(a[1]);
        int w = 1000, h = 660;
        Telas c = telas("claro", w, h), e = telas("escuro", w, h);
        grava("01-inicio", c.inicio(lista(false)).raiz, w, h);
        grava("02-entrar", c.entrada(true), w, h);
        grava("03-lista", adicionar(c, c.t), w, h);
        List<Repo> m = lista(false);
        m.get(0).marcado = m.get(4).marcado = true;
        grava("04-selecao", c.inicio(m).raiz, w, h);
        grava("05-sincronizando", e.inicio(lista(true)).raiz, w, h);
        grava("06-escuro", e.inicio(lista(false)).raiz, w, h);
        grava("07-celular", telas("claro", 400, 860).inicio(lista(false)).raiz, 400, 860);
        grava("../../build/extra-celular-escuro", telas("escuro", 360, 740).inicio(lista(true)).raiz, 360, 740);
        grava("../../build/extra-codigo", e.codigo("WDJB-MJHT", "Esperando sua autorização…"), w, h);
        grava("../../build/extra-vazio", c.inicio(new ArrayList<Repo>()).raiz, w, h);
        grava("../../build/extra-em-pe", telas("claro", 800, 1000).inicio(lista(false)).raiz, 800, 1000);
        List<Repo> f = new ArrayList<Repo>();
        for (int i = 0; i < 3; i++) f.add(repo("x/r" + i, "www/r" + i, false, 2, "Enviando", 30 * i, 5));
        f.add(repo("organizacao-com-nome-bem-comprido/repositorio-com-um-nome-que-nao-cabe-de-jeito-nenhum", "trabalho/pasta/bem/funda/que/nao/cabe", true, 0, "", 140, 900));
        grava("../../build/extra-cheio", telas("claro", 400, 700).inicio(f).raiz, 400, 700);
    }
}
