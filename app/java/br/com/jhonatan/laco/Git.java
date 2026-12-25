package br.com.jhonatan.laco;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Conversa com o Git de verdade e faz a sincronização inteira: commit, busca, merge e envio.
 * Não depende do Android, para poder ser testada no computador.
 */
final class Git {

    /** Falha já escrita para a pessoa ler. */
    static final class Falha extends Exception {
        Falha(String m) { super(m); }
    }

    interface Aviso { void diga(String etapa, int porcento); }

    /** Como rodar o Git e em nome de quem. */
    static final class Config {
        String git = "git";
        String nome = "", email = "";
        String cabecalho;                 // Authorization, só para github.com
        boolean preferirGitHub;           // em conflito, vale a versão do GitHub
        final Map<String, String> ambiente = new LinkedHashMap<String, String>();
        final List<String> resolver = new ArrayList<String>(); // host:porta:ip (o Android não tem resolv.conf)
    }

    /** O que aconteceu em uma sincronização. */
    static final class Resultado {
        int enviados, recebidos;
        boolean commit;
        String mensagem;
        final List<String> conflitos = new ArrayList<String>();
        final List<String> pulados = new ArrayList<String>();
        boolean soLeitura;

        String resumo() {
            List<String> p = new ArrayList<String>();
            if (enviados > 0) p.add(enviados == 1 ? "1 commit enviado" : enviados + " commits enviados");
            if (recebidos > 0) p.add(recebidos == 1 ? "1 commit recebido" : recebidos + " commits recebidos");
            if (!conflitos.isEmpty()) p.add(conflitos.size() == 1 ? "1 conflito resolvido" : conflitos.size() + " conflitos resolvidos");
            if (!pulados.isEmpty()) p.add(pulados.size() == 1 ? pulados.get(0) + " não foi enviado" : pulados.size() + " arquivos não enviados");
            return p.isEmpty() ? "Já estava em dia" : juntar(p, ", ", " e ");
        }
    }

    private static final long LIMITE = 95L * 1024 * 1024; // o GitHub recusa arquivos de 100 MB

    private final Config c;
    private volatile Process atual;
    private volatile boolean cancelado;

    Git(Config c) { this.c = c; }

    void cancelar() {
        cancelado = true;
        Process p = atual;
        if (p != null) p.destroy();
    }

    // ── execução ───────────────────────────────────────────────────────

    private static final class Saida {
        int codigo;
        String out, err;
    }

    private Saida rodar(File dir, final Aviso aviso, String... args) throws Falha {
        if (cancelado) throw new Falha("Cancelado");
        List<String> cmd = new ArrayList<String>();
        cmd.add(c.git);
        cmd.addAll(Arrays.asList(args));
        ProcessBuilder b = new ProcessBuilder(cmd);
        if (dir != null) b.directory(dir);
        Map<String, String> e = b.environment();
        for (String k : new ArrayList<String>(e.keySet())) if (k.startsWith("GIT_")) e.remove(k);
        e.putAll(c.ambiente);
        e.put("LC_ALL", "C");
        e.put("GIT_TERMINAL_PROMPT", "0");
        e.put("GIT_EDITOR", "true");
        e.put("GIT_TEMPLATE_DIR", "");
        e.put("GIT_CONFIG_NOSYSTEM", "1");
        e.put("GIT_AUTHOR_NAME", c.nome);
        e.put("GIT_COMMITTER_NAME", c.nome);
        e.put("GIT_AUTHOR_EMAIL", c.email);
        e.put("GIT_COMMITTER_EMAIL", c.email);
        // Configuração por ambiente: nada disso fica gravado no repositório, muito menos o token.
        List<String> k = new ArrayList<String>();
        Collections.addAll(k, "safe.directory", "*", "core.hooksPath", "/dev/null", "core.quotePath", "false", "gc.auto", "0",
            "maintenance.auto", "false", "commit.gpgSign", "false", "merge.renames", "true", "merge.conflictStyle", "merge",
            "http.lowSpeedLimit", "500", "http.lowSpeedTime", "60", "advice.detachedHead", "false", "init.defaultBranch", "main");
        if (c.cabecalho != null) Collections.addAll(k, "http.https://github.com/.extraHeader", c.cabecalho);
        for (String r : c.resolver) Collections.addAll(k, "http.curloptResolve", r);
        for (int i = 0; i < k.size(); i += 2) {
            e.put("GIT_CONFIG_KEY_" + i / 2, k.get(i));
            e.put("GIT_CONFIG_VALUE_" + i / 2, k.get(i + 1));
        }
        e.put("GIT_CONFIG_COUNT", String.valueOf(k.size() / 2));
        try {
            final Process p = b.start();
            atual = p;
            p.getOutputStream().close();
            final StringBuilder err = new StringBuilder();
            Thread t = new Thread("git-err") {
                @Override public void run() {
                    try { lerProgresso(p.getErrorStream(), err, aviso); } catch (IOException ignored) { }
                }
            };
            t.start();
            Saida s = new Saida();
            s.out = ler(p.getInputStream());
            s.codigo = p.waitFor();
            t.join(5000);
            synchronized (err) { s.err = err.toString(); }
            if (cancelado) throw new Falha("Cancelado");
            return s;
        } catch (IOException x) {
            if (cancelado) throw new Falha("Cancelado");
            throw new Falha("Não consegui iniciar o Git: " + x.getMessage());
        } catch (InterruptedException x) {
            Thread.currentThread().interrupt();
            throw new Falha("Cancelado");
        } finally {
            atual = null;
        }
    }

    private static String ler(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        return o.toString("UTF-8");
    }

    /** As linhas de progresso terminam em \r e vão para o aviso; o resto fica guardado. */
    private static void lerProgresso(InputStream raw, StringBuilder err, Aviso aviso) throws IOException {
        InputStream in = new BufferedInputStream(raw);
        ByteArrayOutputStream l = new ByteArrayOutputStream();
        int ch;
        while ((ch = in.read()) >= 0) {
            if (ch != '\r' && ch != '\n') { l.write(ch); continue; }
            linha(l.toString("UTF-8"), err, aviso);
            l.reset();
        }
        linha(l.toString("UTF-8"), err, aviso);
    }

    private static void linha(String s, StringBuilder err, Aviso aviso) {
        if (s.isEmpty()) return;
        int pc = s.indexOf('%');
        if (pc > 0) {
            int i = pc;
            while (i > 0 && Character.isDigit(s.charAt(i - 1))) i--;
            String etapa = s.contains("Receiving") ? "Baixando" : s.contains("Resolving") ? "Organizando"
                : s.contains("Updating files") ? "Criando arquivos" : s.contains("Writing") ? "Enviando" : null;
            if (aviso != null && etapa != null && i < pc) aviso.diga(etapa, Integer.parseInt(s.substring(i, pc)));
            return;
        }
        synchronized (err) { if (err.length() < 20000) err.append(s).append('\n'); }
    }

    private Saida certo(File dir, Aviso a, String... args) throws Falha {
        Saida s = rodar(dir, a, args);
        if (s.codigo != 0) throw new Falha(traduzir(s.err + "\n" + s.out));
        return s;
    }

    private String linha1(File dir, String... args) throws Falha {
        Saida s = rodar(dir, null, args);
        return s.codigo == 0 ? s.out.trim() : null;
    }

    private static List<String> porNulo(String s) {
        List<String> l = new ArrayList<String>();
        for (String x : s.split("\0")) if (!x.isEmpty()) l.add(x);
        return l;
    }

    // ── clonar e vincular ──────────────────────────────────────────────

    static boolean ehClone(File dir) { return new File(dir, ".git").exists(); }

    /** dono/nome do origin, ou null. */
    String origem(File dir) throws Falha {
        String u = linha1(dir, "config", "--get", "remote.origin.url");
        return u == null ? null : dono(u);
    }

    static String dono(String url) {
        String u = url.trim().replaceAll("/+$", "").replaceAll("\\.git$", "");
        int i = u.toLowerCase(Locale.ROOT).indexOf("github.com");
        if (i < 0) return null;
        u = u.substring(i + 10).replaceAll("^[:/]+", "");
        return u.split("/").length == 2 ? u : null;
    }

    void clonar(String url, File destino, Aviso aviso) throws Falha {
        File pai = destino.getParentFile();
        if (!pai.isDirectory() && !pai.mkdirs()) throw new Falha("Não consegui criar a pasta " + pai);
        String[] tem = destino.list();
        if (tem != null && tem.length > 0) throw new Falha("Já existe uma pasta \"" + destino.getName() + "\" com arquivos nesse lugar.");
        // O armazenamento do Android não tem links simbólicos nem permissão de execução.
        Saida s = rodar(pai, aviso, "clone", "--progress", "-c", "core.fileMode=false", "-c", "core.symlinks=false", url, destino.getName());
        if (s.codigo != 0) {
            boolean baixou = ehClone(destino) && linha1(destino, "rev-parse", "--verify", "-q", "HEAD") != null;
            if (!baixou && ehClone(destino)) apagar(destino);
            throw new Falha(traduzir(s.err));
        }
    }

    static void apagar(File f) {
        File[] l = f.listFiles();
        if (l != null) for (File x : l) {
            boolean link;
            try {
                link = !x.getCanonicalFile().equals(new File(f.getCanonicalFile(), x.getName()));
            } catch (IOException e) {
                link = true;
            }
            if (!link && x.isDirectory()) apagar(x); else x.delete();
        }
        f.delete();
    }

    /** Quantos arquivos têm mudança local; -1 se não deu para saber. */
    int mudancas(File dir) {
        try {
            Saida s = rodar(dir, null, "--no-optional-locks", "status", "--porcelain", "-z", "-uall", "--no-renames");
            return s.codigo == 0 ? porNulo(s.out).size() : -1;
        } catch (Falha f) {
            return -1;
        }
    }

    String branch(File dir) throws Falha { return linha1(dir, "symbolic-ref", "--short", "-q", "HEAD"); }

    // ── sincronizar ────────────────────────────────────────────────────

    Resultado sincronizar(File dir, boolean podeEnviar, Aviso a) throws Falha {
        if (!dir.isDirectory()) throw new Falha("A pasta não existe mais: " + dir);
        if (!ehClone(dir)) throw new Falha("Esta pasta não é um repositório Git: " + dir);
        Resultado r = new Resultado();
        r.soLeitura = !podeEnviar;
        preparar(dir);
        String br = branch(dir);
        if (br == null) throw new Falha("O repositório não está em nenhuma branch. Entre em uma pelo terminal: git switch main");

        a.diga("Vendo o que mudou", -1);
        if (podeEnviar) {
            terminarMerge(dir, br, r);
            commit(dir, r);
        }
        for (int tentativa = 1; ; tentativa++) {
            a.diga("Buscando no GitHub", -1);
            certo(dir, a, "fetch", "--progress", "--prune", "origin");
            String remoto = remoto(dir, br);
            boolean temLocal = linha1(dir, "rev-parse", "--verify", "-q", "HEAD") != null;
            if (!temLocal && remoto == null) return r; // repositório vazio dos dois lados
            int atras = 0, frente = 1;
            if (remoto != null && temLocal) {
                String[] n = certo(dir, null, "rev-list", "--left-right", "--count", "HEAD..." + remoto).out.trim().split("\\s+");
                frente = Integer.parseInt(n[0]);
                atras = Integer.parseInt(n[1]);
            } else if (remoto != null) {
                atras = Integer.parseInt(certo(dir, null, "rev-list", "--count", remoto).out.trim());
                frente = 0;
            }
            if (atras > 0) {
                a.diga("Juntando as alterações", -1);
                if (podeEnviar) merge(dir, br, remoto, r);
                else {
                    Saida s = rodar(dir, null, "merge", "--ff-only", remoto);
                    if (s.codigo != 0) throw new Falha("Você só pode ler este repositório, e há mudanças suas no tablet que impedem a atualização.");
                }
                r.recebidos += atras;
            }
            if (!podeEnviar) return r;
            int enviar = remoto == null ? Integer.parseInt(certo(dir, null, "rev-list", "--count", "HEAD").out.trim())
                : Integer.parseInt(certo(dir, null, "rev-list", "--count", remoto + "..HEAD").out.trim());
            if (enviar == 0) return r;
            a.diga("Enviando", -1);
            String alvo = remoto == null ? br : remoto.substring(remoto.indexOf('/') + 1);
            Saida s = rodar(dir, a, "push", "--progress", "--no-verify", "-u", "origin", "HEAD:refs/heads/" + alvo);
            if (s.codigo == 0) {
                r.enviados = enviar;
                return r;
            }
            // Alguém enviou algo entre a busca e o envio: busca e junta de novo.
            boolean corrida = s.err.contains("fetch first") || s.err.contains("non-fast-forward") || s.err.contains("cannot lock ref");
            if (!corrida || tentativa >= 4) throw new Falha(traduzir(s.err).replace("%b", alvo));
        }
    }

    private void preparar(File dir) throws Falha {
        String g = linha1(dir, "rev-parse", "--absolute-git-dir");
        if (g == null) throw new Falha("O repositório está danificado: " + dir);
        File git = new File(g);
        if (new File(git, "rebase-merge").exists() || new File(git, "rebase-apply").exists())
            throw new Falha("Há um rebase pela metade. Termine ou cancele no terminal: git rebase --abort");
        // Trava que sobrou de um processo encerrado no meio.
        File lock = new File(git, "index.lock");
        if (lock.exists()) {
            if (System.currentTimeMillis() - lock.lastModified() < 120000) throw new Falha("Outro programa está usando este repositório. Tente de novo em instantes.");
            lock.delete();
        }
    }

    /** A branch do GitHub que corresponde à local, ou null se ainda não existe lá. */
    private String remoto(File dir, String br) throws Falha {
        String u = linha1(dir, "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{upstream}");
        if (u != null && u.startsWith("origin/")) return u;
        return linha1(dir, "rev-parse", "--verify", "-q", "refs/remotes/origin/" + br) != null ? "origin/" + br : null;
    }

    // ── commit ─────────────────────────────────────────────────────────

    /** Arquivos que costumam guardar senha ou chave: o commit automático não os leva. */
    static boolean sigiloso(String caminho) {
        String n = caminho.substring(caminho.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (n.matches(".*\\.(example|sample|template|exemplo|dist)$")) return false;
        return n.equals(".env") || n.startsWith(".env.") || n.matches(".*\\.(pem|key|jks|keystore|p12|pfx|ppk)")
            || n.matches("id_(rsa|dsa|ecdsa|ed25519)") || n.equals(".git-credentials") || n.equals(".netrc") || n.equals(".pgpass");
    }

    private void commit(File dir, Resultado r) throws Falha {
        List<String> add = new ArrayList<String>();
        Collections.addAll(add, "add", "-A", "--", ".");
        String novos = certo(dir, null, "ls-files", "--others", "--exclude-standard", "-z").out;
        for (String f : porNulo(novos)) {
            // Termina em "/" quando é outro repositório Git dentro deste.
            if (!f.endsWith("/") && !sigiloso(f) && new File(dir, f).length() < LIMITE) continue;
            r.pulados.add(f);
            add.add(":(exclude,top,literal)" + f);
        }
        certo(dir, null, add.toArray(new String[0]));
        List<String> d = porNulo(certo(dir, null, "diff", "--cached", "--name-status", "-z", "-M").out);
        if (d.isEmpty()) return;
        r.mensagem = mensagem(d);
        certo(dir, null, "commit", "-q", "--no-verify", "-m", r.mensagem);
        r.commit = true;
    }

    /** Monta a mensagem a partir do que mudou, a saída de diff --name-status -z. */
    static String mensagem(List<String> d) {
        Map<Character, List<String>> g = new LinkedHashMap<Character, List<String>>();
        for (char k : new char[]{'A', 'M', 'R', 'D'}) g.put(k, new ArrayList<String>());
        List<String> linhas = new ArrayList<String>();
        for (int i = 0; i + 1 < d.size(); i += 2) {
            char k = d.get(i).charAt(0);
            String f = d.get(i + 1);
            if (k == 'R' || k == 'C') {
                String para = d.get(i + 2);
                i++;
                if (k == 'R') {
                    boolean moveu = nome(f).equals(nome(para));
                    g.get('R').add(moveu ? para : f + "\0" + para);
                    linhas.add("- " + (moveu ? "Move " : "Renomeia ") + f + " para " + para);
                    continue;
                }
                k = 'A';
                f = para;
            }
            if (k == 'T') k = 'M';
            if (!g.containsKey(k)) k = 'M';
            g.get(k).add(f);
            linhas.add("- " + verbo(k) + " " + f);
        }
        List<String> p = new ArrayList<String>();
        for (Map.Entry<Character, List<String>> e : g.entrySet()) {
            List<String> f = e.getValue();
            if (f.isEmpty()) continue;
            String v = verbo(e.getKey());
            if (e.getKey() == 'R' && f.size() == 1) {
                String[] x = f.get(0).split("\0");
                p.add(x.length == 2 ? "Renomeia " + nome(x[0]) + " para " + nome(x[1]) : "Move " + nome(x[0]) + " para " + pasta(x[0]));
            } else if (f.size() <= 2 && e.getKey() != 'R') {
                List<String> n = new ArrayList<String>();
                for (String x : f) n.add(nome(x));
                p.add(v + " " + juntar(n, ", ", " e "));
            } else {
                String c = e.getKey() == 'R' ? "" : comum(f);
                p.add(v + " " + f.size() + " arquivos" + (c.isEmpty() ? "" : " em " + c));
            }
        }
        for (int i = 1; i < p.size(); i++) p.set(i, p.get(i).substring(0, 1).toLowerCase(Locale.ROOT) + p.get(i).substring(1));
        String t = juntar(p, ", ", " e ");
        if (linhas.size() <= 2) return t;
        StringBuilder b = new StringBuilder(t).append("\n\n");
        for (int i = 0; i < linhas.size() && i < 40; i++) b.append(linhas.get(i)).append('\n');
        if (linhas.size() > 40) b.append("- e mais ").append(linhas.size() - 40).append(" arquivos\n");
        return b.toString().trim();
    }

    private static String verbo(char k) { return k == 'A' ? "Adiciona" : k == 'D' ? "Remove" : k == 'R' ? "Renomeia" : "Atualiza"; }

    private static String nome(String f) { return f.substring(f.lastIndexOf('/') + 1); }

    private static String pasta(String f) { int i = f.lastIndexOf('/'); return i < 0 ? "a pasta principal" : f.substring(0, i); }

    private static String comum(List<String> l) {
        String[] a = null;
        int n = 0;
        for (String f : l) {
            String[] x = f.split("/");
            if (a == null) { a = x; n = x.length - 1; continue; }
            int i = 0;
            while (i < n && i < x.length - 1 && a[i].equals(x[i])) i++;
            n = i;
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(i > 0 ? "/" : "").append(a[i]);
        return b.toString();
    }

    static String juntar(List<String> l, String sep, String fim) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? fim : sep).append(l.get(i));
        return b.toString();
    }

    // ── merge ──────────────────────────────────────────────────────────

    private List<String> emConflito(File dir) throws Falha {
        return porNulo(certo(dir, null, "diff", "--name-only", "--diff-filter=U", "-z").out);
    }

    private void merge(File dir, String br, String remoto, Resultado r) throws Falha {
        String m = "Junta as alterações do GitHub em " + br;
        Saida s = rodar(dir, null, "merge", "--no-verify", "--no-edit", "-m", m, remoto);
        if (s.codigo == 0) return;
        List<String> u = emConflito(dir);
        if (u.isEmpty()) throw new Falha(traduzir(s.err + "\n" + s.out));
        // Houve conflito: refaz escolhendo um lado só nos trechos que batem; o resto dos dois lados fica.
        certo(dir, null, "merge", "--abort");
        s = rodar(dir, null, "merge", "--no-verify", "--no-commit", "--no-ff", "-X", c.preferirGitHub ? "theirs" : "ours", remoto);
        if (s.codigo != 0 && emConflito(dir).isEmpty()) throw new Falha(traduzir(s.err + "\n" + s.out));
        escolherLado(dir, c.preferirGitHub);
        concluir(dir, m, u, r);
    }

    /** Um merge que ficou aberto (pelo terminal, por exemplo) é resolvido do mesmo jeito. */
    private void terminarMerge(File dir, String br, Resultado r) throws Falha {
        if (linha1(dir, "rev-parse", "--verify", "-q", "MERGE_HEAD") == null) return;
        List<String> u = emConflito(dir), marcados = new ArrayList<String>();
        for (String f : u) if (comMarcas(new File(dir, f))) marcados.add(f);
        if (!marcados.isEmpty()) {
            // Refaz só os arquivos que ainda têm as marcas <<<<<<<; o que já foi arrumado à mão fica.
            for (String f : marcados) {
                Saida s = rodar(dir, null, "ls-files", "-u", "-z", "--", ":(top,literal)" + f);
                boolean nosso = s.out.contains(" 2\t"), deles = s.out.contains(" 3\t");
                boolean usarDeles = nosso && deles ? c.preferirGitHub : deles;
                certo(dir, null, "checkout", usarDeles ? "--theirs" : "--ours", "--", ":(top,literal)" + f);
            }
        }
        if (!u.isEmpty()) {
            List<String> a = new ArrayList<String>();
            Collections.addAll(a, "add", "-A", "--");
            for (String f : u) a.add(":(top,literal)" + f);
            certo(dir, null, a.toArray(new String[0]));
        }
        concluir(dir, "Conclui o merge em " + br, marcados, r);
    }

    private static boolean comMarcas(File f) throws Falha {
        if (!f.isFile() || f.length() > 5000000) return false;
        try {
            InputStream in = new java.io.FileInputStream(f);
            try {
                String s = "\n" + ler(in);
                return s.contains("\n<<<<<<< ") && s.contains("\n>>>>>>> ");
            } finally {
                in.close();
            }
        } catch (IOException e) {
            throw new Falha("Não consegui ler " + f);
        }
    }

    /** O que o -X não resolve: um lado apagou e o outro mudou (fica a mudança), binários, tipos trocados. */
    private void escolherLado(File dir, boolean github) throws Falha {
        for (String f : emConflito(dir)) {
            Saida s = rodar(dir, null, "ls-files", "-u", "-z", "--", ":(top,literal)" + f);
            boolean nosso = s.out.contains(" 2\t"), deles = s.out.contains(" 3\t");
            if (!nosso && !deles) {
                certo(dir, null, "rm", "-q", "--cached", "--ignore-unmatch", "--", ":(top,literal)" + f);
                continue;
            }
            boolean usarDeles = nosso && deles ? github : deles;
            certo(dir, null, "checkout", usarDeles ? "--theirs" : "--ours", "--", ":(top,literal)" + f);
            certo(dir, null, "add", "--", ":(top,literal)" + f);
        }
    }

    private void concluir(File dir, String m, List<String> conflitos, Resultado r) throws Falha {
        r.conflitos.addAll(conflitos);
        StringBuilder b = new StringBuilder(m);
        if (!conflitos.isEmpty()) {
            b.append("\n\nConflitos resolvidos com a versão ").append(c.preferirGitHub ? "do GitHub" : "do tablet").append(":\n");
            for (String f : conflitos) b.append("- ").append(f).append('\n');
        }
        certo(dir, null, "commit", "-q", "--no-verify", "--allow-empty", "-m", b.toString().trim());
    }

    // ── mensagens de erro ──────────────────────────────────────────────

    static String traduzir(String e) {
        String l = e.toLowerCase(Locale.ROOT);
        if (l.contains("could not resolve") || l.contains("failed to connect") || l.contains("couldn't connect") || l.contains("connection timed out")
            || l.contains("network is unreachable") || l.contains("connection reset") || l.contains("operation too slow") || l.contains("early eof"))
            return "Sem conexão com o GitHub. Confira a internet e tente de novo.";
        if (l.contains("cert verify failed") || l.contains("ssl") && (l.contains("certificate") || l.contains("verify"))) return "A conexão segura com o GitHub falhou. Confira a data do tablet e a rede.";
        if (l.contains("without `workflow` scope") || l.contains("without workflow scope")) return "O GitHub exige a permissão \"workflow\" para alterar .github/workflows. Saia e entre de novo no app.";
        if (l.contains("gh013") || l.contains("push cannot contain secrets") || l.contains("secret scanning")) return "O GitHub bloqueou o envio: uma regra do repositório ou uma senha encontrada nos arquivos.";
        if (l.contains("gh006") || l.contains("protected branch")) return "A branch %b é protegida e não aceita envio direto.";
        if (l.contains("gh001") || l.contains("exceeds github's file size limit")) return "Há um arquivo com mais de 100 MB, e o GitHub não aceita.";
        if (l.contains("saml") || l.contains("sso")) return "A organização exige login único (SSO). Autorize o app nas configurações do GitHub.";
        if (l.contains("oauth app access restrictions")) return "A organização precisa aprovar o acesso deste app no GitHub.";
        if (l.contains("repository not found") || l.contains("error: 404")) return "Repositório não encontrado, ou sua conta não tem acesso a ele.";
        if (l.contains("authentication failed") || l.contains("could not read username") || l.contains("error: 401") || l.contains("invalid credentials")) return "O GitHub não aceitou seu acesso. Saia e entre de novo no app.";
        if (l.contains("error: 403") || l.contains("permission to") && l.contains("denied")) return "Sua conta não tem permissão para enviar a este repositório.";
        if (l.contains("no space left")) return "Falta espaço no tablet.";
        if (l.contains("unrelated histories")) return "O repositório do tablet e o do GitHub não têm história em comum.";
        if (l.contains("would be overwritten")) return "Um arquivo que não vai para o commit impede a atualização: " + entre(e, "\t", "\n");
        if (l.contains("unable to create file") || l.contains("invalid path") || l.contains("cannot create directory")) return "O tablet não aceita o nome de um arquivo do repositório: " + trecho(e, "file ", ":");
        for (String s : e.split("\n")) if (s.startsWith("fatal: ") || s.startsWith("error: ")) return s.substring(7);
        String t = e.trim();
        return t.isEmpty() ? "O Git parou sem explicar o motivo." : t.length() > 200 ? t.substring(t.length() - 200) : t;
    }

    private static String entre(String s, String a, String b) { return trecho(s, a, b); }

    private static String trecho(String s, String a, String b) {
        int i = s.indexOf(a);
        if (i < 0) return "";
        int j = s.indexOf(b, i + a.length());
        return s.substring(i + a.length(), j < 0 ? s.length() : j).trim();
    }
}
