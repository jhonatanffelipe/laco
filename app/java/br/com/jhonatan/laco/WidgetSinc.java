package br.com.jhonatan.laco;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

/** Widget da tela inicial: situação geral e o botão que sincroniza tudo. */
public final class WidgetSinc extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { atualizar(c); }

    static void atualizar(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetSinc.class));
        if (ids.length == 0) return;
        m.updateAppWidget(ids, montar(c));
    }

    /** {situação, 0 bom | 1 atenção | 2 trabalhando}. */
    static Object[] situacao(Context c) {
        List<Repo> l = Dados.repos(c);
        if (Motor.ocupado()) {
            String a = Motor.andamento();
            return new Object[]{a.isEmpty() ? "Sincronizando…" : "Sincronizando " + a, 2};
        }
        if (!Dados.entrou(c)) return new Object[]{"Toque para entrar", 0};
        if (l.isEmpty()) return new Object[]{"Nenhum repositório ainda", 0};
        int erros = 0;
        long antigo = Long.MAX_VALUE;
        for (Repo r : l) {
            if (r.erro) erros++;
            antigo = Math.min(antigo, r.quando);
        }
        if (erros > 0) return new Object[]{erros == 1 ? "1 precisa de atenção" : erros + " precisam de atenção", 1};
        String n = l.size() == 1 ? "1 repositório" : l.size() + " repositórios";
        return new Object[]{n + " · " + hora(antigo), 0};
    }

    /** Horário fixo: o widget não se redesenha sozinho a cada minuto. */
    private static String hora(long t) {
        if (t <= 0) return "a sincronizar";
        java.util.Calendar a = java.util.Calendar.getInstance(), b = java.util.Calendar.getInstance();
        b.setTimeInMillis(t);
        boolean hoje = a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) && a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR);
        return new java.text.SimpleDateFormat(hoje ? "'às' HH:mm" : "'em' dd/MM", java.util.Locale.ROOT).format(b.getTime());
    }

    private static RemoteViews montar(Context c) {
        Tema t = Tema.atual(c);
        Object[] s = situacao(c);
        int modo = (Integer) s[1];
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setInt(R.id.borda, "setColorFilter", t.linha);
        v.setInt(R.id.fundo, "setColorFilter", t.fundo);
        v.setTextColor(R.id.titulo, t.texto);
        v.setTextViewText(R.id.situacao, (String) s[0]);
        v.setTextColor(R.id.situacao, modo == 1 ? t.cores[1] : t.apagado);
        v.setInt(R.id.botao_fundo, "setColorFilter", t.destaque);
        v.setInt(R.id.botao_icone, "setColorFilter", t.fundo);
        v.setViewVisibility(R.id.botao_icone, modo == 2 ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.girando, modo == 2 ? View.VISIBLE : View.GONE);
        int f = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent abrir = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), f);
        v.setOnClickPendingIntent(R.id.corpo, abrir);
        boolean pronto = Dados.entrou(c) && !Dados.repos(c).isEmpty();
        v.setOnClickPendingIntent(R.id.botao, pronto
            ? PendingIntent.getForegroundService(c, 1, new Intent(c, SincService.class).setAction(SincService.TUDO), f) : abrir);
        return v;
    }
}
