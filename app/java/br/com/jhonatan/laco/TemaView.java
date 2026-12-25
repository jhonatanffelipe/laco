package br.com.jhonatan.laco;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Cartão quadrado com uma prévia do tema. */
final class TemaView extends View {
    private final Tema t;
    private final boolean atual;
    private final int moldura;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    TemaView(Context c, Tema t, boolean atual, Typeface fonte, int moldura) {
        super(c);
        this.t = t;
        this.atual = atual;
        this.moldura = moldura;
        d = getResources().getDisplayMetrics().density;
        p.setTypeface(fonte);
        setContentDescription("Tema " + t.nome + (atual ? ", em uso" : ""));
        setClickable(true);
        setFocusable(true);
    }

    @Override
    protected void onMeasure(int w, int h) {
        int s = MeasureSpec.getSize(w);
        setMeasuredDimension(s, s);
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = getWidth(), b = (atual ? 3 : 1) * d, r = 12 * d;
        RectF box = new RectF(b, b, s - b, s - b);
        p.setStyle(Paint.Style.FILL);
        p.setColor(t.fundo);
        c.drawRoundRect(box, r, r, p);
        c.save();
        Path clip = new Path();
        clip.addRoundRect(box, r, r, Path.Direction.CW);
        c.clipPath(clip);
        // topo
        p.setColor(t.barra);
        c.drawRect(0, 0, s, s * .13f, p);
        p.setColor(t.cores[5]);
        c.drawCircle(s * .12f, s * .072f, s * .024f, p);
        p.setColor(t.texto);
        c.drawRoundRect(new RectF(s * .18f, s * .06f, s * .34f, s * .084f), d, d, p);
        // três repositórios e o botão
        int[] cor = {2, 3, 1};
        for (int i = 0; i < 3; i++) {
            float y = s * (.19f + i * .145f);
            p.setColor(t.barra);
            c.drawRoundRect(new RectF(s * .07f, y, s * .93f, y + s * .12f), 5 * d, 5 * d, p);
            p.setColor(i == 0 ? t.destaque : t.apagado);
            c.drawRoundRect(new RectF(s * .11f, y + s * .04f, s * .15f, y + s * .08f), 2 * d, 2 * d, p);
            p.setColor(t.texto);
            c.drawRoundRect(new RectF(s * .20f, y + s * .028f, s * (.52f - i * .06f), y + s * .05f), d, d, p);
            p.setColor(t.cores[cor[i]]);
            c.drawRoundRect(new RectF(s * .20f, y + s * .07f, s * (.62f - i * .05f), y + s * .088f), d, d, p);
            p.setColor(t.destaque);
            c.drawCircle(s * .85f, y + s * .06f, s * .022f, p);
        }
        p.setColor(t.destaque);
        c.drawRoundRect(new RectF(s * .2f, s * .635f, s * .8f, s * .705f), 6 * d, 6 * d, p);
        // nome
        p.setColor(t.texto);
        p.setTextSize(s * .085f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(t.nome, s / 2, s * .81f, p);
        // amostras
        float n = s * .085f, sx = s / 2 - n * 3.5f;
        int[] am = {1, 3, 2, 6, 4, 5};
        for (int i = 0; i < am.length; i++) {
            p.setColor(t.cores[am[i]]);
            c.drawCircle(sx + n * (i + 1), s * .895f, n * .33f, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(b);
        p.setColor(atual ? t.destaque : moldura);
        c.drawRoundRect(new RectF(b / 2, b / 2, s - b / 2, s - b / 2), r, r, p);
        p.setStyle(Paint.Style.FILL);
    }
}
