package br.com.jhonatan.laco;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Fila de trabalho: clona e sincroniza em segundo plano, dois repositórios por vez. */
final class Motor {

    interface Ouvinte {
        /** Um repositório mudou de estado; null quando a lista mudou. */
        void mudou(Repo r);
        void avisar(String titulo, String texto);
    }

    private static final ExecutorService fila = Executors.newFixedThreadPool(2);
    private static final ExecutorService olho = Executors.newSingleThreadExecutor();
    private static final Handler tela = new Handler(Looper.getMainLooper());
    private static final AtomicInteger ativos = new AtomicInteger();
    static final CopyOnWriteArrayList<Repo> clonando = new CopyOnWriteArrayList<Repo>();
    static volatile Ouvinte ouvinte;
    private static volatile int total, feitos;

    private Motor() { }

    static boolean ocupado() { return ativos.get() > 0; }

    static String andamento() { return total > 1 ? Math.min(feitos + 1, total) + " de " + total : ""; }

    // ── avisos para a tela ─────────────────────────────────────────────

    private static void mudou(final Context c, final Repo r, final boolean widget) {
        tela.post(new Runnable() { @Override public void run() {
            Ouvinte o = ouvinte;
            if (o != null) o.mudou(r);
            if (widget) { WidgetSinc.atualizar(c); SincService.atualizar(); }
        } });
    }

    private static void avisar(final String t, final String s) {
        tela.post(new Runnable() { @Override public void run() {
            Ouvinte o = ouvinte;
            if (o != null) o.avisar(t, s);
        } });
    }

    // ── Git no Android ─────────────────────────────────────────────────

    /** Os programas vêm no APK como bibliotecas; o Git espera encontrá-los pelo nome. */
    private static synchronized void preparar(Context c) throws Git.Falha {
        try {
            File bin = new File(c.getFilesDir(), "bin");
            bin.mkdirs();
            new File(c.getFilesDir(), "home").mkdirs();
            String lib = c.getApplicationInfo().nativeLibraryDir;
            ligar(lib + "/libgit.so", new File(bin, "git"));
            ligar(lib + "/libgitremote.so", new File(bin, "git-remote-https"));
            File ca = new File(c.getFilesDir(), "certificados.pem");
            if (!ca.exists() || Dados.prefs(c).getInt("ca", 0) != BuildInfo.VERSAO) {
                InputStream in = c.getAssets().open("certificados.pem");
                FileOutputStream o = new FileOutputStream(ca);
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                o.close();
                in.close();
                Dados.prefs(c).edit().putInt("ca", BuildInfo.VERSAO).apply();
            }
        } catch (Exception e) {
            throw new Git.Falha("Não consegui preparar o Git: " + e.getMessage());
        }
    }

    private static void ligar(String alvo, File link) throws Exception {
        try {
            if (alvo.equals(Os.readlink(link.getPath()))) return;
        } catch (android.system.ErrnoException ignored) { }
        link.delete();
        Os.symlink(alvo, link.getPath());
    }

    static Git git(Context c, boolean rede) throws Git.Falha {
        preparar(c);
        File f = c.getFilesDir();
        Git.Config g = new Git.Config();
        g.git = new File(f, "bin/git").getPath();
        g.nome = Dados.prefs(c).getString("nome", "Laço");
        g.email = Dados.prefs(c).getString("email", "laco@localhost");
        g.preferirGitHub = Dados.prefs(c).getBoolean("preferirGitHub", false);
        g.ambiente.put("GIT_EXEC_PATH", f + "/bin");
        g.ambiente.put("PATH", f + "/bin:/system/bin");
        g.ambiente.put("HOME", f + "/home");
        g.ambiente.put("XDG_CONFIG_HOME", f + "/home");
        g.ambiente.put("TMPDIR", c.getCacheDir().getPath());
        g.ambiente.put("GIT_SSL_CAINFO", f + "/certificados.pem");
        if (rede) {
            try {
                g.cabecalho = GitHub.cabecalho(GitHub.token(c));
            } catch (GitHub.Erro e) {
                throw new Git.Falha(e.getMessage());
            }
            // O Git embutido não enxerga o DNS do Android: o app resolve e informa.
            try {
                StringBuilder v4 = new StringBuilder(), v6 = new StringBuilder();
                for (InetAddress a : InetAddress.getAllByName("github.com")) {
                    StringBuilder b = a instanceof Inet4Address ? v4 : v6;
                    b.append(b.length() > 0 ? "," : "").append(a instanceof Inet4Address ? a.getHostAddress() : "[" + a.getHostAddress() + "]");
                }
                String ips = v4.length() == 0 ? v6.toString() : v6.length() == 0 ? v4.toString() : v4 + "," + v6;
                g.resolver.add("github.com:443:" + ips);
            } catch (java.net.UnknownHostException e) {
                throw new Git.Falha("Sem conexão com o GitHub. Confira a internet e tente de novo.");
            }
        }
        return new Git(g);
    }

    // ── tarefas ────────────────────────────────────────────────────────

    private static void comecar(Context c, Runnable r) {
        if (ativos.getAndIncrement() == 0) { total = 0; feitos = 0; }
        total++;
        final Context app = c.getApplicationContext();
        fila.execute(envolver(app, r));
        app.startForegroundService(new Intent(app, SincService.class));
    }

    private static Runnable envolver(final Context c, final Runnable r) {
        return new Runnable() { @Override public void run() {
            try {
                r.run();
            } catch (Throwable t) {
                Log.e("Laco", "tarefa", t);
                avisar("Algo deu errado", String.valueOf(t.getMessage()));
            } finally {
                feitos++;
                ativos.decrementAndGet();
                mudou(c, null, true);
            }
        } };
    }

    private static Git.Aviso aviso(final Context c, final Repo r) {
        return new Git.Aviso() {
            private long ultimo;
            @Override public void diga(String etapa, int pc) {
                boolean nova = !etapa.equals(r.etapa);
                r.etapa = etapa;
                r.porcento = pc;
                long t = System.currentTimeMillis();
                if (nova || t - ultimo > 150) { ultimo = t; mudou(c, r, false); }
            }
        };
    }

    static void sincronizar(final Context ctx, List<Repo> quais) {
        final Context c = ctx.getApplicationContext();
        for (final Repo r : quais) {
            synchronized (r) {
                if (r.estado != Repo.PARADO) continue;
                r.estado = Repo.FILA;
                r.etapa = "Na fila";
                r.porcento = -1;
            }
            comecar(c, new Runnable() { @Override public void run() { sincronizar1(c, r); } });
            mudou(c, r, false);
        }
        mudou(c, null, true);
    }

    private static void sincronizar1(Context c, Repo r) {
        r.estado = Repo.RODANDO;
        r.etapa = "Preparando";
        mudou(c, r, true);
        try {
            Git.Resultado x = git(c, true).sincronizar(r.dir(), r.podeEnviar, aviso(c, r));
            r.resumo = x.resumo();
            r.erro = false;
            r.quando = System.currentTimeMillis();
            r.mudancas = 0;
        } catch (Git.Falha e) {
            r.resumo = e.getMessage();
            r.erro = true;
        } finally {
            r.estado = Repo.PARADO;
            r.porcento = -1;
            Dados.salvar(c);
            mudou(c, r, true);
        }
    }

    /**
     * Liga um repositório a uma pasta escolhida. Se ele já estiver clonado ali (pelo Terminal, por exemplo),
     * só passa a acompanhar; senão, clona.
     */
    static void adicionar(final Context ctx, final GitHub.Item i, final File pasta) {
        final Context c = ctx.getApplicationContext();
        final Repo r = new Repo();
        r.nome = i.nome;
        r.podeEnviar = i.podeEnviar;
        r.privado = i.privado;
        r.pasta = new File(pasta, r.curto()).getPath();
        r.estado = Repo.RODANDO;
        r.etapa = "Preparando";
        clonando.add(r);
        comecar(c, new Runnable() { @Override public void run() {
            try {
                Git g = git(c, true);
                if (Git.ehClone(pasta) && i.nome.equalsIgnoreCase(g.origem(pasta))) r.pasta = pasta.getPath();
                boolean ja = Git.ehClone(r.dir()) && i.nome.equalsIgnoreCase(g.origem(r.dir()));
                if (!ja) g.clonar(i.url, r.dir(), aviso(c, r));
                r.resumo = ja ? "Já estava no tablet" : "Clonado";
                if (!ja) { r.quando = System.currentTimeMillis(); r.mudancas = 0; }
                Dados.incluir(c, r);
            } catch (Git.Falha e) {
                avisar("Não consegui trazer " + r.curto(), e.getMessage());
            } finally {
                r.estado = Repo.PARADO;
                r.porcento = -1;
                clonando.remove(r);
            }
        } });
        mudou(c, null, false);
    }

    /** Conta as mudanças locais, para o cartão mostrar o que falta enviar. */
    static void olhar(Context ctx) {
        final Context c = ctx.getApplicationContext();
        for (final Repo r : Dados.repos(c)) olho.execute(new Runnable() { @Override public void run() {
            if (r.estado != Repo.PARADO) return;
            try {
                int n = r.dir().isDirectory() ? git(c, false).mudancas(r.dir()) : -1;
                if (r.estado == Repo.PARADO && n != r.mudancas) { r.mudancas = n; mudou(c, r, false); }
            } catch (Git.Falha ignored) { }
        } });
    }

    static List<Repo> visiveis(Context c) {
        List<Repo> l = new ArrayList<Repo>(Dados.repos(c));
        l.addAll(clonando);
        return l;
    }
}
