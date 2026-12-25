package br.com.jhonatan.laco;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;

/** Um repositório ligado a uma pasta do tablet. */
final class Repo {
    static final int PARADO = 0, FILA = 1, RODANDO = 2;

    String nome;              // dono/nome
    String pasta;
    boolean podeEnviar = true, privado;
    long quando;              // última sincronização
    String resumo = "";
    boolean erro;

    // só em memória
    volatile int estado = PARADO, porcento = -1, mudancas = -1;
    volatile String etapa = "";
    boolean marcado;

    File dir() { return new File(pasta); }

    String curto() { return nome.substring(nome.indexOf('/') + 1); }

    String dono() { return nome.substring(0, nome.indexOf('/')); }

    JSONObject json() throws JSONException {
        return new JSONObject().put("nome", nome).put("pasta", pasta).put("podeEnviar", podeEnviar).put("privado", privado)
            .put("quando", quando).put("resumo", resumo).put("erro", erro);
    }

    static Repo de(JSONObject j) throws JSONException {
        Repo r = new Repo();
        r.nome = j.getString("nome");
        r.pasta = j.getString("pasta");
        r.podeEnviar = j.optBoolean("podeEnviar", true);
        r.privado = j.optBoolean("privado");
        r.quando = j.optLong("quando");
        r.resumo = j.optString("resumo");
        r.erro = j.optBoolean("erro");
        return r;
    }
}
