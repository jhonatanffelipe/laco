package br.com.jhonatan.laco;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Login por código e as poucas chamadas da API que o app usa. */
final class GitHub {
    /** Identificador público do OAuth App "Laço". Não é segredo; o login por código não usa segredo. */
    static final String CLIENTE = "Ov23liJq3tUe8wple5ym";
    private static final String ESCOPOS = "repo workflow read:org";

    static final class Erro extends Exception {
        final int codigo;
        Erro(int codigo, String m) { super(m); this.codigo = codigo; }
    }

    /** Um repositório na lista do GitHub. */
    static final class Item {
        String nome, dono, descricao, url;
        boolean privado, podeEnviar;
        long atualizado;
    }

    /** Onde a pessoa vê e libera, no GitHub, as organizações que o Laço alcança. */
    static final String PAGINA_ORGANIZACOES = "https://github.com/settings/connections/applications/" + CLIENTE;

    private GitHub() { }

    static boolean temLogin() { return !CLIENTE.isEmpty(); }

    // ── HTTP ───────────────────────────────────────────────────────────

    private static final class Resposta { int codigo; String corpo, link; }

    private static Resposta http(String metodo, String url, String corpo, String token) throws Erro {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setRequestMethod(metodo);
            h.setConnectTimeout(15000);
            h.setReadTimeout(30000);
            h.setRequestProperty("User-Agent", "Laco-Android");
            h.setRequestProperty("Accept", url.startsWith("https://api.") ? "application/vnd.github+json" : "application/json");
            if (token != null) h.setRequestProperty("Authorization", "Bearer " + token);
            if (corpo != null) {
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                h.getOutputStream().write(corpo.getBytes(StandardCharsets.UTF_8));
            }
            Resposta r = new Resposta();
            r.codigo = h.getResponseCode();
            InputStream in = r.codigo >= 400 ? h.getErrorStream() : h.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            if (in != null) {
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                in.close();
            }
            r.corpo = o.toString("UTF-8");
            r.link = h.getHeaderField("Link");
            return r;
        } catch (IOException e) {
            throw new Erro(0, "Sem conexão com o GitHub. Confira a internet.");
        } finally {
            if (h != null) h.disconnect();
        }
    }

    private static String form(String... kv) {
        StringBuilder b = new StringBuilder();
        try {
            for (int i = 0; i < kv.length; i += 2) b.append(i > 0 ? "&" : "").append(kv[i]).append('=').append(URLEncoder.encode(kv[i + 1], "UTF-8"));
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
        return b.toString();
    }

    private static JSONObject post(String url, String corpo) throws Erro {
        Resposta r = http("POST", url, corpo, null);
        try {
            return new JSONObject(r.corpo);
        } catch (JSONException e) {
            throw new Erro(r.codigo, "O GitHub respondeu de um jeito inesperado (" + r.codigo + ").");
        }
    }

    // ── login ──────────────────────────────────────────────────────────

    /** Pede o código que a pessoa digita em github.com/login/device. */
    static JSONObject pedirCodigo() throws Erro {
        JSONObject j = post("https://github.com/login/device/code", form("client_id", CLIENTE, "scope", ESCOPOS));
        if (!j.has("user_code")) throw new Erro(0, j.optString("error_description", "O GitHub não gerou o código."));
        return j;
    }

    /** Uma consulta: null enquanto a pessoa não autorizou. O intervalo pode crescer. */
    static JSONObject consultar(String codigo, int[] intervalo) throws Erro {
        JSONObject j = post("https://github.com/login/oauth/access_token",
            form("client_id", CLIENTE, "device_code", codigo, "grant_type", "urn:ietf:params:oauth:grant-type:device_code"));
        if (j.has("access_token")) return j;
        String e = j.optString("error");
        if (e.equals("authorization_pending")) return null;
        if (e.equals("slow_down")) { intervalo[0] = Math.max(intervalo[0] + 5, j.optInt("interval")); return null; }
        if (e.equals("expired_token") || e.equals("token_expired")) throw new Erro(0, "O código venceu. Peça outro.");
        if (e.equals("access_denied")) throw new Erro(0, "O acesso foi negado no GitHub.");
        throw new Erro(0, j.optString("error_description", "O login falhou."));
    }

    /** Confere o acesso, descobre quem é a pessoa e guarda tudo. */
    static void entrar(Context c, JSONObject resposta) throws Erro {
        String t = resposta.optString("access_token");
        JSONObject u = objeto(http("GET", "https://api.github.com/user", null, t));
        try {
            guardar(c, resposta);
        } catch (Exception e) {
            throw new Erro(0, "Não consegui guardar o acesso com segurança neste aparelho.");
        }
        String login = u.optString("login"), nome = u.isNull("name") ? "" : u.optString("name").trim();
        Dados.prefs(c).edit().putString("login", login).putString("nome", nome.isEmpty() ? login : nome)
            .putString("email", u.isNull("email") || u.optString("email").isEmpty() ? u.optLong("id") + "+" + login + "@users.noreply.github.com" : u.optString("email")).apply();
    }

    private static void guardar(Context c, JSONObject r) throws Exception {
        long agora = System.currentTimeMillis();
        JSONObject g = new JSONObject().put("token", r.getString("access_token"));
        if (r.has("refresh_token")) g.put("renovar", r.getString("refresh_token")).put("vence", agora + r.optLong("expires_in", 28800) * 1000);
        Dados.guardarAcesso(c, g);
    }

    /** O token em uso, renovado quando está para vencer. */
    static synchronized String token(Context c) throws Erro {
        JSONObject g = Dados.acesso(c);
        if (g == null) throw new Erro(401, "Entre de novo com o GitHub.");
        if (!g.has("renovar") || g.optLong("vence") - System.currentTimeMillis() > 30 * 60000) return g.optString("token");
        JSONObject j = post("https://github.com/login/oauth/access_token",
            form("client_id", CLIENTE, "grant_type", "refresh_token", "refresh_token", g.optString("renovar")));
        if (!j.has("access_token")) throw new Erro(401, "Seu acesso venceu. Entre de novo com o GitHub.");
        try {
            guardar(c, j);
        } catch (Exception e) {
            throw new Erro(0, "Não consegui guardar o acesso com segurança neste aparelho.");
        }
        return j.optString("access_token");
    }

    /** Cabeçalho que o Git manda ao github.com. */
    static String cabecalho(String token) {
        return "Authorization: Basic " + Base64.encodeToString(("x-access-token:" + token).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    // ── API ────────────────────────────────────────────────────────────

    private static void conferir(Resposta r) throws Erro {
        if (r.codigo < 300) return;
        String m = "";
        try { m = new JSONObject(r.corpo).optString("message"); } catch (JSONException ignored) { }
        if (r.codigo == 401) throw new Erro(401, "O GitHub não aceitou o acesso. Entre de novo.");
        if (m.contains("rate limit")) throw new Erro(r.codigo, "Muitas consultas seguidas. Espere alguns minutos.");
        throw new Erro(r.codigo, "O GitHub respondeu com erro " + r.codigo + (m.isEmpty() ? "." : ": " + m));
    }

    private static JSONObject objeto(Resposta r) throws Erro {
        conferir(r);
        try {
            return new JSONObject(r.corpo);
        } catch (JSONException e) {
            throw new Erro(0, "O GitHub respondeu de um jeito inesperado.");
        }
    }

    private static List<JSONObject> paginas(Context c, String url) throws Erro {
        List<JSONObject> l = new ArrayList<JSONObject>();
        String t = token(c);
        for (int p = 0; url != null && p < 30; p++) {
            Resposta r = http("GET", url, null, t);
            conferir(r);
            try {
                JSONArray a = new JSONArray(r.corpo);
                for (int i = 0; i < a.length(); i++) l.add(a.getJSONObject(i));
            } catch (JSONException e) {
                throw new Erro(0, "O GitHub respondeu de um jeito inesperado.");
            }
            url = proxima(r.link);
        }
        return l;
    }

    static String proxima(String link) {
        if (link == null) return null;
        for (String s : link.split(",")) if (s.contains("rel=\"next\"")) {
            String u = s.substring(s.indexOf('<') + 1, s.indexOf('>'));
            return u.startsWith("https://api.github.com/") ? u : null;
        }
        return null;
    }

    /** Tudo o que a pessoa alcança: seus, de organizações e onde colabora. */
    static List<Item> repositorios(Context c) throws Erro {
        List<Item> l = new ArrayList<Item>();
        for (JSONObject j : paginas(c, "https://api.github.com/user/repos?per_page=100&sort=pushed&affiliation=owner,collaborator,organization_member")) l.add(item(j));
        return l;
    }

    static Item item(JSONObject j) {
        Item i = new Item();
        i.nome = j.optString("full_name");
        i.dono = i.nome.substring(0, i.nome.indexOf('/'));
        i.descricao = j.isNull("description") ? "" : j.optString("description");
        i.url = "https://github.com/" + i.nome + ".git";
        i.privado = j.optBoolean("private");
        JSONObject p = j.optJSONObject("permissions");
        i.podeEnviar = !j.optBoolean("archived") && p != null && p.optBoolean("push");
        i.atualizado = data(j.optString("pushed_at"));
        return i;
    }

    static long data(String iso) {
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.ROOT);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(iso).getTime();
        } catch (java.text.ParseException e) {
            return 0;
        }
    }

    /** Organizações da conta, mesmo as que ainda não têm repositório visível. */
    static List<String> organizacoes(Context c) throws Erro {
        List<String> l = new ArrayList<String>();
        for (JSONObject j : paginas(c, "https://api.github.com/user/orgs?per_page=100")) l.add(j.optString("login"));
        return l;
    }
}
