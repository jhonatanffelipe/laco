package br.com.jhonatan.laco;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Monta as telas. Só desenha: quem decide o que cada toque faz é a MainActivity. */
final class Telas {

    interface Acoes {
        void entrar();
        void usarToken();
        void copiarCodigo();
        void cancelar();
        void adicionar();
        void voltar();
        void cores();
        void menu(View ancora);
        void sincronizar(Repo r);
        void sincronizarVarios();
        void opcoes(Repo r, View ancora);
        void marcou();
        void dono(String d);
        void liberarOrganizacao();
        void escolher(GitHub.Item i);
        void tema(String id);
    }

    // Ícones da Nerd Font
    static final String SINC = "\uF021", MAIS = "\uF067", CADEADO = "\uF023", OPCOES = "\uF142", VOLTAR = "\uF060",
        PALETA = "\uDB80\uDFD8", MENU = "\uF0C9", PASTA = "\uF07B", BUSCA = "\uF002", GITHUB = "\uF09B", ALERTA = "\uF071", CERTO = "\uF00C";

    final Context c;
    final Tema t;
    final Typeface fonte;
    final Acoes a;
    private final float d;
    private final int largura;

    Telas(Context c, Tema t, Typeface fonte, Acoes a, int larguraPx) {
        this.c = c;
        this.t = t;
        this.fonte = fonte;
        this.a = a;
        this.d = c.getResources().getDisplayMetrics().density;
        this.largura = larguraPx;
    }

    int dp(float v) { return Math.round(v * d); }

    // ── peças ──────────────────────────────────────────────────────────

    TextView texto(String s, int sp, int cor) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(cor);
        v.setTypeface(fonte);
        return v;
    }

    private TextView linha1(String s, int sp, int cor) {
        TextView v = texto(s, sp, cor);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    GradientDrawable caixa(int fundo, int borda, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fundo);
        g.setCornerRadius(dp(raio));
        if (borda != 0) g.setStroke(dp(1), borda);
        return g;
    }

    private RippleDrawable toque(GradientDrawable fundo, float raio) {
        return new RippleDrawable(ColorStateList.valueOf((t.destaque & 0xffffff) | 0x40000000), fundo, caixa(Color.WHITE, 0, raio));
    }

    TextView cheio(String s, int sp) {
        TextView v = texto(s, sp, t.fundo);
        v.setGravity(Gravity.CENTER);
        v.setBackground(toque(caixa(t.destaque, 0, 12), 12));
        v.setPadding(dp(18), 0, dp(18), 0);
        return v;
    }

    TextView vazado(String s, int sp) {
        TextView v = texto(s, sp, t.texto);
        v.setGravity(Gravity.CENTER);
        v.setBackground(toque(caixa(t.fundo, t.linha, 12), 12));
        v.setPadding(dp(16), 0, dp(16), 0);
        return v;
    }

    private TextView icone(String s, int sp, int cor, String fala, View.OnClickListener l) {
        TextView v = texto(s, sp, cor);
        v.setGravity(Gravity.CENTER);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(t.linha), null, new ColorDrawable(Color.WHITE)));
        v.setContentDescription(fala);
        v.setOnClickListener(l);
        return v;
    }

    private static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    private static LinearLayout.LayoutParams peso(int h) { return new LinearLayout.LayoutParams(0, h, 1); }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Conteúdo centralizado, que rola quando não cabe. */
    private View centro(LinearLayout l) {
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(24), dp(24), dp(24), dp(24));
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setBackgroundColor(t.fundo);
        s.addView(l, new FrameLayout.LayoutParams(-1, -2));
        return s;
    }

    /** O laço do ícone, desenhado com as cores do tema. */
    final class Logo extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Logo(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float e = getWidth() / 60f;
            Path q = new Path();
            float[] m = {36, 73, 56, 62, 74, 53, 74, 41.5f, 74, 32, 65, 27.5f, 54, 27.5f, 43, 27.5f, 34, 32, 34, 41.5f, 34, 53, 52, 62, 72, 73};
            for (int i = 0; i < m.length; i++) m[i] = (m[i] - 24) * e;
            q.moveTo(m[0], m[1]);
            for (int i = 2; i < m.length; i += 6) q.cubicTo(m[i], m[i + 1], m[i + 2], m[i + 3], m[i + 4], m[i + 5]);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(7.5f * e);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(t.cores[5]);
            k.drawPath(q, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.cores[6]);
            k.drawCircle(12 * e, 49 * e, 8.2f * e, p);
            p.setColor(t.cores[2]);
            k.drawCircle(48 * e, 49 * e, 8.2f * e, p);
        }
    }

    /** Caixa de marcar. */
    final class Marca extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean on;
        Marca(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float s = dp(22), x = (getWidth() - s) / 2, y = (getHeight() - s) / 2, r = dp(6);
            p.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor(on ? t.destaque : t.apagado);
            k.drawRoundRect(new RectF(x, y, x + s, y + s), r, r, p);
            if (!on) return;
            Path q = new Path();
            q.moveTo(x + s * .26f, y + s * .53f);
            q.lineTo(x + s * .43f, y + s * .70f);
            q.lineTo(x + s * .75f, y + s * .32f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.5f));
            p.setColor(t.fundo);
            k.drawPath(q, p);
        }
    }

    /** Barra de andamento; sem porcentagem, ocupa a linha toda em tom fraco; na fila, fica vazia. */
    final class Barra extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int pc = -1;
        boolean fila;
        Barra(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float h = getHeight(), w = getWidth();
            p.setColor(t.linha);
            k.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
            if (fila) return;
            p.setColor(pc < 0 ? (t.destaque & 0xffffff) | 0x70000000 : t.destaque);
            k.drawRoundRect(new RectF(0, 0, pc < 0 ? w : Math.max(h, w * pc / 100f), h), h / 2, h / 2, p);
        }
    }

    // ── entrada ────────────────────────────────────────────────────────

    View entrada(boolean comLogin) {
        LinearLayout l = vertical();
        l.addView(new Logo(c), lp(dp(96), dp(96)));
        TextView n = texto("Laço", 30, t.texto);
        n.setPadding(0, dp(10), 0, 0);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView s = texto("Seus repositórios do GitHub no tablet,\nsincronizados com um toque.", 14, t.apagado);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(8), 0, dp(28));
        l.addView(s);
        if (comLogin) {
            TextView b = cheio(GITHUB + "  Entrar com o GitHub", 16);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.entrar(); } });
            l.addView(b, lp(dp(300), dp(52)));
        }
        TextView k = texto("Usar um token de acesso", 13, t.apagado);
        k.setPadding(dp(12), dp(16), dp(12), dp(12));
        k.setGravity(Gravity.CENTER);
        k.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.usarToken(); } });
        l.addView(k);
        return centro(l);
    }

    View codigo(String codigo, String situacao) {
        LinearLayout l = vertical();
        TextView n = texto("Digite este código no GitHub", 18, t.texto);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView k = texto(codigo, 38, t.destaque);
        k.setGravity(Gravity.CENTER);
        k.setBackground(caixa(t.barra, t.linha, 16));
        k.setPadding(dp(28), dp(16), dp(28), dp(16));
        LinearLayout.LayoutParams p = lp(-2, -2);
        p.setMargins(0, dp(20), 0, dp(20));
        l.addView(k, p);
        TextView b = cheio("Copiar e abrir o GitHub", 16);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.copiarCodigo(); } });
        l.addView(b, lp(dp(300), dp(52)));
        TextView s = texto(situacao, 13, t.apagado);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(18), 0, dp(6));
        l.addView(s);
        TextView x = texto("Cancelar", 13, t.apagado);
        x.setPadding(dp(16), dp(12), dp(16), dp(12));
        x.setGravity(Gravity.CENTER);
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.cancelar(); } });
        l.addView(x);
        return centro(l);
    }

    // ── início ─────────────────────────────────────────────────────────

    private View topo(String titulo, boolean voltar) {
        LinearLayout b = horizontal();
        b.setBackgroundColor(t.barra);
        if (voltar) b.addView(icone(VOLTAR, 18, t.texto, "Voltar", new View.OnClickListener() { @Override public void onClick(View v) { a.voltar(); } }), lp(dp(52), -1));
        else {
            LinearLayout.LayoutParams p = lp(dp(30), dp(30));
            p.setMargins(dp(14), 0, dp(4), 0);
            b.addView(new Logo(c), p);
        }
        TextView n = linha1(titulo, 18, t.texto);
        n.setPadding(dp(6), 0, 0, 0);
        b.addView(n, peso(-2));
        if (!voltar) {
            b.addView(icone(PALETA, 19, t.texto, "Escolher as cores", new View.OnClickListener() { @Override public void onClick(View v) { a.cores(); } }), lp(dp(50), -1));
            b.addView(icone(MENU, 17, t.texto, "Menu", new View.OnClickListener() { @Override public void onClick(View v) { a.menu(v); } }), lp(dp(50), -1));
        }
        return b;
    }

    /** Um cartão da lista, atualizado no lugar enquanto o trabalho anda. */
    final class Cartao {
        final Repo r;
        final LinearLayout raiz = vertical();
        final Marca marca = new Marca(c);
        final Barra barra = new Barra(c);
        final TextView situacao = texto("", 12, t.apagado);
        final TextView botao;

        Cartao(final Repo r) {
            this.r = r;
            LinearLayout h = horizontal();
            h.addView(marca, lp(dp(46), dp(56)));
            LinearLayout m = vertical();
            m.addView(linha1((r.privado ? CADEADO + " " : "") + r.curto(), 16, t.texto));
            TextView s = linha1(r.dono() + "  " + PASTA + " " + bonito(r.pasta), 12, t.apagado);
            s.setPadding(0, dp(2), 0, dp(3));
            m.addView(s);
            situacao.setMaxLines(3);
            situacao.setEllipsize(TextUtils.TruncateAt.END);
            m.addView(situacao);
            h.addView(m, peso(-2));
            botao = icone(SINC, 19, t.destaque, "Sincronizar " + r.curto(), new View.OnClickListener() { @Override public void onClick(View v) { a.sincronizar(r); } });
            h.addView(botao, lp(dp(50), dp(56)));
            h.addView(icone(OPCOES, 17, t.apagado, "Opções de " + r.curto(), new View.OnClickListener() { @Override public void onClick(View v) { a.opcoes(r, v); } }), lp(dp(36), dp(56)));
            h.setPadding(0, dp(10), dp(4), dp(10));
            raiz.addView(h);
            LinearLayout.LayoutParams p = lp(-1, dp(4));
            p.setMargins(dp(14), 0, dp(14), dp(10));
            raiz.addView(barra, p);
            raiz.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                r.marcado = !r.marcado;
                atualizar();
                a.marcou();
            } });
            atualizar();
        }

        void atualizar() {
            boolean rodando = r.estado != Repo.PARADO;
            raiz.setBackground(toque(caixa(t.barra, r.marcado ? t.destaque : t.linha, 14), 14));
            marca.on = r.marcado;
            marca.invalidate();
            raiz.setContentDescription(r.curto() + (r.marcado ? ", selecionado" : ""));
            String s;
            int cor;
            if (rodando) {
                s = r.etapa + (r.porcento >= 0 ? " " + r.porcento + "%" : "…");
                cor = t.destaque;
            } else if (r.erro) {
                s = ALERTA + " " + r.resumo;
                cor = t.cores[1];
            } else if (r.mudancas > 0) {
                s = (r.mudancas == 1 ? "1 mudança para enviar" : r.mudancas + " mudanças para enviar") + " · " + Dados.haQuanto(r.quando);
                cor = t.cores[3];
            } else {
                s = r.quando == 0 ? "Ainda não sincronizado" : CERTO + " " + r.resumo + " · " + Dados.haQuanto(r.quando);
                cor = r.quando == 0 ? t.apagado : t.cores[2];
            }
            situacao.setText(s);
            situacao.setTextColor(cor);
            botao.setTextColor(rodando ? t.linha : t.destaque);
            botao.setEnabled(!rodando);
            barra.pc = r.porcento;
            barra.fila = r.estado == Repo.FILA;
            barra.setVisibility(rodando ? View.VISIBLE : View.GONE);
            barra.invalidate();
        }
    }

    static String bonito(String p) {
        String b = "/storage/emulated/0";
        return p.equals(b) ? "Tablet" : p.startsWith(b + "/") ? p.substring(b.length() + 1) : p;
    }

    /** O que a MainActivity guarda da tela inicial para atualizar sem remontar. */
    static final class Inicio {
        View raiz;
        TextView botao;
        final List<Cartao> cartoes = new ArrayList<Cartao>();
    }

    Inicio inicio(List<Repo> repos) {
        Inicio o = new Inicio();
        LinearLayout l = vertical();
        l.setBackgroundColor(t.fundo);
        l.addView(topo("Laço", false), lp(-1, dp(52)));
        LinearLayout corpo = vertical();
        corpo.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout h = horizontal();
        TextView n = texto(repos.isEmpty() ? "" : repos.size() == 1 ? "1 repositório" : repos.size() + " repositórios", 14, t.apagado);
        n.setPadding(dp(6), 0, 0, 0);
        h.addView(n, peso(-2));
        if (!repos.isEmpty()) {
            TextView b = vazado(MAIS + "  Adicionar", 14);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.adicionar(); } });
            h.addView(b, lp(-2, dp(42)));
            corpo.addView(h);
        }
        int cols = largura >= dp(840) ? 2 : 1;
        LinearLayout linha = null;
        for (int i = 0; i < repos.size(); i++) {
            Cartao k = new Cartao(repos.get(i));
            o.cartoes.add(k);
            if (i % cols == 0) {
                linha = new LinearLayout(c);
                corpo.addView(linha, lp(-1, -2));
            }
            LinearLayout.LayoutParams p = peso(-2);
            p.setMargins(dp(4), dp(8), dp(4), 0);
            linha.addView(k.raiz, p);
        }
        if (cols == 2 && repos.size() % 2 == 1) {
            LinearLayout.LayoutParams p = peso(0);
            p.setMargins(dp(4), 0, dp(4), 0);
            linha.addView(new View(c), p);
        }
        if (repos.isEmpty()) {
            corpo.setGravity(Gravity.CENTER);
            corpo.addView(new Logo(c), lp(dp(72), dp(72)));
            TextView v = texto("Nenhum repositório no tablet ainda", 17, t.texto);
            v.setGravity(Gravity.CENTER);
            v.setPadding(0, dp(16), 0, dp(6));
            corpo.addView(v);
            TextView e = texto("Escolha um do GitHub e a pasta onde ele vai ficar.", 13, t.apagado);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, 0, 0, dp(22));
            corpo.addView(e);
            TextView b = cheio(MAIS + "  Adicionar repositório", 16);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.adicionar(); } });
            corpo.addView(b, lp(dp(290), dp(52)));
        }
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.addView(corpo, new FrameLayout.LayoutParams(-1, -2));
        l.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        if (!repos.isEmpty()) {
            FrameLayout f = new FrameLayout(c);
            f.setBackgroundColor(t.barra);
            f.setPadding(dp(16), dp(10), dp(16), dp(10));
            o.botao = cheio("", 17);
            o.botao.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.sincronizarVarios(); } });
            f.addView(o.botao, new FrameLayout.LayoutParams(Math.min(largura - dp(32), dp(520)), dp(54), Gravity.CENTER));
            l.addView(f, lp(-1, -2));
            rodape(o);
        }
        o.raiz = l;
        return o;
    }

    void rodape(Inicio o) {
        if (o.botao == null) return;
        int m = 0, livres = 0;
        for (Cartao k : o.cartoes) {
            if (k.r.estado == Repo.PARADO) livres++;
            if (k.r.marcado) m++;
        }
        boolean todos = m == 0 || m == o.cartoes.size();
        o.botao.setText(livres == 0 ? "Sincronizando…" : SINC + "  " + (todos ? "Sincronizar tudo" : m == 1 ? "Sincronizar 1 selecionado" : "Sincronizar " + m + " selecionados"));
        o.botao.setEnabled(livres > 0);
        o.botao.setAlpha(livres > 0 ? 1f : .6f);
    }

    // ── lista do GitHub ────────────────────────────────────────────────

    /** Cabeçalho da lista: busca (criada fora) e as contas. */
    View listaTopo(View busca, List<String> donos, String atual, String eu) {
        LinearLayout l = vertical();
        l.setBackgroundColor(t.fundo);
        l.addView(topo("Adicionar repositório", true), lp(-1, dp(52)));
        LinearLayout b = horizontal();
        b.setBackground(caixa(t.barra, t.linha, 12));
        TextView i = texto(BUSCA, 15, t.apagado);
        i.setPadding(dp(14), 0, dp(4), 0);
        b.addView(i);
        b.addView(busca, peso(-1));
        LinearLayout.LayoutParams p = lp(-1, dp(48));
        p.setMargins(dp(16), dp(12), dp(16), dp(4));
        l.addView(b, p);
        LinearLayout f = horizontal();
        f.setPadding(dp(12), dp(6), dp(12), dp(8));
        List<String> todos = new ArrayList<String>();
        todos.add("");
        todos.addAll(donos);
        for (final String x : todos) {
            boolean on = x.equals(atual);
            TextView k = texto(x.isEmpty() ? "Todos" : x.equals(eu) ? "Meus" : x, 13, on ? t.fundo : t.texto);
            k.setGravity(Gravity.CENTER);
            k.setPadding(dp(16), 0, dp(16), 0);
            k.setBackground(toque(caixa(on ? t.destaque : t.fundo, on ? 0 : t.linha, 18), 18));
            k.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.dono(x); } });
            LinearLayout.LayoutParams q = lp(-2, dp(36));
            q.setMargins(dp(4), 0, dp(4), 0);
            f.addView(k, q);
        }
        TextView g = texto(MAIS + " Organização", 13, t.destaque);
        g.setGravity(Gravity.CENTER);
        g.setPadding(dp(16), 0, dp(16), 0);
        g.setBackground(toque(caixa(t.fundo, t.destaque, 18), 18));
        g.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.liberarOrganizacao(); } });
        LinearLayout.LayoutParams z = lp(-2, dp(36));
        z.setMargins(dp(4), 0, dp(4), 0);
        f.addView(g, z);
        HorizontalScrollView s = new HorizontalScrollView(c);
        s.setHorizontalScrollBarEnabled(false);
        s.addView(f, new ViewGroup.LayoutParams(-2, -2));
        l.addView(s, lp(-1, -2));
        return l;
    }

    View item(final GitHub.Item i, boolean noTablet) {
        LinearLayout h = horizontal();
        h.setPadding(dp(20), dp(11), dp(20), dp(11));
        LinearLayout m = vertical();
        m.addView(linha1((i.privado ? CADEADO + " " : "") + i.nome.substring(i.nome.indexOf('/') + 1), 15, t.texto));
        TextView s = linha1(i.dono + (i.descricao.isEmpty() ? "" : " · " + i.descricao), 12, t.apagado);
        s.setPadding(0, dp(2), 0, 0);
        m.addView(s);
        h.addView(m, peso(-2));
        TextView q = texto(noTablet ? CERTO + " no tablet" : i.atualizado > 0 ? Dados.haQuanto(i.atualizado) : "", 12, noTablet ? t.cores[2] : t.apagado);
        q.setPadding(dp(12), 0, 0, 0);
        h.addView(q);
        h.setBackground(new RippleDrawable(ColorStateList.valueOf(t.linha), null, new ColorDrawable(Color.WHITE)));
        return h;
    }

    View recado(String s) {
        TextView v = texto(s, 14, t.apagado);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(32), dp(48), dp(32), dp(48));
        return v;
    }

    // ── cores ──────────────────────────────────────────────────────────

    View cores(boolean primeira, int altura) {
        LinearLayout l = vertical();
        TextView n = texto("Escolha as cores", 22, t.texto);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView s = texto("Dá para trocar depois no botão de paleta.", 13, t.apagado);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(8), 0, dp(14));
        l.addView(s);
        int cols = largura > altura || largura >= dp(600) ? 3 : 2, vao = dp(8);
        int lado = Math.min((largura - dp(48)) / cols - 2 * vao, dp(260));
        if (cols == 3) lado = Math.max(dp(130), Math.min(lado, (altura - dp(210)) / 2 - 2 * vao));
        List<Tema> todos = Tema.todos(c);
        LinearLayout linha = null;
        for (int i = 0; i < todos.size(); i++) {
            if (i % cols == 0) {
                linha = new LinearLayout(c);
                linha.setGravity(Gravity.CENTER);
                l.addView(linha);
            }
            final Tema x = todos.get(i);
            TemaView v = new TemaView(c, x, x.id.equals(t.id), fonte, t.linha);
            v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View w) { a.tema(x.id); } });
            LinearLayout.LayoutParams p = lp(lado, lado);
            p.setMargins(vao, vao, vao, vao);
            linha.addView(v, p);
        }
        if (!primeira) {
            TextView f = vazado("Fechar", 15);
            f.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.voltar(); } });
            LinearLayout.LayoutParams p = lp(dp(180), dp(46));
            p.setMargins(0, dp(12), 0, 0);
            l.addView(f, p);
        }
        return centro(l);
    }
}
