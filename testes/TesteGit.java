package br.com.jhonatan.laco;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Cenários reais com um "GitHub" local (repositório bare), um tablet e um PC. */
public class TesteGit {
    static int ok, ruim;
    static File base, bare, tab, pc;
    static String gitBin = System.getProperty("git", "git");

    static void ve(String n, boolean c) { if (c) ok++; else { ruim++; } System.out.println((c ? "  ok   " : "  FALHA ") + n); }
    static String sh(File d, String... a) throws Exception {
        List<String> l = new ArrayList<>(List.of("git", "-c", "user.name=PC", "-c", "user.email=pc@x", "-c", "safe.directory=*", "-c", "init.defaultBranch=main", "-c", "protocol.file.allow=always")); l.addAll(List.of(a));
        Process p = new ProcessBuilder(l).directory(d).redirectErrorStream(true).start(); String s = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8); p.waitFor(); return s.trim(); }
    static void w(File d, String f, String t) throws Exception { Path p = d.toPath().resolve(f); Files.createDirectories(p.getParent()); Files.write(p, t.getBytes(StandardCharsets.UTF_8)); }
    static String r(File d, String f) throws Exception { Path p = d.toPath().resolve(f); return Files.exists(p) ? new String(Files.readAllBytes(p), StandardCharsets.UTF_8) : null; }
    static void pcEnvia(String m) throws Exception { sh(pc, "add", "-A"); sh(pc, "commit", "-qm", m); String s = sh(pc, "push", "-q", "origin", "HEAD:main"); if (!s.isEmpty()) System.out.println("   pc push: " + s); }
    static Git g(boolean github) { Git.Config c = new Git.Config(); c.git = gitBin; c.nome = "Jhonatan"; c.email = "j@x"; c.preferirGitHub = github; String e = System.getProperty("exec"); if (e != null) c.ambiente.put("GIT_EXEC_PATH", e); return new Git(c); }
    static Git.Aviso quieto = (e, p) -> { };
    static Git.Resultado sinc() throws Exception { return g(false).sincronizar(tab, true, quieto); }
    static void novo(String n) throws Exception {
        System.out.println(n);
        base = Files.createTempDirectory("laco").toFile(); bare = new File(base, "gh.git"); tab = new File(base, "tab/proj"); pc = new File(base, "pc");
        sh(base, "init", "-q", "--bare", bare.getPath()); sh(base, "clone", "-q", bare.getPath(), "pc"); w(pc, "a.txt", "1\n2\n3\n4\n5\n6\n7\n8\n"); w(pc, "src/x.ts", "x\n"); pcEnvia("inicio");
        g(false).clonar(bare.getPath(), tab, quieto);
    }
    static String falha(java.util.concurrent.Callable<?> c) throws Exception { try { c.call(); return null; } catch (Git.Falha f) { return f.getMessage(); } }

    public static void main(String[] z) throws Exception {
        novo("clone e nada a fazer"); ve("arquivos", "x\n".equals(r(tab, "src/x.ts"))); Git.Resultado x = sinc(); ve("em dia", x.resumo().equals("Já estava em dia"));

        novo("só o tablet mudou"); w(tab, "notas café.md", "oi"); w(tab, "a.txt", "mudou\n"); x = sinc(); ve("enviou 1: " + x.resumo(), x.enviados == 1); ve("mensagem: " + x.mensagem, x.mensagem.equals("Adiciona notas café.md e atualiza a.txt"));
        sh(pc, "pull", "-q", "origin", "main"); ve("chegou no PC", "oi".equals(r(pc, "notas café.md"))); ve("autor", sh(pc, "log", "-1", "--format=%an <%ae>|%cn").equals("Jhonatan <j@x>|Jhonatan"));

        novo("só o GitHub mudou"); w(pc, "b.txt", "b"); pcEnvia("b"); x = sinc(); ve("recebeu: " + x.resumo(), x.recebidos == 1 && x.enviados == 0 && "b".equals(r(tab, "b.txt"))); ve("sem merge à toa", sh(tab, "rev-list", "--merges", "--count", "HEAD").equals("0"));

        novo("os dois mudaram, sem conflito"); w(pc, "a.txt", "PC\n2\n3\n4\n5\n6\n7\n8\n"); pcEnvia("pc"); w(tab, "a.txt", "1\n2\n3\n4\n5\n6\n7\nTAB\n"); x = sinc(); ve("juntou no mesmo arquivo", "PC\n2\n3\n4\n5\n6\n7\nTAB\n".equals(r(tab, "a.txt"))); ve("mensagem do merge", sh(tab, "log", "-1", "--format=%s").equals("Junta as alterações do GitHub em main")); ve(x.resumo(), x.conflitos.isEmpty()); ve("igual ao GitHub", sh(tab, "rev-parse", "HEAD").equals(sh(bare, "rev-parse", "main")));

        for (boolean gh : new boolean[]{false, true}) {
            novo("conflito na mesma linha, vale " + (gh ? "GitHub" : "tablet")); w(pc, "a.txt", "PC\n2\n3\n4\n5\n6\n7\nfimPC\n"); w(pc, "outro.txt", "o"); pcEnvia("pc"); w(tab, "a.txt", "TAB\n2\n3\n4\n5\n6\n7\n8\n"); x = g(gh).sincronizar(tab, true, quieto);
            ve("resultado", ((gh ? "PC" : "TAB") + "\n2\n3\n4\n5\n6\n7\nfimPC\n").equals(r(tab, "a.txt"))); ve("outro arquivo veio", "o".equals(r(tab, "outro.txt"))); ve(x.resumo(), x.conflitos.equals(List.of("a.txt"))); ve("versão perdida está no histórico", sh(tab, "show", (gh ? "HEAD^1" : "HEAD^2") + ":a.txt").startsWith(gh ? "TAB" : "PC")); ve("limpo", sh(tab, "status", "--porcelain").isEmpty());
        }
        novo("um apagou, o outro mudou"); sh(pc, "rm", "-q", "a.txt"); pcEnvia("apaga"); w(tab, "a.txt", "mudei\n"); x = sinc(); ve("fica a mudança", "mudei\n".equals(r(tab, "a.txt")) && x.conflitos.size() == 1);
        novo("tablet apagou, GitHub mudou"); w(pc, "a.txt", "pc mudou\n"); pcEnvia("m"); new File(tab, "a.txt").delete(); x = sinc(); ve("fica a mudança", "pc mudou\n".equals(r(tab, "a.txt")) && sh(tab, "status", "--porcelain").isEmpty());
        novo("mesmo arquivo novo dos dois lados, binário"); Files.write(pc.toPath().resolve("i.bin"), new byte[]{0, 1, 2}); pcEnvia("bin"); Files.write(tab.toPath().resolve("i.bin"), new byte[]{0, 9}); x = sinc(); ve("vale o tablet", Files.readAllBytes(tab.toPath().resolve("i.bin")).length == 2);
        novo("arquivo x pasta de mesmo nome"); w(pc, "coisa", "arq"); pcEnvia("arq"); w(tab, "coisa/dentro.txt", "d"); x = sinc(); ve("não travou: " + Arrays.toString(tab.list()), sh(tab, "status", "--porcelain").isEmpty() && "d".equals(r(tab, "coisa/dentro.txt")));
        novo("renomeou de um lado, editou do outro"); sh(pc, "mv", "a.txt", "z.txt"); pcEnvia("mv"); w(tab, "a.txt", "1\n2\n3\n4\n5\n6\n7\n8\n9\n"); x = sinc(); ve("edição seguiu o nome novo", "1\n2\n3\n4\n5\n6\n7\n8\n9\n".equals(r(tab, "z.txt")) && r(tab, "a.txt") == null);

        novo("merge que ficou aberto com marcas"); w(pc, "a.txt", "PC\n"); pcEnvia("pc"); w(tab, "a.txt", "TAB\n"); sh(tab, "commit", "-qam", "t"); sh(tab, "fetch", "-q"); sh(tab, "merge", "origin/main"); ve("tem marcas", r(tab, "a.txt").contains("<<<<<<<")); x = sinc(); ve("resolvido", "TAB\n".equals(r(tab, "a.txt")) && sh(tab, "rev-parse", "HEAD").equals(sh(bare, "rev-parse", "main")));
        novo("merge aberto já arrumado à mão"); w(pc, "a.txt", "PC\n"); pcEnvia("pc"); w(tab, "a.txt", "TAB\n"); sh(tab, "commit", "-qam", "t"); sh(tab, "fetch", "-q"); sh(tab, "merge", "origin/main"); w(tab, "a.txt", "OS DOIS\n"); x = sinc(); ve("respeita", "OS DOIS\n".equals(r(tab, "a.txt")));

        novo("sigilosos, grande e repositório aninhado"); w(tab, ".env", "SENHA=1"); w(tab, ".env.example", "SENHA="); w(tab, "conf/chave.pem", "k"); try (RandomAccessFile f = new RandomAccessFile(new File(tab, "video.mp4"), "rw")) { f.setLength(120L << 20); } sh(tab, "init", "-q", "dentro"); w(tab, "dentro/y", "y"); sh(new File(tab, "dentro"), "add", "."); sh(new File(tab, "dentro"), "commit", "-qm", "y"); w(tab, "ok[1].txt", "ok"); x = sinc();
        String l = sh(bare, "ls-tree", "-r", "--name-only", "main"); ve("foi o que devia: " + l.replace("\n", " "), l.contains("ok[1].txt") && l.contains(".env.example") && !l.matches("(?s).*(\\.env\\n|pem|mp4|dentro).*")); ve(x.pulados.toString(), x.pulados.size() == 4); x = sinc(); ve("2ª vez não repete commit", x.enviados == 0);
        w(tab, ".gitignore", ".env\n"); sinc(); ve(".env ignorado não avisa", !sinc().pulados.contains(".env"));

        novo("subpasta com nome igual e 5 arquivos"); for (int i = 0; i < 5; i++) w(tab, "src/pag/p" + i + ".ts", "p"); x = sinc(); ve(x.mensagem.split("\n")[0], x.mensagem.startsWith("Adiciona 5 arquivos em src/pag\n\n- Adiciona src/pag/p0.ts"));
        novo("renomear e mover"); new File(tab, "a.txt").renameTo(new File(tab, "novo nome.txt")); x = sinc(); ve(x.mensagem, x.mensagem.equals("Renomeia a.txt para novo nome.txt")); new File(tab, "novo nome.txt").renameTo(new File(tab, "src/novo nome.txt")); x = sinc(); ve(x.mensagem, x.mensagem.equals("Move novo nome.txt para src"));

        System.out.println("repositório vazio"); base = Files.createTempDirectory("laco").toFile(); bare = new File(base, "v.git"); tab = new File(base, "v"); sh(base, "init", "-q", "--bare", bare.getPath()); g(false).clonar(bare.getPath(), tab, quieto); ve("vazio ok", sinc().enviados == 0); w(tab, "README.md", "oi"); x = sinc(); ve(x.resumo(), x.enviados == 1 && sh(bare, "log", "--format=%s", "main").equals("Adiciona README.md"));

        novo("branch só do tablet"); sh(tab, "switch", "-qc", "teste"); w(tab, "t", "t"); x = sinc(); ve("criou no GitHub", sh(bare, "branch", "--list", "teste").contains("teste")); w(tab, "t2", "t"); ve("de novo", sinc().enviados == 1);
        novo("só leitura"); w(pc, "b", "b"); pcEnvia("b"); x = g(false).sincronizar(tab, false, quieto); ve("atualizou sem enviar", "b".equals(r(tab, "b")));
        w(pc, "a.txt", "n"); pcEnvia("n"); w(tab, "a.txt", "meu"); String m = falha(() -> g(false).sincronizar(tab, false, quieto)); ve(m, m != null && "meu".equals(r(tab, "a.txt")));

        novo("envio no meio da sincronização"); w(tab, "t", "t"); final int[] n = {0};
        x = g(false).sincronizar(tab, true, (e, p) -> { if (e.equals("Enviando") && p < 0 && n[0]++ == 0) try { w(pc, "corrida", "c"); pcEnvia("corrida"); } catch (Exception q) { throw new RuntimeException(q); } }); ve("tentou de novo", n[0] == 2 && "c".equals(r(tab, "corrida")) && sh(tab, "rev-parse", "HEAD").equals(sh(bare, "rev-parse", "main")));

        novo("falhas"); ve("pasta sumiu: " + falha(() -> g(false).sincronizar(new File("/nao/ha"), true, quieto)), true); sh(tab, "checkout", "-q", "--detach"); m = falha(() -> sinc()); ve(m, m.contains("branch")); m = falha(() -> { g(false).clonar(bare.getPath(), tab, quieto); return 1; }); ve(m, m.contains("Já existe")); m = falha(() -> { g(false).clonar("/x/nada", new File(base, "q"), quieto); return 1; }); ve("clone ruim não deixa pasta: " + m, !new File(base, "q").exists());
        sh(tab, "switch", "-q", "main"); new File(tab, ".git/index.lock").createNewFile(); m = falha(() -> sinc()); ve(m, m.contains("Outro programa")); new File(tab, ".git/index.lock").setLastModified(1); ve("trava velha", sinc() != null);
        ve("dono", "a/b".equals(Git.dono("https://github.com/a/b.git")) && "a/b".equals(Git.dono("git@github.com:a/b")) && Git.dono("https://gitlab.com/a/b") == null);
        ve("nenhuma coautoria", !sh(tab, "log", "--all", "--format=%B").toLowerCase().contains("co-authored"));
        System.out.println("\n" + ok + " ok, " + ruim + " falhas"); System.exit(ruim == 0 ? 0 : 1);
    }
}
