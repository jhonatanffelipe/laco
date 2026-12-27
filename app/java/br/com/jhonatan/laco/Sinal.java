package br.com.jhonatan.laco;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Um ícone da interface, desenhado em linhas numa grade de 24. */
final class Sinal extends View {
    static final String
        SINC = "M 4.5 10 C 5.37 6.95 7.96 4.71 11.1 4.28 C 14.24 3.84 17.34 5.3 19 8 M 19.5 14 C 18.63 17.05 16.04 19.29 12.9 19.72 C 9.76 20.16 6.66 18.7 5 16 M 19.5 3.5 L 19.5 8.3 L 14.7 8.3 M 4.5 20.5 L 4.5 15.7 L 9.3 15.7",
        CERTO = "M 4.5 12.5 L 10 18 L 19.5 7",
        ALERTA = "M 12 4 L 21.5 20 L 2.5 20 Z M 12 10 L 12 14.5 M 12 17.2 L 12 17.3",
        SOBE = "M 12 20 L 12 5 M 5.5 11.5 L 12 5 L 18.5 11.5",
        MAIS = "M 12 5 L 12 19 M 5 12 L 19 12",
        MENU = "M 4 7 L 20 7 M 4 12 L 20 12 M 4 17 L 20 17",
        OPCOES = "M 12 5 L 12 5.01 M 12 12 L 12 12.01 M 12 19 L 12 19.01",
        CADEADO = "M 7 11.5 L 17 11.5 L 17 19.5 L 7 19.5 Z M 7 14.2 L 17 14.2 M 7 16.8 L 17 16.8 M 8 10.5 L 8 7.5 C 8 5.29 9.79 3.5 12 3.5 C 14.21 3.5 16 5.29 16 7.5 L 16 10.5",
        PASTA = "M 3 6.5 L 10 6.5 L 12 9 L 21 9 L 21 19 L 3 19 Z",
        LUA = "M 20 14.5 C 18.88 18.44 15.12 21.02 11.04 20.64 C 6.97 20.26 3.74 17.03 3.36 12.96 C 2.98 8.88 5.56 5.12 9.5 4 C 6.6 6.9 6.6 11.6 9.5 14.5 C 12.4 17.4 17.1 17.4 20 14.5 Z",
        SOL = "M 8 12 C 8 9.79 9.79 8 12 8 C 14.21 8 16 9.79 16 12 C 16 14.21 14.21 16 12 16 C 9.79 16 8 14.21 8 12 Z M 12 2.5 L 12 4.5 M 12 19.5 L 12 21.5 M 2.5 12 L 4.5 12 M 19.5 12 L 21.5 12 M 5.3 5.3 L 6.7 6.7 M 17.3 17.3 L 18.7 18.7 M 5.3 18.7 L 6.7 17.3 M 17.3 6.7 L 18.7 5.3",
        FILA = "M 3.5 12 C 3.5 7.31 7.31 3.5 12 3.5 C 16.69 3.5 20.5 7.31 20.5 12 C 20.5 16.69 16.69 20.5 12 20.5 C 7.31 20.5 3.5 16.69 3.5 12 Z M 12 7 L 12 12 L 15.5 14",
        NOVO = "M 3.5 12 C 3.5 7.31 7.31 3.5 12 3.5 C 16.69 3.5 20.5 7.31 20.5 12 C 20.5 16.69 16.69 20.5 12 20.5 C 7.31 20.5 3.5 16.69 3.5 12 Z",
        VOLTAR = "M 20 12 L 4.5 12 M 11 5.5 L 4.5 12 L 11 18.5",
        BUSCA = "M 4 10.5 C 4 6.91 6.91 4 10.5 4 C 14.09 4 17 6.91 17 10.5 C 17 14.09 14.09 17 10.5 17 C 6.91 17 4 14.09 4 10.5 Z M 15.5 15.5 L 20.5 20.5";

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float lado;
    private String qual;
    private int cor;

    /** `lado` é o tamanho do desenho, em pixels; a área de toque pode ser maior. */
    Sinal(Context c, String qual, float lado, int cor) {
        super(c);
        this.qual = qual;
        this.lado = lado;
        this.cor = cor;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void mudar(String q, int c) { qual = q; cor = c; invalidate(); }

    /** Lê o desenho com os comandos M, L, C e Z. */
    static Path caminho(String s, float x, float y, float e) {
        Path q = new Path();
        String[] t = s.split(" ");
        float[] v = new float[6];
        for (int i = 0; i < t.length; ) {
            char k = t[i++].charAt(0);
            int n = k == 'C' ? 6 : k == 'Z' ? 0 : 2;
            for (int j = 0; j < n; j++) v[j] = Float.parseFloat(t[i++]) * e + (j % 2 == 0 ? x : y);
            if (k == 'M') q.moveTo(v[0], v[1]);
            else if (k == 'L') q.lineTo(v[0], v[1]);
            else if (k == 'C') q.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
            else q.close();
        }
        return q;
    }

    @Override protected void onDraw(Canvas k) {
        float e = lado / 24f;
        p.setColor(cor);
        p.setStrokeWidth((qual == OPCOES ? 4 : qual == CADEADO ? 3 : 2.5f) * e);
        p.setPathEffect(qual == NOVO ? new DashPathEffect(new float[]{3 * e, 3.7f * e}, 0) : null);
        k.drawPath(caminho(qual, (getWidth() - lado) / 2, (getHeight() - lado) / 2, e), p);
    }
}
