package br.com.jhonatan.laco;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/**
 * A corda entre o tablet e o GitHub. Esticada: em dia. Frouxa, com o número de mudanças: falta enviar.
 * Partida: deu erro. Pontilhada: na fila ou nunca sincronizado. Enchendo: trabalhando.
 */
final class Corda extends View {
    static final int EM_DIA = 0, FROUXA = 1, PARTIDA = 2, PONTILHADA = 3, ANDANDO = 4;

    private final Tema t;
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), n = new Paint(Paint.ANTI_ALIAS_FLAG);
    int estado, mudancas, porcento;

    Corda(Context c, Tema t, Letras l) {
        super(c);
        this.t = t;
        d = getResources().getDisplayMetrics().density;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        n.setTypeface(l.marca);
        n.setTextAlign(Paint.Align.CENTER);
        n.setColor(t.sobre);
    }

    private void fio(Canvas k, Path q, int cor) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7 * d);
        p.setColor(cor);
        k.drawPath(q, p);
        p.setPathEffect(null);
    }

    private void reta(Canvas k, float x1, float x2, float y, int cor) {
        Path q = new Path();
        q.moveTo(x1, y);
        q.lineTo(x2, y);
        fio(k, q, cor);
    }

    private void ponta(Canvas k, float x, float y, int cor) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(t.fundo);
        k.drawCircle(x, y, 9 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5 * d);
        p.setColor(cor);
        k.drawCircle(x, y, 9 * d, p);
    }

    /** Uma metade da corda partida, com dois fiapos na ponta solta; `l` é 1 para a direita e -1 para a esquerda. */
    private void metade(Canvas k, float de, float ate, float y, int l) {
        Path q = new Path();
        q.moveTo(de, y);
        q.lineTo(ate, y);
        q.lineTo(ate + 10 * l * d, y - 9 * d);
        q.moveTo(ate, y);
        q.lineTo(ate + 11 * l * d, y + 8 * d);
        fio(k, q, t.erroFundo);
    }

    @Override protected void onDraw(Canvas k) {
        float y = getHeight() / 2f, a = 14 * d, b = getWidth() - 14 * d, a2 = a + 12 * d, b2 = b - 12 * d, m = (a + b) / 2;
        switch (estado) {
            case EM_DIA:
                reta(k, a2, b2, y, t.okTexto);
                ponta(k, a, y, t.okTexto);
                ponta(k, b, y, t.okTexto);
                break;
            case FROUXA: {
                float q = (b2 - a2) / 3.1f;
                Path f = new Path();
                f.moveTo(a2 + 14 * d, y);
                f.cubicTo(a2 + q, y + 17 * d, a2 + q * 1.2f, y - 18 * d, m, y - 2 * d);
                f.cubicTo(2 * m - a2 - q * 1.2f, y + 14 * d, b2 - q * .7f, y + 17 * d, b2, y);
                fio(k, f, t.mudFundo);
                ponta(k, b, y, t.apagado);
                p.setStyle(Paint.Style.FILL);
                p.setColor(t.destaque);
                k.drawCircle(a + 4 * d, y, 17 * d, p);
                String s = mudancas > 99 ? "99+" : String.valueOf(mudancas);
                n.setTextSize((s.length() > 2 ? 14 : 19) * d);
                k.drawText(s, a + 4 * d, y + (s.length() > 2 ? 5 : 6.5f) * d, n);
                break;
            }
            case PARTIDA:
                metade(k, a2, m - 34 * d, y, 1);
                metade(k, b2, m + 34 * d, y, -1);
                ponta(k, a, y, t.erroFundo);
                ponta(k, b, y, t.erroFundo);
                break;
            case PONTILHADA:
                p.setPathEffect(new DashPathEffect(new float[]{d, 14 * d}, 0));
                reta(k, a2 + 3 * d, b2, y, t.apagado);
                ponta(k, a, y, t.apagado);
                ponta(k, b, y, t.apagado);
                break;
            default:
                reta(k, a2, b2, y, t.linha);
                if (porcento < 0) {
                    // Sem porcentagem, os traços correm para o GitHub.
                    p.setPathEffect(new DashPathEffect(new float[]{12 * d, 13 * d}, -(SystemClock.uptimeMillis() / 30f % 25) * d));
                    postInvalidateDelayed(40);
                }
                reta(k, a2, porcento < 0 ? b2 : a2 + (b2 - a2) * porcento / 100f, y, t.mudFundo);
                ponta(k, a, y, t.mudFundo);
                ponta(k, b, y, porcento < 0 ? t.mudFundo : t.apagado);
        }
    }
}
