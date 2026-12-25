package br.com.jhonatan.laco;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** O que o app guarda: preferências, repositórios e o acesso ao GitHub (cifrado). */
final class Dados {
    private static List<Repo> repos;

    private Dados() { }

    static SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences("laco", Context.MODE_PRIVATE); }

    // ── repositórios ───────────────────────────────────────────────────

    static synchronized List<Repo> repos(Context c) {
        if (repos == null) {
            repos = new ArrayList<Repo>();
            try {
                JSONArray a = new JSONArray(prefs(c).getString("repos", "[]"));
                for (int i = 0; i < a.length(); i++) repos.add(Repo.de(a.getJSONObject(i)));
            } catch (JSONException ignored) { }
        }
        return new ArrayList<Repo>(repos);
    }

    static synchronized void salvar(Context c) {
        JSONArray a = new JSONArray();
        try {
            for (Repo r : repos(c)) a.put(r.json());
        } catch (JSONException ignored) { }
        prefs(c).edit().putString("repos", a.toString()).apply();
    }

    static synchronized void incluir(Context c, Repo r) {
        repos(c);
        for (int i = repos.size() - 1; i >= 0; i--) if (repos.get(i).pasta.equals(r.pasta)) repos.remove(i);
        repos.add(r);
        salvar(c);
    }

    static synchronized void retirar(Context c, Repo r) {
        repos(c);
        repos.remove(r);
        salvar(c);
    }

    static Repo porPasta(Context c, String pasta) {
        for (Repo r : repos(c)) if (r.pasta.equals(pasta)) return r;
        return null;
    }

    // ── acesso ─────────────────────────────────────────────────────────

    private static SecretKey chave() throws Exception {
        KeyStore k = KeyStore.getInstance("AndroidKeyStore");
        k.load(null);
        if (!k.containsAlias("acesso")) {
            KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            g.init(new KeyGenParameterSpec.Builder("acesso", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            g.generateKey();
        }
        return (SecretKey) k.getKey("acesso", null);
    }

    static void guardarAcesso(Context c, JSONObject o) throws Exception {
        Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
        x.init(Cipher.ENCRYPT_MODE, chave());
        byte[] d = x.doFinal(o.toString().getBytes(StandardCharsets.UTF_8));
        prefs(c).edit().putString("acesso", Base64.encodeToString(x.getIV(), Base64.NO_WRAP) + "." + Base64.encodeToString(d, Base64.NO_WRAP)).commit();
    }

    static JSONObject acesso(Context c) {
        String s = prefs(c).getString("acesso", null);
        if (s == null) return null;
        try {
            String[] p = s.split("\\.");
            Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
            x.init(Cipher.DECRYPT_MODE, chave(), new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
            return new JSONObject(new String(x.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null; // a chave sumiu (restauração, troca de bloqueio): é só entrar de novo
        }
    }

    static boolean entrou(Context c) { return prefs(c).contains("acesso"); }

    static void sair(Context c) { prefs(c).edit().remove("acesso").remove("login").remove("nome").remove("email").apply(); }

    // ── textos ─────────────────────────────────────────────────────────

    static String haQuanto(long t) {
        if (t <= 0) return "nunca sincronizado";
        long m = (System.currentTimeMillis() - t) / 60000;
        if (m < 1) return "agora mesmo";
        if (m < 60) return "há\u00a0" + m + "\u00a0min";
        if (m < 1440) return "há\u00a0" + m / 60 + "\u00a0h";
        long d = m / 1440;
        return d == 1 ? "ontem" : "há\u00a0" + d + "\u00a0dias";
    }
}
