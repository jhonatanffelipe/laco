package br.com.jhonatan.laco;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class MainActivity extends Activity implements Telas.Acoes, Motor.Ouvinte {
    private static final int ENTRADA = 0, CODIGO = 1, INICIO = 2, LISTA = 3, CORES = 4;
    private static final int PEDE_ARQUIVOS = 1, PEDE_PASTA = 2;
    // Fica entre recriações da tela (troca de tema)
    private static List<GitHub.Item> itens;
    private static List<String> donos;

    private SharedPreferences prefs;
    private Telas telas;
    private Tema tema;
    private Typeface fonte;
    private FrameLayout raiz;
    private int tela;
    private Telas.Inicio inicio;
    private final Handler h = new Handler();

    // login
    private String codigoAparelho, codigoPessoa, endereco;
    private volatile int sessao;
    // lista
    private String dono = "", filtro = "", erroLista;
    private boolean carregando, foiLiberar;
    private EditText busca;
    private FrameLayout topoLista;
    private BaseAdapter lista;
    private List<GitHub.Item> visiveis = new ArrayList<GitHub.Item>();
    private GitHub.Item escolhido;

    // ── ciclo de vida ──────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle b) {
        prefs = Dados.prefs(this);
        tema = Tema.atual(this);
        setTheme(tema.claro ? R.style.Claro : R.style.Escuro);
        super.onCreate(b);
        fonte = Typeface.createFromAsset(getAssets(), "fonts/jetbrains.ttf");
        getWindow().setStatusBarColor(tema.barra);
        getWindow().setNavigationBarColor(tema.barra);
        getWindow().getDecorView().setSystemUiVisibility(tema.claro ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        raiz = new FrameLayout(this);
        raiz.setBackgroundColor(tema.fundo);
        setContentView(raiz);
        medir();
        if (b != null && b.containsKey("escolhido")) escolhido = achar(b.getString("escolhido"));
        avancar();
    }

    private void medir() {
        telas = new Telas(this, tema, fonte, this, getResources().getDisplayMetrics().widthPixels);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); if (escolhido != null) b.putString("escolhido", escolhido.nome); }

    @Override
    protected void onResume() {
        super.onResume();
        Motor.ouvinte = this;
        if (tela == INICIO) { mostrarInicio(); Motor.olhar(this); }
        if (foiLiberar) {
            foiLiberar = false;
            if (tela == LISTA) carregar(); else adicionar();
        }
    }

    @Override protected void onPause() { if (Motor.ouvinte == this) Motor.ouvinte = null; super.onPause(); }

    @Override protected void onDestroy() { sessao++; super.onDestroy(); }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        medir();
        if (tela == INICIO) mostrarInicio();
        else if (tela == CORES) mostrarCores();
        else if (tela == ENTRADA) mostrarEntrada();
    }

    @Override
    public void onBackPressed() {
        if (tela == LISTA || tela == CORES && prefs.contains("cores")) voltar();
        else if (tela == CODIGO) cancelar();
        else super.onBackPressed();
    }

    /** Cores, acesso e então o início. */
    private void avancar() {
        if (!prefs.contains("cores")) mostrarCores();
        else if (!Dados.entrou(this)) mostrarEntrada();
        else mostrarInicio();
    }

    private void trocar(int qual, View v) {
        if (tela == LISTA && qual != LISTA) teclado(false);
        tela = qual;
        raiz.removeAllViews();
        raiz.addView(v, new FrameLayout.LayoutParams(-1, -1));
    }

    private void mostrarEntrada() { trocar(ENTRADA, telas.entrada(GitHub.temLogin())); }

    private void mostrarCores() {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        trocar(CORES, telas.cores(!prefs.contains("cores"), m.heightPixels));
    }

    private void mostrarInicio() {
        inicio = telas.inicio(Motor.visiveis(this));
        trocar(INICIO, inicio.raiz);
    }

    // ── login ──────────────────────────────────────────────────────────

    @Override
    public void entrar() {
        final int s = ++sessao;
        trocar(CODIGO, telas.recado("Pedindo um código ao GitHub…"));
        new Thread("login") { @Override public void run() {
            try {
                JSONObject j = GitHub.pedirCodigo();
                codigoAparelho = j.optString("device_code");
                codigoPessoa = j.optString("user_code");
                String u = j.optString("verification_uri");
                endereco = u.startsWith("https://github.com/") ? u : "https://github.com/login/device";
                final long fim = System.currentTimeMillis() + j.optLong("expires_in", 900) * 1000;
                int[] espera = {Math.max(5, j.optInt("interval", 5))};
                h.post(new Runnable() { @Override public void run() {
                    if (s == sessao) trocar(CODIGO, telas.codigo(codigoPessoa, "Esperando sua autorização…"));
                } });
                while (s == sessao) {
                    Thread.sleep(espera[0] * 1000L);
                    if (s != sessao) return;
                    if (System.currentTimeMillis() > fim) throw new GitHub.Erro(0, "O código venceu. Peça outro.");
                    JSONObject r;
                    try {
                        r = GitHub.consultar(codigoAparelho, espera);
                    } catch (GitHub.Erro e) {
                        if (e.getMessage().startsWith("Sem conexão")) continue; // a rede oscila ao trocar de app
                        throw e;
                    }
                    if (r == null) continue;
                    GitHub.entrar(MainActivity.this, r);
                    pronto(s);
                    return;
                }
            } catch (InterruptedException ignored) {
            } catch (final GitHub.Erro e) {
                h.post(new Runnable() { @Override public void run() {
                    if (s != sessao) return;
                    mostrarEntrada();
                    avisar("Não deu para entrar", e.getMessage());
                } });
            }
        } }.start();
    }

    private void pronto(final int s) {
        h.post(new Runnable() { @Override public void run() {
            if (s != sessao || isDestroyed()) return;
            sessao++;
            itens = null;
            donos = null;
            WidgetSinc.atualizar(MainActivity.this);
            avancar();
            toast("Olá, " + prefs.getString("nome", "") + "!");
        } });
    }

    @Override public void cancelar() { sessao++; mostrarEntrada(); }

    @Override
    public void copiarCodigo() {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("código", codigoPessoa));
        abrir(endereco);
    }

    private void abrir(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            avisar("Abra no navegador", url);
        }
    }

    private EditText campo(String dica) {
        EditText e = new EditText(this);
        e.setTypeface(fonte);
        e.setTextSize(15);
        e.setTextColor(tema.texto);
        e.setHintTextColor(tema.apagado);
        e.setHint(dica);
        e.setSingleLine(true);
        return e;
    }

    @Override
    public void usarToken() {
        final EditText e = campo("ghp_…");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(telas.dp(22), telas.dp(8), telas.dp(22), 0);
        f.addView(e);
        new AlertDialog.Builder(this).setTitle("Token de acesso")
            .setMessage("Crie um em github.com/settings/tokens com as permissões repo, workflow e read:org.")
            .setView(f).setNegativeButton("Cancelar", null)
            .setPositiveButton("Entrar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                final String t = e.getText().toString().trim();
                if (t.isEmpty()) return;
                final int s = ++sessao;
                trocar(CODIGO, telas.recado("Conferindo o token…"));
                new Thread("token") { @Override public void run() {
                    try {
                        GitHub.entrar(MainActivity.this, new JSONObject().put("access_token", t));
                        pronto(s);
                    } catch (final GitHub.Erro x) {
                        h.post(new Runnable() { @Override public void run() { if (s == sessao) { mostrarEntrada(); avisar("Não deu para entrar", x.getMessage()); } } });
                    } catch (JSONException ignored) { }
                } }.start();
            } }).show();
    }

    private void sair() {
        new AlertDialog.Builder(this).setTitle("Sair da conta?")
            .setMessage("Os repositórios continuam no tablet. Para sincronizar, será preciso entrar de novo.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Sair", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                Dados.sair(MainActivity.this);
                itens = null;
                donos = null;
                WidgetSinc.atualizar(MainActivity.this);
                mostrarEntrada();
            } }).show();
    }

    // ── início ─────────────────────────────────────────────────────────

    @Override
    public void sincronizar(Repo r) {
        List<Repo> l = new ArrayList<Repo>();
        l.add(r);
        comArquivos(l);
    }

    @Override
    public void sincronizarVarios() {
        List<Repo> l = new ArrayList<Repo>(), todos = Dados.repos(this);
        for (Repo r : todos) if (r.marcado) l.add(r);
        comArquivos(l.isEmpty() ? todos : l);
        for (Repo r : todos) r.marcado = false;
        if (tela == INICIO) { for (Telas.Cartao k : inicio.cartoes) k.atualizar(); telas.rodape(inicio); }
    }

    private void comArquivos(List<Repo> l) {
        if (temArquivos()) Motor.sincronizar(this, l);
        else pedirArquivos();
    }

    @Override public void marcou() { telas.rodape(inicio); }

    @Override
    public void opcoes(final Repo r, View v) {
        if (r.estado != Repo.PARADO) return;
        PopupMenu m = new PopupMenu(this, v);
        m.getMenu().add(0, 1, 0, "Sincronizar");
        m.getMenu().add(0, 2, 0, "Abrir no GitHub");
        if (r.erro) m.getMenu().add(0, 3, 0, "Ver o problema");
        m.getMenu().add(0, 4, 0, "Tirar da lista");
        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { @Override public boolean onMenuItemClick(android.view.MenuItem i) {
            switch (i.getItemId()) {
                case 1: sincronizar(r); break;
                case 2: abrir("https://github.com/" + r.nome); break;
                case 3: avisar(r.curto(), r.resumo); break;
                case 4: tirar(r); break;
            }
            return true;
        } });
        m.show();
    }

    private void tirar(final Repo r) {
        new AlertDialog.Builder(this).setTitle("Tirar " + r.curto() + " da lista?")
            .setMessage("A pasta continua no tablet, em " + Telas.bonito(r.pasta) + ". O app só deixa de sincronizar.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Tirar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                Dados.retirar(MainActivity.this, r);
                mostrarInicio();
                WidgetSinc.atualizar(MainActivity.this);
            } }).show();
    }

    @Override
    public void menu(View v) {
        PopupMenu m = new PopupMenu(this, v);
        final boolean gh = prefs.getBoolean("preferirGitHub", false);
        m.getMenu().add(0, 1, 0, "Conta: " + prefs.getString("login", "")).setEnabled(false);
        m.getMenu().add(0, 2, 0, "Em conflito, vale: " + (gh ? "GitHub" : "tablet"));
        m.getMenu().add(0, 5, 0, "Liberar organização…");
        m.getMenu().add(0, 3, 0, "Cores…");
        m.getMenu().add(0, 4, 0, "Sair da conta…");
        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { @Override public boolean onMenuItemClick(android.view.MenuItem i) {
            switch (i.getItemId()) {
                case 2: conflitos(gh); break;
                case 3: cores(); break;
                case 4: sair(); break;
                case 5: liberarOrganizacao(); break;
            }
            return true;
        } });
        m.show();
    }

    private void conflitos(boolean gh) {
        new AlertDialog.Builder(this).setTitle("Quando os dois lados mudam a mesma linha, vale:")
            .setSingleChoiceItems(new String[]{"A versão do tablet", "A versão do GitHub"}, gh ? 1 : 0, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    prefs.edit().putBoolean("preferirGitHub", w == 1).apply();
                    d.dismiss();
                    toast("A outra versão continua no histórico do Git");
                }
            }).setNegativeButton("Cancelar", null).show();
    }

    @Override public void cores() { mostrarCores(); }

    @Override
    public void tema(String id) {
        boolean igual = prefs.contains("cores") && id.equals(tema.id);
        prefs.edit().putString("cores", id).commit();
        WidgetSinc.atualizar(this);
        if (igual) avancar(); else recreate();
    }

    @Override public void voltar() { avancar(); if (tela == INICIO) Motor.olhar(this); }

    // ── lista do GitHub ────────────────────────────────────────────────

    @Override
    public void adicionar() {
        filtro = "";
        dono = "";
        busca = campo("Buscar por nome");
        busca.setBackground(null);
        busca.setPadding(telas.dp(8), 0, telas.dp(12), 0);
        busca.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        busca.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) { filtro = e.toString(); filtrar(); }
        });
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        topoLista = new FrameLayout(this);
        l.addView(topoLista, new LinearLayout.LayoutParams(-1, -2));
        ListView v = new ListView(this);
        v.setDivider(new android.graphics.drawable.ColorDrawable(tema.barra));
        v.setDividerHeight(telas.dp(1));
        v.setSelector(new android.graphics.drawable.ColorDrawable(0));
        lista = new BaseAdapter() {
            @Override public int getCount() { return Math.max(1, visiveis.size()); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public int getViewTypeCount() { return 1; }
            @Override public View getView(int i, View velho, ViewGroup g) {
                if (visiveis.isEmpty()) {
                    View r = telas.recado(carregando ? "Buscando seus repositórios…" : erroLista != null ? erroLista + "\n\nToque para tentar de novo."
                        : filtro.isEmpty() ? "Nenhum repositório por aqui.\n\nSe for de uma organização, toque para liberar o acesso no GitHub." : "Nada com \"" + filtro + "\".");
                    if (erroLista != null) r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { carregar(); } });
                    else if (!carregando && filtro.isEmpty()) r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { liberarOrganizacao(); } });
                    return r;
                }
                final GitHub.Item it = visiveis.get(i);
                View r = telas.item(it, noTablet(it.nome));
                r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { escolher(it); } });
                return r;
            }
        };
        v.setAdapter(lista);
        l.addView(v, new LinearLayout.LayoutParams(-1, 0, 1));
        trocar(LISTA, l);
        topo();
        filtrar();
        carregar();
    }

    private void topo() {
        ViewGroup p = (ViewGroup) busca.getParent();
        boolean foco = busca.hasFocus();
        if (p != null) p.removeView(busca);
        topoLista.removeAllViews();
        topoLista.addView(telas.listaTopo(busca, donos == null ? new ArrayList<String>() : donos, dono, prefs.getString("login", "")));
        if (foco) busca.requestFocus();
    }

    private boolean noTablet(String nome) {
        for (Repo r : Motor.visiveis(this)) if (r.nome.equalsIgnoreCase(nome)) return true;
        return false;
    }

    private static GitHub.Item achar(String nome) {
        if (itens != null) for (GitHub.Item i : itens) if (i.nome.equals(nome)) return i;
        return null;
    }

    private void carregar() {
        if (carregando) return;
        carregando = true;
        erroLista = null;
        lista.notifyDataSetChanged();
        new Thread("lista") { @Override public void run() {
            try {
                final List<GitHub.Item> l = GitHub.repositorios(MainActivity.this);
                final String eu = prefs.getString("login", "");
                TreeSet<String> orgs = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
                for (GitHub.Item i : l) orgs.add(i.dono);
                try { orgs.addAll(GitHub.organizacoes(MainActivity.this)); } catch (GitHub.Erro ignored) { }
                orgs.remove(eu);
                final List<String> ds = new ArrayList<String>();
                ds.add(eu);
                ds.addAll(orgs);
                h.post(new Runnable() { @Override public void run() {
                    carregando = false;
                    itens = l;
                    donos = ds;
                    if (tela == LISTA) { topo(); filtrar(); }
                } });
            } catch (final GitHub.Erro e) {
                h.post(new Runnable() { @Override public void run() {
                    carregando = false;
                    erroLista = e.getMessage();
                    if (tela != LISTA) return;
                    if (itens != null && !itens.isEmpty()) toast(e.getMessage());
                    filtrar();
                } });
            }
        } }.start();
    }

    /** O GitHub só mostra repositórios privados de uma organização depois que ela libera o app. */
    @Override
    public void liberarOrganizacao() {
        new AlertDialog.Builder(this).setTitle("Liberar organização")
            .setMessage("O GitHub pede uma liberação para cada organização.\n\n1. Na página que vai abrir, desça até \"Organization access\".\n2. Toque em \"Grant\" ao lado da organização. Se aparecer \"Request\", um dono dela precisa aprovar o pedido.\n3. Volte ao Laço: a lista se atualiza sozinha.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Abrir o GitHub", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                foiLiberar = true;
                abrir(GitHub.PAGINA_ORGANIZACOES);
            } }).show();
    }

    @Override public void dono(String d) { dono = d; topo(); filtrar(); }

    static String simples(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT).trim();
    }

    private void filtrar() {
        visiveis = new ArrayList<GitHub.Item>();
        String[] f = simples(filtro).split("\\s+");
        if (itens != null) for (GitHub.Item i : itens) {
            if (!dono.isEmpty() && !i.dono.equalsIgnoreCase(dono)) continue;
            String n = simples(i.nome + " " + i.descricao);
            boolean ok = true;
            for (String p : f) ok &= n.contains(p);
            if (ok) visiveis.add(i);
        }
        lista.notifyDataSetChanged();
    }

    private void teclado(boolean on) {
        InputMethodManager m = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (!on) m.hideSoftInputFromWindow(raiz.getWindowToken(), 0);
    }

    // ── escolher a pasta e clonar ──────────────────────────────────────

    private boolean temArquivos() { return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED; }

    private void pedirArquivos() {
        requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, PEDE_ARQUIVOS);
    }

    @Override
    public void escolher(GitHub.Item i) {
        teclado(false);
        if (noTablet(i.nome)) { toast(i.nome.substring(i.nome.indexOf('/') + 1) + " já está no tablet"); return; }
        escolhido = i;
        if (!temArquivos()) { pedirArquivos(); return; }
        final String ultima = prefs.getString("ultimaPasta", null);
        if (ultima == null || !new File(ultima).isDirectory()) { pedirPasta(); return; }
        new AlertDialog.Builder(this).setTitle("Onde salvar " + i.nome.substring(i.nome.indexOf('/') + 1) + "?")
            .setItems(new String[]{"Em " + Telas.bonito(ultima) + " (última usada)", "Escolher ou criar outra pasta"}, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { if (w == 0) salvarEm(new File(ultima)); else pedirPasta(); }
            }).setNegativeButton("Cancelar", null).show();
    }

    @Override
    public void onRequestPermissionsResult(int q, String[] p, int[] r) {
        if (!temArquivos()) avisar("Falta a permissão", "Sem acesso aos arquivos, o Laço não consegue salvar os repositórios. Libere em Configurações > Apps > Laço > Permissões.");
        else if (escolhido != null) escolher(escolhido);
    }

    /** O seletor de pastas do próprio Android, que também cria pastas. */
    private void pedirPasta() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:"));
        i.putExtra("android.content.extra.SHOW_ADVANCED", true);
        try {
            startActivityForResult(i, PEDE_PASTA);
            toast("Escolha a pasta, ou crie uma, e toque em \"Usar esta pasta\"");
        } catch (ActivityNotFoundException e) {
            avisar("Seletor não encontrado", "Este aparelho não tem o seletor de pastas do Android.");
        }
    }

    @Override
    protected void onActivityResult(int q, int r, Intent d) {
        if (q != PEDE_PASTA || r != RESULT_OK || d == null || d.getData() == null) return;
        String p = caminho(DocumentsContract.getTreeDocumentId(d.getData()), d.getData().getAuthority());
        if (p == null) { avisar("Escolha outra pasta", "O Git precisa de uma pasta do armazenamento interno do tablet. Cartão de memória e nuvem não servem."); return; }
        salvarEm(new File(p));
    }

    /** "primary:www/apps" vira /storage/emulated/0/www/apps; o resto não é um caminho gravável. */
    static String caminho(String id, String autoridade) {
        String base = "/storage/emulated/0";
        if (id != null && "com.android.providers.downloads.documents".equals(autoridade))
            return id.startsWith("raw:" + base) ? id.substring(4) : id.equals("downloads") ? base + "/Download" : null;
        if (!"com.android.externalstorage.documents".equals(autoridade) || id == null) return null;
        if (id.startsWith("home:")) return (base + "/Documents/" + id.substring(5)).replaceAll("/+$", "");
        if (!id.startsWith("primary:")) return null;
        String r = id.substring(8);
        return r.isEmpty() ? base : base + "/" + r;
    }

    private void salvarEm(File pasta) {
        if (escolhido == null) { avisar("Quase lá", "O app foi reiniciado no meio do caminho. Escolha o repositório de novo."); return; }
        if (!pasta.isDirectory() || !pasta.canWrite()) { avisar("Escolha outra pasta", "Não consigo gravar em " + Telas.bonito(pasta.getPath()) + "."); return; }
        prefs.edit().putString("ultimaPasta", pasta.getPath()).apply();
        Motor.adicionar(this, escolhido, pasta);
        escolhido = null;
        mostrarInicio();
    }

    // ── avisos do motor ────────────────────────────────────────────────

    @Override
    public void mudou(Repo r) {
        if (tela != INICIO || isDestroyed()) return;
        if (r == null && Motor.visiveis(this).size() != inicio.cartoes.size()) { mostrarInicio(); return; }
        for (Telas.Cartao k : inicio.cartoes) if (r == null || k.r == r) k.atualizar();
        telas.rodape(inicio);
    }

    @Override
    public void avisar(String titulo, String texto) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this).setTitle(titulo).setMessage(texto).setPositiveButton("OK", null).show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
