package br.com.jhonatan.laco;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.PowerManager;

import java.util.List;

/** Mantém o trabalho vivo com o app fechado e recebe o toque do widget. */
public final class SincService extends Service {
    static final String TUDO = "br.com.jhonatan.laco.TUDO";
    private static SincService atual;
    private PowerManager.WakeLock trava;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        atual = this;
        getSystemService(NotificationManager.class)
            .createNotificationChannel(new NotificationChannel("sinc", "Sincronização", NotificationManager.IMPORTANCE_LOW));
        trava = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "laco:sinc");
        trava.acquire(30 * 60000L);
    }

    @Override
    public void onDestroy() {
        atual = null;
        if (trava.isHeld()) trava.release();
        super.onDestroy();
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        startForeground(1, nota("Sincronizando", Motor.andamento(), true));
        if (i != null && TUDO.equals(i.getAction())) {
            List<Repo> l = Dados.repos(this);
            if (!l.isEmpty()) Motor.sincronizar(this, l);
        }
        atualizar();
        return START_NOT_STICKY;
    }

    private Notification nota(String t, String s, boolean fixa) {
        return new Notification.Builder(this, "sinc").setSmallIcon(R.drawable.ic_stat).setColor(Tema.atual(this).destaque)
            .setContentTitle(t).setContentText(s).setOngoing(fixa).setAutoCancel(!fixa).setProgress(0, 0, fixa)
            .setStyle(new Notification.BigTextStyle().bigText(s))
            .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)).build();
    }

    /** Atualiza a notificação; quando não há mais nada a fazer, encerra o serviço. */
    static void atualizar() {
        SincService s = atual;
        if (s == null) return;
        NotificationManager m = s.getSystemService(NotificationManager.class);
        if (Motor.ocupado()) {
            m.notify(1, s.nota("Sincronizando", Motor.andamento(), true));
            return;
        }
        s.stopForeground(true);
        s.stopSelf();
        StringBuilder b = new StringBuilder();
        for (Repo r : Dados.repos(s)) if (r.erro) b.append(b.length() > 0 ? "\n" : "").append(r.curto()).append(": ").append(r.resumo);
        if (b.length() > 0 && Motor.ouvinte == null) m.notify(2, s.nota("Alguns repositórios precisam de atenção", b.toString(), false));
        else m.cancel(2);
    }
}
