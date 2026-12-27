<p align="center"><img src="docs/icone-corda.png" width="120" alt="Ícone do Laço"></p>
<h1 align="center">Laço</h1>
<p align="center">Seus repositórios do GitHub no tablet Android, sincronizados com um toque.</p>

![Tela inicial com seis repositórios, cada um com a sua corda até o GitHub](docs/telas/01-inicio.png)

O Laço clona seus repositórios para uma pasta do tablet e cuida do resto. Você edita os arquivos no app que quiser, toca em **Sincronizar**, e ele faz commit, pull, merge e push sozinho, em português.

## Instalar

1. Baixe o [**Laco.apk**](https://github.com/jhonatanffelipe/laco/releases/latest/download/Laco.apk) (4 MB) no tablet.
2. Abra o arquivo e permita a instalação de fontes desconhecidas.
3. Toque em **Entrar com o GitHub**. O app mostra um código, você o digita no site do GitHub e autoriza. O Laço nunca vê sua senha.

**Quem tem a 1.1** precisa desinstalá-la antes: a chave de assinatura mudou, e o Android não atualiza por cima. As pastas dos repositórios continuam no tablet. No app novo, entre no GitHub de novo e, em **Adicionar**, escolha as mesmas pastas.

Requisitos: Android 8 ou superior e processador ARM64.

## Usar

**Ler a lista.** Cada repositório é uma corda entre o tablet e o GitHub:

| Corda | O que quer dizer |
|---|---|
| esticada | em dia |
| frouxa, com um número | há mudanças para enviar |
| partida | deu erro; o motivo está embaixo |
| pontilhada | na fila, ou nunca sincronizado |
| enchendo | sincronizando agora |

**Trazer um repositório.** Toque em **Adicionar**, filtre por nome ou por conta (a sua e as organizações) e escolha. O seletor do próprio Android abre para você escolher ou criar a pasta. Se o repositório já estiver clonado ali, o Laço só passa a acompanhá-lo.

**Sincronizar.** Há três jeitos no app e um fora dele:

- as setas da linha sincronizam só aquele repositório;
- toque em algumas linhas para selecioná-las e depois em **Sincronizar selecionados**;
- **Sincronizar tudo** cuida de todos, dois por vez;
- o widget da tela inicial sincroniza tudo sem abrir o app.

| Escolher repositórios | Selecionar | Acompanhar |
|---|---|---|
| ![Lista do GitHub com filtro por conta](docs/telas/03-lista.png) | ![Dois repositórios selecionados](docs/telas/04-selecao.png) | ![Andamento de cada repositório](docs/telas/05-sincronizando.png) |

### Widget

![Widget nos temas claro e escuro](docs/telas/08-widget.png)

Segure a tela inicial do tablet, toque em **Widgets** e procure por **Laço**.

### Claro, escuro e celular

O tema é claro; a lua, no alto da tela, troca para o escuro. No celular, a corda desce para baixo do nome.

| Escuro | Celular |
|---|---|
| ![Lista no tema escuro](docs/telas/06-escuro.png) | <img src="docs/telas/07-celular.png" width="260" alt="Lista no celular"> |

## O que acontece ao sincronizar

1. **Commit**, se houver mudanças. A mensagem sai do que mudou: `Adiciona notas.md e atualiza 3 arquivos em src`. O autor é você.
2. **Busca** o que há de novo no GitHub.
3. **Merge**, se os dois lados mudaram.
4. **Push**. Se alguém enviar algo nesse meio-tempo, ele busca, junta e tenta de novo.

**Conflitos.** Mudanças em partes diferentes do mesmo arquivo são mantidas dos dois lados. Quando os dois mudam a mesma linha, vale a versão do tablet, ou a do GitHub, se você preferir (menu ☰). A outra versão continua no histórico, e a mensagem do merge lista os arquivos. Se um lado apagou um arquivo que o outro alterou, o arquivo alterado fica.

**O que ele não envia sozinho**, e avisa:

- arquivos novos que costumam ter senhas ou chaves: `.env`, `.pem`, `.key`, `.jks` e parecidos;
- arquivos novos com mais de 95 MB, que o GitHub recusaria;
- outro repositório Git dentro da pasta.

## Limites

- O Laço envia direto para a branch em que o repositório está. Branches protegidas recusam esse envio, e o app avisa.
- Em repositórios em que você só tem leitura, ele apenas atualiza.
- A pasta precisa ficar no armazenamento interno; cartão de memória e nuvem não servem.
- Não há suporte a Git LFS nem a submódulos.
- Uma organização pode bloquear apps de fora. Em **Adicionar**, toque em **+ Organização** e depois em **Grant** no GitHub. Se aparecer **Request**, um dono da organização precisa aprovar.

## Como funciona

- **Git de verdade.** O APK leva o Git 2.43 compilado para ARM64, com HTTPS. O merge é o do próprio Git.
- **Acesso.** O login usa o [device flow](https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/authorizing-oauth-apps#device-flow) do GitHub. O token vale 8 horas e é renovado pelo app; fica cifrado com uma chave do Android Keystore e nunca é gravado nos repositórios.
- **Permissões pedidas ao GitHub:** `repo` (ler e enviar), `workflow` (alterar `.github/workflows`) e `read:org` (listar organizações). Para revogar, use GitHub > Settings > Applications.
- **DNS.** Um programa em C não enxerga o DNS do Android, então o app resolve o endereço e o informa ao Git.
- **`targetSdk` 28** de propósito: a partir do 30, o Android corta o acesso direto às pastas, e o Git deixaria de funcionar nelas.

| Arquivo | Papel |
|---|---|
| [`Git.java`](app/java/br/com/jhonatan/laco/Git.java) | A sincronização inteira, sem depender do Android |
| [`Motor.java`](app/java/br/com/jhonatan/laco/Motor.java) | Fila em segundo plano |
| [`GitHub.java`](app/java/br/com/jhonatan/laco/GitHub.java) | Login e API |
| [`Telas.java`](app/java/br/com/jhonatan/laco/Telas.java) | Interface |
| [`Corda.java`](app/java/br/com/jhonatan/laco/Corda.java) | A corda de cada repositório |
| [`WidgetSinc.java`](app/java/br/com/jhonatan/laco/WidgetSinc.java) | Widget |

## Testes

`scripts/testar.sh` roda 52 verificações com repositórios reais: conflitos, renomeações, binários, envio simultâneo, merge interrompido e arquivos sigilosos. Falta validar a interface em um tablet. Os prints saem de `scripts/prints.sh`, que roda o código das telas fora do Android, com dados de exemplo. O do widget é uma maquete.

## Gerar o APK

Em um Ubuntu 24.04 x86_64, como root:

```bash
scripts/1-baixar.sh   # ferramentas e código de terceiros
scripts/2-git.sh      # Git para ARM64
scripts/3-apk.sh      # compila e assina
```

## Publicar uma versão

Envie `Laco.apk` e `Laco.apk.sha256` para o ramo `download` e, em **Actions > Publicar release**, toque em **Run workflow**. O ramo é apagado no fim.

## Licença

GPLv2, a mesma do [Git](https://git-scm.com). Também usa [curl](https://curl.se), [mbedTLS](https://github.com/Mbed-TLS/mbedtls), [zlib](https://zlib.net), a letra [Barlow](https://github.com/jpt/barlow), de licença [OFL](app/fontes/LICENCA-OFL.txt).
