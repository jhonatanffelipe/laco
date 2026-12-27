package br.com.jhonatan.laco;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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
        void menu(View ancora);
        void sincronizar(Repo r);
        void sincronizarVarios();
        void opcoes(Repo r, View ancora);
        void marcou();
        void dono(String d);
        void liberarOrganizacao();
        void escolher(GitHub.Item i);
        void trocarTema();
    }

    final Context c;
    final Tema t;
    final Letras letra;
    final Acoes a;
    private final float d;
    private final int largura;
    /** Cabe a corda ao lado do nome; no celular ela desce para baixo dele. */
    private final boolean amplo;

    Telas(Context c, Tema t, Letras letra, Acoes a, int larguraPx) {
        this.c = c;
        this.t = t;
        this.letra = letra;
        this.a = a;
        this.d = c.getResources().getDisplayMetrics().density;
        this.largura = larguraPx;
        this.amplo = larguraPx >= dp(720);
    }

    int dp(float v) { return Math.round(v * d); }

    // ── peças ──────────────────────────────────────────────────────────

    TextView texto(String s, int sp, int cor) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(cor);
        v.setTypeface(letra.comum);
        return v;
    }

    private TextView forte(String s, int sp, int cor) {
        TextView v = texto(s, sp, cor);
        v.setTypeface(letra.forte);
        return v;
    }

    private TextView titulo(String s, int sp, int cor) {
        TextView v = texto(s, sp, cor);
        v.setTypeface(letra.titulo);
        return v;
    }

    private static TextView umaLinha(TextView v) {
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    GradientDrawable caixa(int fundo, int borda, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fundo);
        g.setCornerRadius(dp(raio));
        if (borda != 0) g.setStroke(dp(2), borda);
        return g;
    }

    private RippleDrawable toque(GradientDrawable fundo, float raio) {
        return new RippleDrawable(ColorStateList.valueOf((t.destaque & 0xffffff) | 0x40000000), fundo, caixa(Color.WHITE, 0, raio));
    }

    /** Botão com um desenho e um texto lado a lado. */
    final class Botao {
        final LinearLayout raiz = horizontal();
        final TextView nome;
        final Sinal sinal;

        Botao(String qual, String s, int sp, int cor, View.OnClickListener l) {
            raiz.setGravity(Gravity.CENTER);
            sinal = qual == null ? null : new Sinal(c, qual, dp(sp * 1.3f), cor);
            if (sinal != null) {
                LinearLayout.LayoutParams p = lp(dp(sp * 1.3f), dp(sp * 1.3f));
                p.setMargins(0, 0, dp(sp * .5f), 0);
                raiz.addView(sinal, p);
            }
            nome = umaLinha(forte(s, sp, cor));
            raiz.addView(nome);
            raiz.setPadding(dp(16), 0, dp(sinal == null ? 16 : 18), 0);
            raiz.setOnClickListener(l);
        }
    }

    private View cheio(String qual, String s, int sp, View.OnClickListener l) {
        Botao b = new Botao(qual, s, sp, t.sobre, l);
        b.raiz.setBackground(toque(caixa(t.destaque, 0, 4), 4));
        return b.raiz;
    }

    private View vazado(String qual, String s, int sp, int cor, View.OnClickListener l) {
        Botao b = new Botao(qual, s, sp, cor, l);
        b.raiz.setBackground(toque(caixa(Color.TRANSPARENT, t.apagado, 4), 4));
        return b.raiz;
    }

    private Sinal icone(String qual, int cor, String fala, View.OnClickListener l) {
        Sinal v = new Sinal(c, qual, dp(24), cor);
        v.setBackground(toque(caixa(Color.TRANSPARENT, 0, 4), 4));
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

    /** O ícone do app: a corda entre duas pontas. */
    final class Logo extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Logo(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float w = getWidth(), e = w / 1024f * 1.2f, o = w / 2 - 512 * e;
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.destaque);
            k.drawRoundRect(new RectF(0, 0, w, w), w * .12f, w * .12f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(t.sobre);
            p.setStrokeWidth(88 * e);
            k.drawPath(Sinal.caminho("M 352 624 C 440 790 520 700 520 512 C 520 324 592 246 676 398", o, o, e), p);
            p.setStrokeWidth(72 * e);
            k.drawCircle(o + 310 * e, o + 552 * e, 74 * e, p);
            k.drawCircle(o + 714 * e, o + 472 * e, 74 * e, p);
        }
    }

    /** Caixa de marcar. */
    final class Marca extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean on;
        Marca(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float s = dp(24), x = (getWidth() - s) / 2, y = (getHeight() - s) / 2, r = dp(3);
            p.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.5f));
            p.setColor(on ? t.destaque : t.apagado);
            k.drawRoundRect(new RectF(x, y, x + s, y + s), r, r, p);
            if (!on) return;
            Path q = new Path();
            q.moveTo(x + s * .26f, y + s * .53f);
            q.lineTo(x + s * .43f, y + s * .70f);
            q.lineTo(x + s * .75f, y + s * .32f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.5f));
            p.setColor(t.sobre);
            k.drawPath(q, p);
        }
    }

    // ── entrada ────────────────────────────────────────────────────────

    View entrada(boolean comLogin) {
        LinearLayout l = vertical();
        l.addView(new Logo(c), lp(dp(96), dp(96)));
        TextView n = texto("Laço", 36, t.texto);
        n.setTypeface(letra.marca);
        n.setPadding(0, dp(10), 0, 0);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView s = texto("Seus repositórios do GitHub no tablet,\nsincronizados com um toque.", 17, t.apagado);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(8), 0, dp(28));
        l.addView(s);
        if (comLogin) {
            l.addView(cheio(null, "Entrar com o GitHub", 18, new View.OnClickListener() { @Override public void onClick(View v) { a.entrar(); } }), lp(dp(300), dp(56)));
        }
        TextView k = forte("Usar um token de acesso", 16, t.destaqueTexto);
        k.setPadding(dp(12), dp(16), dp(12), dp(12));
        k.setGravity(Gravity.CENTER);
        k.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.usarToken(); } });
        l.addView(k);
        return centro(l);
    }

    View codigo(String codigo, String situacao) {
        LinearLayout l = vertical();
        TextView n = titulo("Digite este código no GitHub", 24, t.texto);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView k = texto(codigo, 42, t.texto);
        k.setTypeface(letra.marca);
        k.setLetterSpacing(.06f);
        k.setGravity(Gravity.CENTER);
        k.setBackground(caixa(t.barra, t.apagado, 4));
        k.setPadding(dp(28), dp(16), dp(28), dp(16));
        LinearLayout.LayoutParams p = lp(-2, -2);
        p.setMargins(0, dp(20), 0, dp(20));
        l.addView(k, p);
        l.addView(cheio(null, "Copiar e abrir o GitHub", 18, new View.OnClickListener() { @Override public void onClick(View v) { a.copiarCodigo(); } }), lp(dp(300), dp(56)));
        TextView s = texto(situacao, 16, t.apagado);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(18), 0, dp(6));
        l.addView(s);
        TextView x = forte("Cancelar", 16, t.destaqueTexto);
        x.setPadding(dp(16), dp(12), dp(16), dp(12));
        x.setGravity(Gravity.CENTER);
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.cancelar(); } });
        l.addView(x);
        return centro(l);
    }

    // ── início ─────────────────────────────────────────────────────────

    /** A barra de cima. Na tela inicial, `resumo` diz como estão os repositórios e fica ao lado do nome, se couber. */
    private View topo(String nome, boolean voltar, TextView resumo, boolean adicionar) {
        LinearLayout b = horizontal();
        b.setBackgroundColor(t.topo);
        b.setPadding(voltar ? dp(4) : dp(16), 0, dp(6), 0);
        if (voltar) b.addView(icone(Sinal.VOLTAR, t.noTopo, "Voltar", new View.OnClickListener() { @Override public void onClick(View v) { a.voltar(); } }), lp(dp(52), dp(52)));
        else b.addView(new Logo(c), lp(dp(36), dp(36)));
        TextView n = umaLinha(titulo(nome, 24, t.noTopo));
        n.setTypeface(letra.marca);
        n.setPadding(voltar ? dp(4) : dp(10), 0, dp(18), 0);
        b.addView(n);
        if (resumo != null) {
            View v = new View(c);
            v.setBackgroundColor(t.apagado);
            b.addView(v, lp(dp(2), dp(30)));
            resumo.setTextColor(t.noTopo);
            resumo.setPadding(dp(18), 0, dp(12), 0);
            b.addView(resumo, peso(-2));
        } else b.addView(new View(c), peso(1));
        if (adicionar) {
            LinearLayout.LayoutParams p = lp(-2, dp(48));
            p.setMargins(0, 0, dp(6), 0);
            b.addView(botaoAdicionar(t.noTopo), p);
        }
        if (!voltar) {
            b.addView(icone(t.claro ? Sinal.LUA : Sinal.SOL, t.noTopo, t.claro ? "Mudar para o tema escuro" : "Mudar para o tema claro", new View.OnClickListener() { @Override public void onClick(View v) { a.trocarTema(); } }), lp(dp(48), dp(48)));
            b.addView(icone(Sinal.MENU, t.noTopo, "Menu", new View.OnClickListener() { @Override public void onClick(View v) { a.menu(v); } }), lp(dp(48), dp(48)));
        }
        return b;
    }

    private View botaoAdicionar(int cor) {
        return vazado(Sinal.MAIS, "Adicionar", 17, cor, new View.OnClickListener() { @Override public void onClick(View v) { a.adicionar(); } });
    }

    /** Nome com cadeado, se for privado, e uma linha de detalhe embaixo. */
    private LinearLayout nome(String s, boolean privado, View detalhe) {
        LinearLayout m = vertical(), h = horizontal();
        if (privado) {
            LinearLayout.LayoutParams p = lp(dp(16), dp(16));
            p.setMargins(0, 0, dp(6), 0);
            h.addView(new Sinal(c, Sinal.CADEADO, dp(16), t.texto), p);
        }
        h.addView(umaLinha(forte(s, 20, t.texto)));
        m.addView(h);
        m.addView(detalhe);
        return m;
    }

    /** Uma linha da lista, atualizada no lugar enquanto o trabalho anda. */
    final class Cartao {
        final Repo r;
        final LinearLayout raiz = horizontal();
        final Marca marca = new Marca(c);
        final Corda corda = new Corda(c, t, letra);
        final Sinal sinal = new Sinal(c, Sinal.CERTO, dp(18), t.okTexto), botao;
        final TextView situacao = forte("", 15, t.apagado);

        Cartao(final Repo r) {
            this.r = r;
            LinearLayout onde = horizontal();
            onde.addView(umaLinha(texto(r.dono(), 15, t.apagado)));
            LinearLayout.LayoutParams p = lp(dp(16), dp(16));
            p.setMargins(dp(6), 0, dp(6), 0);
            onde.addView(new Sinal(c, Sinal.PASTA, dp(16), t.apagado), p);
            onde.addView(umaLinha(texto(bonito(r.pasta), 15, t.apagado)), peso(-2));
            LinearLayout m = nome(r.curto(), r.privado, onde);

            LinearLayout s = horizontal();
            s.addView(sinal, lp(dp(18), dp(18)));
            situacao.setMaxLines(3);
            situacao.setEllipsize(TextUtils.TruncateAt.END);
            situacao.setPadding(dp(8), 0, 0, 0);
            s.addView(situacao, peso(-2));
            LinearLayout ligacao = vertical();
            ligacao.addView(corda, lp(-1, dp(40)));
            ligacao.addView(s, lp(-1, -2));

            botao = icone(Sinal.SINC, t.texto, "Sincronizar " + r.curto(), new View.OnClickListener() { @Override public void onClick(View v) { a.sincronizar(r); } });
            View mais = icone(Sinal.OPCOES, t.texto, "Opções de " + r.curto(), new View.OnClickListener() { @Override public void onClick(View v) { a.opcoes(r, v); } });
            raiz.addView(marca, lp(dp(50), dp(50)));
            if (amplo) {
                raiz.addView(m, peso(-2));
                LinearLayout.LayoutParams q = lp(dp(LIGACAO), -2);
                q.setMargins(dp(12), 0, dp(14), 0);
                raiz.addView(ligacao, q);
                raiz.addView(botao, lp(dp(48), dp(48)));
                raiz.addView(mais, lp(dp(48), dp(48)));
                raiz.setPadding(dp(4), dp(6), dp(10), dp(8));
            } else {
                raiz.setGravity(Gravity.TOP);
                LinearLayout h = horizontal(), v = vertical();
                h.addView(m, peso(-2));
                h.addView(botao, lp(dp(48), dp(48)));
                h.addView(mais, lp(dp(48), dp(48)));
                v.addView(h);
                LinearLayout.LayoutParams q = lp(-1, -2);
                q.setMargins(0, 0, dp(10), 0);
                v.addView(ligacao, q);
                raiz.addView(v, peso(-2));
                raiz.setPadding(0, dp(8), dp(4), dp(12));
            }
            raiz.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                r.marcado = !r.marcado;
                atualizar();
                a.marcou();
            } });
            atualizar();
        }

        void atualizar() {
            boolean rodando = r.estado != Repo.PARADO;
            raiz.setBackground(toque(caixa(r.marcado ? t.barra : t.fundo, 0, 0), 0));
            marca.on = r.marcado;
            marca.invalidate();
            String s, qual;
            int cor;
            if (rodando) {
                boolean fila = r.estado == Repo.FILA;
                s = r.etapa + (r.porcento >= 0 ? " " + r.porcento + "%" : "…");
                cor = fila ? t.apagado : t.mudTexto;
                qual = fila ? Sinal.FILA : Sinal.SINC;
                corda.estado = fila ? Corda.PONTILHADA : Corda.ANDANDO;
            } else if (r.erro) {
                s = r.resumo;
                cor = t.erroTexto;
                qual = Sinal.ALERTA;
                corda.estado = Corda.PARTIDA;
            } else if (r.mudancas > 0) {
                s = (r.mudancas == 1 ? "1 mudança para enviar" : r.mudancas + " mudanças para enviar") + ", " + Dados.haQuanto(r.quando);
                cor = t.mudTexto;
                qual = Sinal.SOBE;
                corda.estado = Corda.FROUXA;
            } else {
                boolean novo = r.quando == 0;
                s = novo ? "Ainda não sincronizado" : r.resumo + ", " + Dados.haQuanto(r.quando);
                cor = novo ? t.apagado : t.okTexto;
                qual = novo ? Sinal.NOVO : Sinal.CERTO;
                corda.estado = novo ? Corda.PONTILHADA : Corda.EM_DIA;
            }
            situacao.setText(s);
            situacao.setTextColor(cor);
            sinal.mudar(qual, cor);
            corda.mudancas = r.mudancas;
            corda.porcento = r.porcento;
            corda.invalidate();
            boolean chama = corda.estado == Corda.FROUXA;
            botao.setBackground(toque(caixa(chama ? t.destaque : t.barra, 0, 4), 4));
            botao.mudar(Sinal.SINC, chama ? t.sobre : t.texto);
            botao.setEnabled(!rodando);
            botao.setAlpha(rodando ? .4f : 1f);
            raiz.setContentDescription(r.curto() + (r.marcado ? ", selecionado" : ""));
        }
    }

    /** Largura da corda no tablet, em dp. */
    private static final int LIGACAO = 330;

    static String bonito(String p) {
        String b = "/storage/emulated/0";
        return p.equals(b) ? "Tablet" : p.startsWith(b + "/") ? p.substring(b.length() + 1) : p;
    }

    /** O que a MainActivity guarda da tela inicial para atualizar sem remontar. */
    static final class Inicio {
        View raiz;
        Botao botao;
        TextView resumo;
        final List<Cartao> cartoes = new ArrayList<Cartao>();
    }

    private View risco() {
        View v = new View(c);
        v.setBackgroundColor(t.linha);
        return v;
    }

    Inicio inicio(List<Repo> repos) {
        Inicio o = new Inicio();
        boolean tem = !repos.isEmpty();
        if (tem) {
            o.resumo = titulo("", amplo ? 21 : 19, t.texto);
            o.resumo.setMaxLines(amplo ? 1 : 2);
            o.resumo.setEllipsize(TextUtils.TruncateAt.END);
        }
        LinearLayout l = vertical();
        l.setBackgroundColor(t.fundo);
        l.addView(topo("Laço", false, amplo ? o.resumo : null, amplo && tem), lp(-1, dp(64)));
        if (tem && !amplo) {
            LinearLayout h = horizontal();
            h.setPadding(dp(16), dp(10), dp(12), dp(6));
            h.addView(o.resumo, peso(-2));
            h.addView(botaoAdicionar(t.texto), lp(-2, dp(48)));
            l.addView(h);
        }
        LinearLayout corpo = vertical();
        if (tem && amplo) {
            LinearLayout h = horizontal();
            h.setPadding(dp(54), dp(9), dp(10), dp(3));
            h.addView(forte(repos.size() == 1 ? "1 repositório" : repos.size() + " repositórios", 15, t.apagado), peso(-2));
            LinearLayout e = horizontal();
            e.addView(forte("No tablet", 15, t.apagado), peso(-2));
            e.addView(forte("No GitHub", 15, t.apagado));
            LinearLayout.LayoutParams p = lp(dp(LIGACAO), -2);
            p.setMargins(0, 0, dp(14 + 96), 0);
            h.addView(e, p);
            corpo.addView(h);
        }
        for (Repo r : repos) {
            Cartao k = new Cartao(r);
            if (!o.cartoes.isEmpty()) corpo.addView(risco(), lp(-1, dp(1)));
            o.cartoes.add(k);
            corpo.addView(k.raiz, lp(-1, -2));
        }
        if (!tem) {
            corpo.setGravity(Gravity.CENTER);
            corpo.setPadding(dp(24), dp(24), dp(24), dp(24));
            Corda k = new Corda(c, t, letra);
            k.estado = Corda.PONTILHADA;
            corpo.addView(k, lp(dp(240), dp(44)));
            TextView v = titulo("Nenhum repositório no tablet ainda", 24, t.texto);
            v.setGravity(Gravity.CENTER);
            v.setPadding(0, dp(14), 0, dp(6));
            corpo.addView(v);
            TextView e = texto("Escolha um do GitHub e a pasta onde ele vai ficar.", 16, t.apagado);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, 0, 0, dp(22));
            corpo.addView(e);
            corpo.addView(cheio(Sinal.MAIS, "Adicionar repositório", 18, new View.OnClickListener() { @Override public void onClick(View v) { a.adicionar(); } }), lp(dp(290), dp(56)));
        }
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.addView(corpo, new FrameLayout.LayoutParams(-1, -2));
        l.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        if (tem) {
            o.botao = new Botao(Sinal.SINC, "", 24, t.sobre, new View.OnClickListener() { @Override public void onClick(View v) { a.sincronizarVarios(); } });
            o.botao.nome.setTypeface(letra.marca);
            l.addView(o.botao.raiz, lp(-1, dp(76)));
            rodape(o);
        }
        o.raiz = l;
        return o;
    }

    /** Atualiza o resumo de cima e o botão de baixo. */
    void rodape(Inicio o) {
        if (o.botao == null) return;
        int m = 0, livres = 0, andando = 0, enviar = 0, erros = 0, novos = 0;
        for (Cartao k : o.cartoes) {
            Repo r = k.r;
            if (r.marcado) m++;
            if (r.estado == Repo.PARADO) livres++;
            if (r.estado == Repo.RODANDO) andando++;
            if (r.erro) erros++; else if (r.mudancas > 0) enviar++; else if (r.quando == 0) novos++;
        }
        int ocupados = o.cartoes.size() - livres;
        String s = "";
        if (enviar > 0) s = enviar + " para enviar";
        if (novos > 0) s += (s.isEmpty() ? "" : ", ") + (novos == 1 ? "1 novo" : novos + " novos");
        if (erros > 0) s += (s.isEmpty() ? "" : ", ") + erros + " com erro";
        o.resumo.setText(ocupados > 0 ? andando + " de " + ocupados + " em andamento" : s.isEmpty() ? "Tudo em dia" : s);
        boolean pode = livres > 0, todos = m == 0 || m == o.cartoes.size();
        int cor = pode ? t.sobre : t.texto;
        o.botao.nome.setText(!pode ? "Sincronizando…" : todos ? "Sincronizar tudo" : m == 1 ? "Sincronizar 1 selecionado" : "Sincronizar " + m + " selecionados");
        o.botao.nome.setTextColor(cor);
        o.botao.sinal.mudar(Sinal.SINC, cor);
        o.botao.raiz.setBackground(toque(caixa(pode ? t.destaque : t.barra, 0, 0), 0));
        o.botao.raiz.setEnabled(pode);
    }

    // ── lista do GitHub ────────────────────────────────────────────────

    /** Cabeçalho da lista: busca (criada fora) e as contas. */
    View listaTopo(View busca, List<String> donos, String atual, String eu) {
        LinearLayout l = vertical();
        l.setBackgroundColor(t.fundo);
        l.addView(topo("Adicionar repositório", true, null, false), lp(-1, dp(64)));
        LinearLayout b = horizontal();
        b.setBackground(caixa(t.fundo, t.apagado, 4));
        b.addView(new Sinal(c, Sinal.BUSCA, dp(22), t.apagado), lp(dp(48), dp(48)));
        b.addView(busca, peso(-1));
        LinearLayout.LayoutParams p = lp(-1, dp(52));
        p.setMargins(dp(16), dp(14), dp(16), dp(4));
        l.addView(b, p);
        LinearLayout f = horizontal();
        f.setPadding(dp(12), dp(6), dp(12), dp(8));
        List<String> todos = new ArrayList<String>();
        todos.add("");
        todos.addAll(donos);
        for (final String x : todos) {
            boolean on = x.equals(atual);
            TextView k = forte(x.isEmpty() ? "Todos" : x.equals(eu) ? "Meus" : x, 16, on ? t.sobre : t.texto);
            k.setGravity(Gravity.CENTER);
            k.setPadding(dp(18), 0, dp(18), 0);
            k.setBackground(toque(caixa(on ? t.destaque : t.barra, 0, 4), 4));
            k.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.dono(x); } });
            LinearLayout.LayoutParams q = lp(-2, dp(48));
            q.setMargins(dp(4), 0, dp(4), 0);
            f.addView(k, q);
        }
        LinearLayout.LayoutParams z = lp(-2, dp(48));
        z.setMargins(dp(4), 0, dp(4), 0);
        f.addView(vazado(Sinal.MAIS, "Organização", 16, t.texto, new View.OnClickListener() { @Override public void onClick(View v) { a.liberarOrganizacao(); } }), z);
        HorizontalScrollView s = new HorizontalScrollView(c);
        s.setHorizontalScrollBarEnabled(false);
        s.addView(f, new ViewGroup.LayoutParams(-2, -2));
        l.addView(s, lp(-1, -2));
        return l;
    }

    View item(final GitHub.Item i, boolean noTablet) {
        LinearLayout h = horizontal();
        h.setPadding(dp(20), dp(11), dp(20), dp(11));
        h.addView(nome(i.nome.substring(i.nome.indexOf('/') + 1), i.privado, umaLinha(texto(i.dono + (i.descricao.isEmpty() ? "" : ", " + i.descricao), 15, t.apagado))), peso(-2));
        if (noTablet) {
            LinearLayout.LayoutParams p = lp(dp(18), dp(18));
            p.setMargins(dp(12), 0, dp(6), 0);
            h.addView(new Sinal(c, Sinal.CERTO, dp(18), t.okTexto), p);
        }
        TextView q = noTablet ? forte("no tablet", 15, t.okTexto) : texto(i.atualizado > 0 ? Dados.haQuanto(i.atualizado) : "", 15, t.apagado);
        if (!noTablet) q.setPadding(dp(12), 0, 0, 0);
        h.addView(q);
        h.setBackground(new RippleDrawable(ColorStateList.valueOf(t.linha), null, new ColorDrawable(Color.WHITE)));
        return h;
    }

    View recado(String s) {
        TextView v = texto(s, 17, t.apagado);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(32), dp(48), dp(32), dp(48));
        return v;
    }
}
