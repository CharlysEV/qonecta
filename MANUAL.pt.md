# Qonecta+ · Manual do utilizador

**Idiomas:** [Español](MANUAL.md) · **Português** · [English](MANUAL.en.md) · [Italiano](MANUAL.it.md) · [Deutsch](MANUAL.de.md)

Manual para condutores da versão **0.3** do Qonecta+, de **[CharlysEV](https://github.com/CharlysEV)**, a partir do [HeadQLink](https://github.com/ryazrm/headqlink), de **ryazrm**
([CharlysEV/qonecta](https://github.com/CharlysEV/qonecta)).
Qonecta+ é o novo nome do HeadQLink desde a versão 0.2.52 (a mesma aplicação; instala-se por cima e mantém as definições).
Os nomes de botões e menus aparecem «entre aspas», tal como a aplicação os mostra em **Português (Portugal)**.

> [!NOTE]
> **Português do Brasil.** Se escolher o idioma «Português (Brasil)», alguns nomes mudam:
>
> | Portugal | Brasil |
> |---|---|
> | «Ligar» / «Desligar» | «Conectar» / «Desconectar» |
> | «Definições» | «Configurações» |
> | «Hotspot do telemóvel» | «Ponto de acesso do celular» |
> | «Estado» · «Em direto» | «Status» · «Ao vivo» |
> | «Exportar registo» | «Exportar log» |
> | «Info. da aplicação» · «Forçar paragem» | «Info do app» · «Forçar parada» |
> | «Modo de programador» | «Modo de desenvolvedor» |
> | «A iniciar o Auto…» / «A fechar o Auto…» | «Iniciando o Auto…» / «Fechando o Auto…» |
> | «Esperar pelo carro» | «Esperar o carro» |
> | «Arranque manual» | «Início manual» |
> | Transferências | Downloads |

> [!WARNING]
> Faça toda a configuração **com o carro estacionado**. Não mexa no telemóvel enquanto conduz, e não veja vídeos, TV,
> páginas web nem jogos no ecrã do carro se não estiver parado.

**Resumo rápido**

1. Instale o APK a partir das [Releases do GitHub](https://github.com/CharlysEV/qonecta/releases).
2. Abra o Qonecta+ e siga o assistente de 3 passos até a «Verificação» dizer «Tudo pronto».
3. No carro: ative o hotspot do telemóvel, abra a aplicação de espelhamento no ecrã do carro e toque em «Ligar».
4. Quando o Android Auto aparecer, bloqueie o telemóvel e guarde-o.

## Índice

1. [O que é e o que precisa](#1-o-que-é-e-o-que-precisa)
2. [Instalação](#2-instalação)
3. [Primeiro arranque](#3-primeiro-arranque)
4. [Utilização no carro](#4-utilização-no-carro)
5. [Definições úteis](#5-definições-úteis)
6. [Calor e bateria](#6-calor-e-bateria)
- [Perguntas frequentes](#perguntas-frequentes)
7. [Resolução de problemas](#7-resolução-de-problemas)
8. [Exportar o registo para pedir ajuda](#8-exportar-o-registo-para-pedir-ajuda)
9. [Segurança, privacidade e aviso legal](#9-segurança-privacidade-e-aviso-legal)

---

## 1. O que é e o que precisa

O Qonecta+ leva o **Android Auto** ao ecrã do **Leapmotor C10** através da ligação de espelhamento que o carro já
traz (a da aplicação QDLink/SSPLink). Não é preciso nenhum adaptador nem cabo: o telemóvel e o carro comunicam por
Wi-Fi, e o telemóvel pode ficar **bloqueado e com o ecrã desligado**. Não precisa de root.

Há dois modos à escolha:

| Modo | O que vê no carro |
|---|---|
| «Auto» (recomendado) | Android Auto em ecrã inteiro: mapas, música e mensagens. É o mais leve para o telemóvel e para a ligação. |
| «Auto estendido» | O mesmo, com um painel próprio à esquerda com mais informação do carro e da viagem (rota, condução, viagens, instrumentos, eficiência) e mais funcionalidades (fotos, vídeos, web, TV, rádio, jogos). |

**O que precisa**

| | |
|---|---|
| Carro | Leapmotor C10 com a aplicação de espelhamento (projeção do telemóvel) no ecrã. Também funciona num **T03** com o Android Auto normal (confirmado por um utilizador). |
| Telemóvel | Android com o **Android Auto** instalado. Recomenda-se **Android 10 ou superior**; escolher o idioma da aplicação precisa do Android 13. |
| Testado em | Samsung Galaxy **S25 Ultra** com **Android 16** e Android Auto 17.7 e 17.9. Outros telemóveis podem funcionar, mas não foram testados. |
| Android Auto 17.4 ou superior | É preciso ativar uma vez o **modo de programador** do Android Auto e o serviço de **acessibilidade** do Qonecta+. A aplicação guia-o (secção 3). Com versões anteriores não é preciso. |
| Internet (opcional) | Só para funções do «Auto estendido», como rotas, meteorologia ou rádio. |

> [!NOTE]
> **Estado dos testes.** O Qonecta+ é um projeto pessoal e experimental. Numa viagem real com um C10, um S25 Ultra e a
> ligação «Hotspot do telemóvel», o Android Auto funcionou em duas sessões de cerca de 16 minutos cada. Nesse teste o
> telemóvel aqueceu demasiado, por isso esta versão acrescenta o perfil de imagem «Carro», o ecrã do telemóvel
> desligado e a adaptação ao calor (secção 6). A ligação Wi-Fi Direct com o motor QDAuto ainda não foi testada no carro.

---

## 2. Instalação

O Qonecta+ não está no Google Play: instala-se com um ficheiro APK.

### Instalar

1. No telemóvel, abra [github.com/CharlysEV/qonecta/releases](https://github.com/CharlysEV/qonecta/releases).
2. Na versão mais recente, abra **Assets** e toque no ficheiro `.apk` (algo como `com.headqlink.app_0.2….apk`).
3. Abra o ficheiro transferido (a partir da notificação ou em Os meus ficheiros › Transferências).
4. O Android avisa que não pode instalar aplicações desconhecidas dessa fonte. Toque em **Definições**, ative
   **Permitir desta fonte** e volte atrás.
5. Toque em **Instalar**.

<!-- captura: aviso do Android «instalar aplicações desconhecidas» -->

> [!TIP]
> **Aviso do Play Protect.** Como a aplicação não vem do Google Play, o Play Protect pode avisar que é desconhecida ou
> bloqueá-la. Se confia neste projeto, toque em **Mais detalhes › Instalar mesmo assim**.
>
> **Samsung:** se o **Bloqueador automático** estiver ativo (Definições › Segurança e privacidade), não deixa instalar
> APK. Desative-o para instalar e volte a ativá-lo depois, se quiser.

### Atualizar

1. Transfira o APK novo da mesma página de Releases.
2. Instale-o por cima do que tem: as suas definições mantêm-se.
3. Abra o Qonecta+ e veja a «Verificação»: **o Android costuma desativar a acessibilidade ao atualizar**, e é preciso
   voltar a ativá-la.

> [!IMPORTANT]
> Só é possível atualizar com um APK **assinado com a mesma chave**, ou seja, das Releases deste fork. Se o Android
> disser que a aplicação não foi instalada ou que entra em conflito com outra, é porque tem uma versão com outra
> assinatura (por exemplo, o HeadQLink original de ryazrm, que usa o mesmo identificador, ou uma que compilou). Desinstale-a
> primeiro; perderá as definições dela.

### Desinstalar

1. Se não a voltar a usar: nas definições do Android Auto pode sair do modo de programador (menu ⋮).
2. Definições do Android › Aplicações › Qonecta+ › **Desinstalar**.
3. Os registos exportados ficam em Transferências/Qonecta+: apague-os à mão se não os quiser.

---

## 3. Primeiro arranque

Da primeira vez que abre o Qonecta+ aparece um assistente de 3 passos. Faça-o com o carro estacionado; melhor ainda,
dentro do carro e com a aplicação de espelhamento aberta no ecrã dele.

### Passo 1 de 3: boas-vindas

Ecrã «O seu telemóvel, no ecrã do C10», com o que é preciso «Antes de começar». Toque em «Começar».

### Passo 2 de 3: modo e ligação

<!-- captura: passo 2 do assistente, modo e ligação -->

**«O que quer ver no carro?»** Escolha «Auto estendido» ou «Auto» (tabela da secção 1).

> [!NOTE]
> **Privacidade no «Auto estendido».** Os painéis usam a localização do telemóvel, se der autorização, e serviços
> abertos da internet: OpenStreetMap e OSRM para a rota e os carregadores, Open-Meteo para a meteorologia e o vento, e
> radio-browser.info para a rádio. Para fazer as contas, a esses serviços chega a sua posição ou o seu destino. Se não
> quiser, escolha «Auto» ou não conceda a autorização «Fotos, vídeos, música e localização».

**«Ligação ao carro»**

| Opção | Como funciona | Recomendação |
|---|---|---|
| «Hotspot do telemóvel» | O carro liga-se ao hotspot do seu telemóvel. | **Recomendada com «Auto»**: é a que foi testada no C10, também com o ecrã desligado. |
| «Wi-Fi Direct» | O carro cria a rede e o telemóvel liga-se a ela. O hotspot do telemóvel tem de estar desligado. | É a ligação do HeadQLink original. Com o motor QDAuto ainda não foi testada no carro. |
| «Cabo USB» | O telemóvel liga-se por cabo à porta USB de dados do carro, sem Wi-Fi. | **Recomendada com «Auto estendido»**: imagem a 60 fps sem cortes de rádio, e o telemóvel carrega. Só funciona se o carro puser o telemóvel em modo acessório, como faz o C10. Veja [Ligação por cabo USB](#ligação-por-cabo-usb). |

> [!TIP]
> A etiqueta «Recomendado» muda com o modo: «Hotspot do telemóvel» com «Auto» e «Cabo USB» com «Auto
> estendido». Escolha a que quiser antes de tocar em «Continuar».

Toque em «Continuar». Pode alterar o modo e a ligação quando quiser com o botão «Alterar» do ecrã principal.

### Passo 3 de 3: «Preparar o Auto estendido» (ou «Preparar o Auto»)

Aqui está a **Verificação**: uma lista com tudo o que a sua configuração precisa. É a mesma que verá depois no menu ⚙ ›
«Verificação».

<!-- captura: ecrã Verificação -->

**Como a ler**

- No topo aparece «Tudo pronto» (verde) ou «Faltam N coisas»: a vermelho se faltar algo obrigatório e a âmbar se só
  faltar algo recomendado.
- Cada linha tem um ícone (✓ feito, ! falta, ✕ erro, ? desconhecido, … a verificar, i sugestão), a importância
  («Obrigatório», «Recomendado», «Opcional» ou «Sugestão») e um **botão que o leva à definição exata**.
- Atualiza-se sozinha quando volta ao Qonecta+.

**Linha a linha.** Só aparecem as que importam para o seu modo e a sua ligação.

| Linha | O que significa | O que tocar |
|---|---|---|
| «Android Auto» | Tem de estar instalado e ativado. Mostra a versão. | «Instalar» (Play Store) ou «Info. da aplicação» se estiver desativado. |
| «Acessibilidade do Qonecta+» (Obrigatório com Android Auto 17.4 ou superior; Opcional com o arranque manual) | O Qonecta+ usa-a para iniciar o Android Auto sem que o veja e para receber os toques do carro. Nas Definições do Android chama-se **«Qonecta+ tátil»**. | «Ativar» e ligue «Qonecta+ tátil». Veja o aviso abaixo. |
| «Sem acessibilidade?» (Sugestão, só se faltar a acessibilidade) | Pode ser o utilizador a iniciar o servidor do Android Auto e não a ativar. | «Arranque manual» (ver [Sem acessibilidade](#sem-acessibilidade-arranque-manual-do-servidor-do-android-auto)). |
| «Modo de programador do Android Auto» (Obrigatório com 17.4 ou superior) | O Android Auto só aceita um «ecrã de carro» dentro do telemóvel através do modo de programador. Ativa-se uma vez. | «Abrir AA» e siga o guia abaixo. «Verificar» confirma-o (precisa da acessibilidade ativada). |
| «Servidor do Android Auto» (Informação, só com o arranque manual) | O que se sabe **sem se ligar a ele** (uma ligação de teste bloqueá-lo-ia): «Em uso pelo Qonecta+», «Não atende» (as tentativas com o carro falham) ou, se não se sabe, como iniciá-lo. Nunca impede ligar: se não atender, o Qonecta+ avisa e volta a tentar. | «Abrir AA» (⋮ › «Parar servidor» se aparecer e ⋮ › «Iniciar servidor da unidade principal») ou «Modo automático». |
| «Notificações» (Recomendado) | Para ver o estado da ligação e os avisos. | «Permitir» (ou «Abrir» se as bloqueou). |
| «Sem restrições de bateria» (Recomendado) | Para que o Android não feche o Qonecta+ com o ecrã desligado nem bloqueie a ligação automática. | «Permitir» e aceite o aviso do Android. |
| «Samsung: aplicações nunca suspensas» (Sugestão, só Samsung) | A Samsung fecha aplicações em segundo plano por conta própria. A aplicação não consegue verificar isto. | «Abrir» e escolha «Sem restrições». Além disso: Definições › Bateria › Limites de utilização em segundo plano › Aplicações nunca suspensas › adicione o Qonecta+. |
| «Gestor de energia (…)» (Sugestão, outras marcas) | Xiaomi, Honor, Oppo e outras têm a sua própria poupança de bateria. | «Abrir» e permita o arranque automático ou a atividade em segundo plano. |
| «Hotspot do telemóvel» (Obrigatório com «Hotspot do telemóvel») | O hotspot tem de estar ativo. Se estiver bem, diz «Hotspot ativo (…)». | «Abrir» e ative-o. |
| «Banda de 5 GHz» (Sugestão) | A aplicação não consegue ler isto. Em 5 GHz funciona melhor, porque em 2,4 GHz o rádio é partilhado com o Bluetooth do carro. | «Abrir»: escolha 5 GHz e desative o desligar automático do hotspot. |
| «Dispositivos Wi-Fi próximos» ou «Localização» (Obrigatório com «Wi-Fi Direct») | Autorização para entrar na rede Wi-Fi Direct do carro («Localização» no Android 12 ou anterior). | «Permitir» (ou «Abrir» se a recusou). |
| «Wi-Fi ligado» (Obrigatório com «Wi-Fi Direct») | O Wi-Fi Direct precisa do Wi-Fi ligado, mesmo sem estar ligado a nenhuma rede. | «Abrir». |
| «Hotspot desligado» (Obrigatório com «Wi-Fi Direct») | O Wi-Fi Direct não funciona com o hotspot ativo. | «Abrir» e desligue-o. |
| «QDLink» (Recomendado) | A aplicação oficial QDLink está instalada no telemóvel. Se estiver aberta, ocupa a porta 18463 e o carro não encontra o Qonecta+. | «Info. da aplicação» › «Forçar paragem» antes de ligar. |
| «QDLink» ou «Porta 18463» a vermelho («Ocupada») | O QDLink (ou outra aplicação) está aberto neste momento. | «Forçar paragem». |
| «Bluetooth (dispositivos próximos)» (Obrigatório se ativar a ligação automática) | Para reconhecer o Bluetooth do carro e ligar sozinho. | «Permitir». |
| «Apresentar sobre outras aplicações» (Opcional) | Para abrir o Android Auto com o telemóvel em segundo plano. | «Permitir». |
| «Fotos, vídeos, música e localização» (Opcional, «Auto estendido») | Para a galeria, a sua música e os painéis de condução no carro. | «Permitir». |
| «Localização sempre» (Recomendado, «Auto estendido») | Para que os dados do carro continuem com o telemóvel bloqueado (ver [O que vê e como se usa](#o-que-vê-e-como-se-usa)). | «Abrir»: explica porquê e abre a página do Android; escolha «Permitir sempre» («Permitir o tempo todo» no Brasil). Se ainda não tiver a localização, pede-a antes. |

> [!IMPORTANT]
> **«Definição restrita» ao ativar a acessibilidade.** No Android 13 ou superior, às aplicações instaladas a partir de
> um APK o Android não deixa ativar a acessibilidade à primeira. Se ao ativar «Qonecta+ tátil» aparecer «Definição
> restrita»:
>
> 1. Toque no segundo botão da linha, «Info. da aplicação» (ou vá a Definições › Aplicações › Qonecta+).
> 2. Toque no menu ⋮ (canto superior direito) › **«Permitir definições restritas»** e confirme. Esta opção aparece
>    depois de ter tentado ativá-la uma vez.
> 3. Volte, toque em «Ativar» e ligue «Qonecta+ tátil».
>
> Se a linha disser «Ativada mas sem funcionar (o Android parou-a)», desative-a e volte a ativá-la.
>
> Prefere evitar tudo isto? Veja [Sem acessibilidade](#sem-acessibilidade-arranque-manual-do-servidor-do-android-auto).

**Como ativar o modo de programador do Android Auto** (o mesmo guia que a aplicação mostra):

1. Toque em «Abrir AA». Se não aparecer, toque primeiro em «Verificar».
2. Desloque-se até ao fim das definições do Android Auto.
3. Toque **10 vezes em «Versão»** e aceite o aviso.
4. Volte ao Qonecta+: a verificação é automática.

<!-- captura: definições do Android Auto com «Versão» no fim -->

Com a ligação «Hotspot do telemóvel», por baixo da lista aparece também «Como ligar o carro ao hotspot» (secção 4).

Toque em **«Concluir»**. Se faltar algo obrigatório, o aviso «Ainda falta» diz-lhe o quê: pode «Voltar» ou «Concluir
mesmo assim» e completar mais tarde.

> [!NOTE]
> Ao concluir o assistente, e sempre que abre o Qonecta+ já configurado, **a aplicação começa a ligar sozinha** (é como
> tocar em «Ligar») e aguarda o carro até 5 minutos (ou «Esperar pelo carro», se for mais). Com o Android Auto 17.4 ou
> superior verá por um momento a camada
> «A iniciar o Auto…»: não toque em nada. Se não estiver no carro, toque em «Desligar».

### Sem acessibilidade (arranque manual do servidor do Android Auto)

Se não quiser (ou não puder) ativar a acessibilidade, escolha **«Definições de imagem» › «Avançado ▾» › «Arranque do
servidor do Android Auto» › «Manual (sem acessibilidade)»**, ou toque em «Arranque manual» na linha «Sem
acessibilidade?» da «Verificação». Com «Auto» e «Auto estendido» o Qonecta+ deixa de a usar: a acessibilidade passa a
«Opcional» («Só para o modo automático») e aparece a linha «Servidor do Android Auto».

> [!IMPORTANT]
> **O servidor do Android Auto continua a atender enquanto estiver ligado, desde que as ligações se fechem de forma
> ordenada.** O Qonecta+ fecha sempre a sua assim (Desligar, fim da viagem, mudança de perfil de imagem), por isso
> **não é preciso reiniciá-lo entre viagens**. O que o bloqueia é uma ligação **cortada a meio** (algo que se liga e se
> vai embora sem dizer nada, ou uma sessão que cai de repente): a partir daí aceita ligações mas não responde a ninguém
> até o parar e voltar a iniciar. Por isso o Qonecta+ **não o verifica antes de ligar** (verificá-lo seria exatamente
> isso): diz-o a primeira tentativa real com o carro.

1. Inicie o servidor: «Abrir AA» › ⋮ (canto superior direito) › **«Iniciar servidor da unidade principal»**. Se essa
   opção não aparecer, ative primeiro o modo de programador (10 toques em «Versão»). Se o menu disser «Parar servidor
   da unidade principal», já está ligado: não é preciso mexer. Ao reiniciar o telemóvel (ou ao atualizar-se o Android
   Auto) pode desligar-se: aí é preciso voltar a iniciá-lo.
2. Toque em «Ligar» (ou deixe-o arrancar sozinho por Bluetooth ou por cabo). Quando o carro se liga, o Qonecta+ lança
   o Android Auto e espera que ele **responda** (6 s no máximo). Com o servidor ligado funciona também **com o telemóvel
   bloqueado**: sem desbloquear nem automatizar nada.
3. Se não responder (desligado, ou bloqueado por uma ligação cortada a meio), verá a notificação **«Inicie (ou
   reinicie) o servidor do Android Auto»** e a linha «Auto» (e o widget) dirá «À espera do servidor do Android Auto».
   Toque nela: Android Auto › ⋮ › «Parar servidor» (se aparecer) e ⋮ › «Iniciar servidor da unidade principal», e
   volte. O Qonecta+ volta a tentar sozinho a cada 5 s enquanto o carro estiver ligado; assim que o Android Auto
   responde, a notificação desaparece sozinha.
4. O resto, como com o automático: se o carro se for embora, 30 s de vídeo ativo e depois o Android Auto em pausa;
   quando acaba «Esperar pelo carro» (ou com «Desligar») o Qonecta+ fecha o Android Auto de forma ordenada. A única
   coisa que não faz é desligar o servidor (sem acessibilidade não consegue): **fica ligado, e a viagem seguinte volta a
   usá-lo sem o reiniciar**, também com o telemóvel bloqueado, enquanto continuar ligado.

O que muda, e porque é que o automático continua a ser o **recomendado**:

- É preciso iniciá-lo à mão quando estiver desligado (depois de reiniciar o telemóvel, por exemplo) e, se alguma vez
  ficar bloqueado, pará-lo e voltar a iniciá-lo.
- **Fica ligado** até o parar, e escuta em toda a rede: numa **Wi-Fi pública**, qualquer aparelho dessa rede poderia
  tentar ligar-se a ele (e, se se ligar e for embora sem mais, deixá-lo bloqueado). Pare-o quando não o for usar.
- O modo «App» (uma aplicação concreta no carro) continua a precisar da acessibilidade para os toques.

> [!TIP]
> **Instalar com o Obtainium costuma evitar o passo das «definições restritas».** O Obtainium instala com o
> instalador por sessões do Android e, no Android 13 e 14, a acessibilidade costuma poder ativar-se à primeira. No
> Android 15 ou superior não é garantido.

### Versões do Android Auto

Desde a 17.4, o Qonecta+ arranca o Android Auto através do «servidor da unidade principal» de programador, e cada
versão nova do Android Auto pode mudá-lo (os textos do menu ⋮ ou a forma como atende a ligação). Com que versões foi
testado:

| Android Auto | Estado |
|---|---|
| 17.7.x | **Testada** com o Qonecta+ (outubro de 2026) |
| 17.9.x | **Testada** com o Qonecta+ (outubro de 2026): dezenas de viagens por Wi-Fi Direct e por cabo sem problemas |
| 18.0.x | **Testada** com o Qonecta+ (novembro de 2026): 20 sessões por Wi-Fi Direct sem problemas |
| 17.8, 18 e posteriores | **Ainda não testadas.** Outros projetos (Open Headunit) relatam que com a 17.8 a ligação corta-se ao fim de 1-2 s |

A «Verificação» mostra-o na linha «Android Auto 17.x» (testada / ainda não testada), e o registo anota-o ao arrancar
(`androidAuto=…`) e em cada sessão (coluna `aa_version` de `sessions.csv`).

**Recomendado: desative a atualização automática do Android Auto.** Play Store › procure «Android Auto» › ⋮ (em cima à
direita) › desmarque «Ativar atualização automática». Assim uma versão nova não deixa o carro sem imagem de um dia para o
outro; atualize à mão quando tiver sido testada.

Se uma versão nova deixar de funcionar:

1. **«O Qonecta+ não encontra o botão do servidor»**: o Android Auto mudou o menu. Toque em «Abrir AA» e inicie-o à mão
   (⋮ › «Iniciar servidor da unidade principal», ou como se chamar agora), ou toque em «Arranque manual» para não
   depender da acessibilidade (ver [Sem acessibilidade](#sem-acessibilidade-arranque-manual-do-servidor-do-android-auto)).
2. **«O Android Auto liga-se e corta ao fim de poucos segundos»** (dois cortes seguidos em menos de 10 s): limpe a cache
   do Android Auto (Definições › Aplicações › Android Auto › Armazenamento › **Limpar cache**; não é preciso limpar os
   dados) e pare e inicie o servidor (⋮). O Qonecta+ tenta de novo sozinho, no máximo a cada 10 s.
3. Se continuar, **exporte o registo** (secção 8) e envie-o: leva a versão do Android Auto e, uma vez, o que o Qonecta+
   viu no menu (os textos do menu, sem dados pessoais), que é o que faz falta para o adaptar.

> [!WARNING]
> **Voltar a uma versão anterior do Android Auto não é «Desinstalar atualizações».** Em muitos telemóveis a cópia de
> fábrica do Android Auto é só um esqueleto (1.x) que não serve para o Qonecta+: é preciso instalar à mão o APK da
> versão testada (17.9.x ou 17.7.x) que corresponda ao seu telemóvel (arquitetura e versão do Android) e depois desativar a
> atualização automática, ou a Play Store volta a atualizá-lo.

---

## 4. Utilização no carro

### O ecrã principal

<!-- captura: ecrã principal do Qonecta+ -->

- No topo, o modo e a ligação (por exemplo «Auto estendido · Hotspot do telemóvel») com o botão «Alterar», e o menu ⚙.
- O interruptor «Ligar ao detetar o Bluetooth do carro».
- O cartão «Estado». No topo, o painel «Em direto»: dois números grandes, os **fps** (imagens por segundo) e os
  **Mbps** (Mbit/s) do vídeo que chega ao carro, cada um com uma barra que enche conforme o que o seu perfil de imagem
  dá (com «Carro», 30 fps). O ponto de «Em direto» pisca enquanto chega vídeo; sem vídeo, os números mostram «—». Por
  baixo, uma linha para cada parte da ligação:

| Linha | O que lhe diz |
|---|---|
| «Carro» | «Desligado», «A procurar…», «Encontrado, a ligar…», «Ligado» (com o tamanho do ecrã do carro) ou «A voltar a ligar… (Android Auto em espera)». |
| «Rede» | «Hotspot ativo (…)», «Hotspot desligado: ative-o», «Wi-Fi Direct: a procurar o carro» ou «Wi-Fi Direct: no grupo do carro (…)». Se o hotspot estiver desligado, tocar na linha abre as definições dele. |
| «Imagem» | O vídeo que está a ser enviado ao carro. |
| «Auto» | O estado do Android Auto e, se não arrancar, porquê (por exemplo «Não arranca: desbloqueie o telemóvel»). |
| «Requisitos» | «Tudo pronto» ou «Faltam N coisas». Tocar abre a «Verificação». |

- Um texto de ajuda e o botão grande «Ligar» / «Desligar».

### Passo a passo com «Hotspot do telemóvel» (recomendado com «Auto»)

1. **Ative o hotspot do telemóvel**, de preferência em 5 GHz e sem desativação automática.
2. **Só da primeira vez:** no carro, vá a Definições › Wi-Fi e escolha o hotspot do seu telemóvel. Depois o carro
   liga-se sozinho.
3. **Abra a aplicação de espelhamento** no ecrã do carro.
4. **Abra o Qonecta+** com o telemóvel desbloqueado. Começa a ligar sozinho; se o tinha aberto e desligado, toque em
   «Ligar». Com o Android Auto 17.4 ou superior verá por um momento «A iniciar o Auto…».
5. A linha «Carro» passa a «Encontrado, a ligar…» e depois a «Ligado». **O Android Auto aparece no ecrã do carro.**
6. **Bloqueie o telemóvel** e deixe-o num sítio fresco. A imagem continua a chegar ao carro com o ecrã desligado.

> [!CAUTION]
> Com o hotspot ativo, **o carro pode usar os seus dados móveis.**

**Com «Wi-Fi Direct»:** mantenha o hotspot desligado e o Wi-Fi ligado, abra a aplicação de espelhamento no carro e
depois o Qonecta+. A linha «Rede» passa de «Wi-Fi Direct: a procurar o carro» a «Wi-Fi Direct: no grupo do carro (…)».

> [!IMPORTANT]
> Se o QDLink estiver instalado no telemóvel, **force a paragem dele antes de ligar**. Se estiver aberto, ocupa a porta
> de que o Qonecta+ precisa e o carro não o encontra.

### Ligação por cabo USB

> **Testado no C10 (2026-10-06): 5 minutos a 40 fps sem cortes**, e o telemóvel carrega. Se o carro não responder em poucos segundos, **desligue e volte a ligar o cabo**: o carro só fala nos primeiros segundos depois de ligar o cabo.

Tal como a aplicação original do carro, o Qonecta+ pode levar a imagem **por cabo** em vez de por Wi-Fi: o carro põe o
telemóvel em «modo acessório» e a sessão de sempre passa pelo cabo. O C10 fá-lo (a aplicação original diz que só
alguns modelos), e depois de muitas viagens é a ligação recomendada para «Auto estendido».

1. Use um **cabo de dados** (não um só de carregamento) e ligue-o à **porta USB de dados** do carro (a da música ou do
   Android Auto/CarPlay, não uma só de carregamento).
2. Abra a aplicação de espelhamento no ecrã do carro.
3. Se o carro puser o telemóvel em modo acessório, o Android abre o Qonecta+ sozinho. Se o **QDLink** também estiver
   instalado, o Android pode perguntar **que aplicação abre «QDriveLink»**: escolha o **Qonecta+** e **«Sempre»** (ou
   desinstale o QDLink).
4. A linha «Rede» diz «Cabo USB: Neusoft QDriveLink 1» e o carro liga-se como sempre.

- **Não é preciso o hotspot.** Com o cabo ligado, **o cabo tem prioridade**: mesmo que a ligação escolhida seja outra,
  o Qonecta+ põe o Wi-Fi em pausa e, ao retirar o cabo, volta a ele. Para usar só o cabo, escolha «Cabo USB» em
  «Alterar».
- Retirar o cabo é como se o carro se fosse embora (vídeo ativo 30 s e depois o Android Auto em pausa); ao voltar a
  ligá-lo, retoma de imediato.
- **Se a porta USB do carro bloquear a meio da viagem** (deixa de ler e não recupera), o Qonecta+ continua sozinho por
  **Wi-Fi Direct** até ao fim da viagem, com o aviso «O cabo falhou: continuo por Wi-Fi Direct» no telemóvel e no carro
  (no ecrã dele com «Auto estendido», por voz com «Auto»); a viagem seguinte volta ao cabo, e para voltar antes escolha
  «Cabo USB» no widget ou em «Alterar». Só com o Bluetooth do carro ligado; desativa-se em ⚙ › Definições › «Ligação» ›
  «Passar para Wi-Fi Direct se o cabo falhar».
- **Se o cabo não funcionar com o seu carro** (duas viagens seguidas acabam em Wi-Fi Direct sem uma única sessão de mais de um minuto), as viagens seguintes começam logo por **Wi-Fi Direct**, com o aviso «O cabo não funciona com este carro: o Qonecta+ usa Wi-Fi Direct» uma só vez; a ligação escolhida não muda, e o cabo volta a ser experimentado se o escolher em «Alterar» ou no widget, ao fim de 7 dias ou ao atualizar a app.

**Se não funcionar**, exporte o registo ([secção 8](#8-exportar-o-registo-para-pedir-ajuda)) logo a seguir a ligar o
cabo e envie-no-lo, com a hora. Procuramos as linhas **`HQL/USB`**: o que diz o Android do cabo (`USB_STATE`), se o
carro pôs o telemóvel em modo acessório e com que nome (fabricante, modelo e versão). Com isso saberemos se o C10 o
admite.

### O que vê e como se usa

- **«Auto»:** Android Auto em ecrã inteiro.
- **«Auto estendido»:** um painel à esquerda, do lado do condutor, com «Auto», «Carro» (separadores Rota, Condução,
  Viagens, Instrumentos, Eficiência e Estado), «Fotos», «Vídeos», «Web», «TV», «Rádio», «Jogos» e «Definições». Com o Android
  Auto no ecrã, o painel recolhe-se sozinho ao fim de alguns segundos (também em Fotos, TV, Jogos…); toque na margem esquerda para que volte. Fotos,
  vídeos, web, TV e jogos são **só para quando o carro está parado**.
- **Ecrã dividido («Auto estendido»):** em «Carro», «Guia», «Web», «Vídeos» e «TV», o botão «Dividir ecrã» do painel põe o
  Android Auto à esquerda, junto ao painel, e esse ecrã à direita. O botão ⇄, por baixo, troca os lados (esse ecrã
  junto ao painel e o Android Auto à direita) sem interromper o Android Auto, e fica guardado. Com «Carro» tem os instrumentos (consumo, bateria,
  autonomia, próxima paragem) junto ao Android Auto, e serve em andamento, sem aviso. O Android Auto fica com um pouco mais de metade, o suficiente para o
  Google Maps se poder mover e pesquisar. Cada lado responde aos seus toques. «Ecrã inteiro» deixa-o sozinho outra vez.
  Dura enquanto estiver ligado ao carro. Da primeira vez em cada ligação aparece um aviso que é preciso aceitar:
  recomenda-se usar com o carro parado, e a utilização é da sua responsabilidade. No T03 não existe: o ecrã é
  demasiado estreito para o dividir.
- **Teclado do carro** (Web, pesquisa de destino, nomes): números em cima e, em baixo, «#+=» com todos os símbolos
  (pode escrever qualquer palavra-passe) e «äé» com acentos e tremas (ä ö ü ß, á é í ó ú, ç, ã…; depois de um volta
  sozinho às letras). ⇧ põe em maiúscula a letra seguinte; com dois toques seguidos fica fixo (⇪). Mantendo ⌫ premido
  continua a apagar. Por cima das teclas vê o que escreve, também nos campos das páginas web; numa palavra-passe,
  pontos e, por um momento, a última letra.
- **Secção «Carro»** (estimado com os sensores do telemóvel e serviços abertos; com a conta Leapmotor, também com dados
  reais do carro: ver [Dados reais do carro](#dados-reais-do-carro-conta-leapmotor)):
  - «Rota»: destino, chegada, energia e consumo previstos; o perfil de elevação colorido pela inclinação (a verde as
    descidas, onde se recupera energia), o vento por troços, os carregadores e a bateria prevista; a bateria à chegada
    num anel (indique a sua % com «−5»/«+5»), o tempo no destino e os carregadores ao longo da rota («Ir» abre a
    navegação do Google Maps).
    - **Procurar destino:** procura enquanto escreve (ao parar um momento, a partir de 3 letras), com a pesquisa de
      moradas do Android (a da Google) e o Photon (OpenStreetMap) ao mesmo tempo: moradas com número e locais («bomba de
      gasolina», «centro comercial»), cada um com os km a que está. Cada tecla acende ao tocar e o que escreve também
      aparece por cima do teclado. Com a caixa vazia aparecem os **destinos recentes**. «Falar» procura o que disser (o
      reconhecimento de voz do telemóvel; precisa da autorização do microfone).
    - **De onde vem a previsão:** sob os cartões, quanto sobem e descem os km que faltam e quanto custam essas subidas
      («Falta subir 90 m e descer 20 m: +0,5 kWh»). Com a conta Leapmotor, a linha tracejada sobre as barras é **a média
      do seu carro** (do histórico dele: ver [Dados reais do carro](#dados-reais-do-carro-conta-leapmotor)) e a previsão
      ajusta-se ao seu consumo real; ao chegar aparece «previsto … · real …».
    - **Filtrar carregadores:** «Filtrar» tem três separadores. Em **«Carregadores»**, a potência mínima (qualquer, 22,
      50, 100, 150, 200 ou 300 kW), a tensão e as **redes**: em cima as que há na sua rota, com quantos carregadores tem
      cada uma, e em baixo as do seu país de A a Z (mais as que existem em quase toda a Europa: Tesla, Ionity, Shell,
      Lidl); «Ver redes de outros países» mostra o resto. Sem nenhuma marcada contam todas. **«Plano de carregamento»**
      tem com quanto chegar, até quanto carregar, carregar no destino, a comida, a voz e o navegador, e **«Favoritos e
      vetados»**, os carregadores que marcou. Fica guardado, e os raios do perfil também o seguem.
    - **De onde vêm os carregadores:** em Espanha, do **registo oficial** de pontos de carregamento (Ministério para a
      Transição Ecológica, publicado pela DGT em nap.dgt.es): a potência e a **tensão** de cada um. É descarregado no
      telemóvel uma vez por semana (cerca de 3 MB). O que falta no registo (há operadores que não registaram todos os
      seus pontos) completa-se com o OpenStreetMap, sem repetir os que já lá estão; fora de Espanha, tudo vem do
      OpenStreetMap, onde a potência ou a rede podem faltar. **Na Alemanha**, os rápidos vêm do registo oficial da Bundesnetzagentur (Ladesäulenregister), com a potência e as fichas (sem tensão: usa-se a típica de cada rede). Ocupa uns 55 MB, por isso só se descarrega com Wi-Fi, uma vez por mês e só nos telemóveis que planearam alguma rota pela Alemanha; entretanto, OpenStreetMap. **Na Suíça**, vêm do Serviço Federal de Energia (ich-tanke-strom.ch), com a potência e **quantos pontos estão livres em direto**: «Livres agora: 3 de 4» a verde, «todos ocupados» a âmbar ou «fora de serviço» a vermelho, na lista, em «Perto de mim» e nas paragens do plano; o plano não usa um local com todos os pontos fora de serviço. Pesa pouco (~1 MB): descarrega-se uma vez por semana quando uma rota passa pela Suíça ou procura carregadores lá, e o estado consulta-se a cada 3 minutos entretanto. A app escolhe o registo pelo sítio por onde passa a rota, não pelo idioma do telemóvel. **«Carregadores ao longo da rota»** abre a lista com o
      distintivo de cada rede, o km, a potência, a tensão («350 kW · 920 V») e as fichas.
    - **Carregadores perto de si:** «Perto de mim» (ao lado de «Filtrar») procura os carregadores a 5, 10, 25 ou 50 km
      de onde está, sem rota, do mais perto ao mais longe: escolhe a rede («os Wenea perto de mim») e a potência mínima,
      e vê a que distância estão, a potência, a tensão, as fichas e os pontos, com «Ir».
    - **Navegar com o Google Maps ou o Waze:** em «Filtrar» › «Plano de carregamento» › «Navegar com» (se o Waze estiver
      instalado). O botão de guiar e os «Ir» abrem o escolhido. O Waze não admite paragens intermédias: «Ir com as
      paragens» leva-o à seguinte.
    - **Plano de carregamento (grátis, como o ABRP):** se não chega com a margem, a Rota diz **onde parar e até quanto
      carregar** entre os carregadores do filtro: o melhor carregador rápido do último troço a que chega e só o que faz
      falta (o C10 carrega mais devagar acima dos 50 %: melhor duas paragens curtas do que uma longa até aos 100 %).
      Cada paragem mostra o km, com quanto chega, até quanto carregar e os minutos; a linha da bateria sobe em cada
      paragem. «Ir com as paragens» abre o Google Maps com elas (até 3). Em «Filtrar» › «Plano de carregamento» escolhe
      com quanto chegar (10-30 %) e até quanto carregar no máximo (70-100 %); se com um pouco mais do máximo chega ao
      destino, carrega isso em vez de fazer outra paragem a poucos km do fim. Num REEV não há plano: o gerador põe o que
      faltar.
    - **Trocar uma paragem:** cada paragem do plano tem «Trocar»: aparecem os outros carregadores desse troço a que
      chega, com quanto chega e quanto muda o tempo parado («+5 min parado», «paragens: 1 → 2»). «Usar esta» fixa-a
      **para esta viagem** (📌) e o plano refaz-se a partir dela; se o consumo mudar e já não chegar, escolhe outro e
      avisa. «Retirar a minha escolha» volta à do plano. Ao mudar de destino esquece-se; para preferir sempre um
      carregador, marque-o com ★.
    - **Adicionar uma paragem de carregamento:** por baixo das paragens, **«Adicionar paragem de carregamento»**: escolhe
      um carregador que conhece (por exemplo, para comer enquanto carrega) mesmo que o plano não precise dele. Procura-o
      por nome, rede ou local («Procurar o local perto da rota» mostra o que fica a menos de 8 km da rota) ou escolhe-o
      da lista de todos os carregadores ao longo da rota, com km, potência, distância à rota e com quanto chega. O plano
      carrega aí (📌 «Adicionada por si», com quanto chega e até quanto carrega) e refaz as paragens de antes e de depois.
      Se não chegar lá nem com uma paragem antes, o plano di-lo («… está fora de alcance») e deixa-a de fora. «Remover»
      desfaz. Viaja com **«Usar na próxima viagem»** para o carro e esquece-se ao mudar de destino.
    - **800 V (C10 de 81,9 kWh):** a bateria grande é de 800 V e nos carregadores de 400–500 V carrega, mas a metade
      da potência. O plano para nos de 800 V (ou de 150 kW ou mais, que quase sempre o são mesmo que o registo não o
      diga) e deixa os de 400–500 V de reserva: a lista marca-os a âmbar («470 V: o seu carro de 800 V carrega aqui a
      metade da potência») e o plano diz quantos há pelo caminho. Os Supercharger da Tesla em Espanha são de
      400–500 V.
    - **Preço ad hoc (Alemanha):** aí cada carregador mostra quanto custa pagar no momento sem contrato («0,59 €/kWh
      ad hoc», com o que se cobre à parte: «+0,24 €/min a partir do minuto 30», «+0,50 € por carregamento») e cada
      paragem do plano, quanto custaria («≈ 24 € nesta paragem»). É o preço que cada operador tem de publicar por lei
      (dados AFIR da Mobilithek, reunidos pelo Ladekönig), atualizado uma vez por dia e com as suas faixas horárias.
      Em «Filtrar» › «Carregadores» › «Preço ad hoc máximo» define um limite (0,50, 0,60 ou 0,70 €/kWh): o plano não
      para nos mais caros; os que não publicam o preço seguem a opção de incluir ou não os sem dados. Só se pedem as
      zonas da rota ou da pesquisa na Alemanha (poucos KB cada uma).
    - **Carregamento em direto:** com a conta Leapmotor, ao ligar a ficha aparece por cima da rota um bloco com os kW, a
      % e o objetivo («54 % → 64 %»), a hora a que estará pronto e com quanto chega à próxima paragem ou ao destino; se
      carregar um pouco mais lhe poupa a próxima paragem, diz-lho («Até 85 % poupa a paragem em Lleida: +7 min aqui, −23
      min lá»). A curva compara o que está a dar (linha contínua) com o que o seu carro devia aceitar nesse carregador
      (tracejada) e avisa se carrega muito mais devagar do que o esperado. Ao chegar ao objetivo: **«Já pode seguir»**
      com som no telemóvel e, se estiver no carro, voz e um cartão verde. O telemóvel continua a vigiar **mesmo que o
      ecrã do carro se apague** (vai tomar um café), também o carregamento lento em casa (uma leitura a cada 5 min): uma
      notificação fixa com a %, a hora e uma barra até ao objetivo (sem plano, 80 % em carregamento rápido e 100 % no
      lento), que desaparece sozinha ao desligar. No Android 16 é um **Live Update**: no topo, e, consoante o telemóvel,
      com a % na barra de estado ou na Now Bar da Samsung. No telemóvel, **Viagens** mostra em cima «A carregar agora»:
      a %, os kW, a que horas chega ao objetivo e aos 100 %, o carregado, o que custa e a curva. Cada carregamento fica
      guardado no telemóvel (kW reais, % e minutos) para ir conhecendo a curva real do carro.
    - **O plano refaz-se sozinho durante a viagem:** com a conta Leapmotor compara o que a bateria desce de verdade com
      o previsto para esses km e ajusta o resto («Ajustado ao consumo desta viagem: +12 %»). As paragens escolhidas
      mantêm-se enquanto lá chegar com margem; se estiver a ficar sem bateria (ou sobrar), o plano muda e **avisa**: um
      cartão âmbar no painel do carro (também por cima do Android Auto) com «Ir» (Google Maps com as paragens novas) e
      «Rota», o botão «Carro» em âmbar e **um aviso por voz** («Plano de carregamento alterado. Está a gastar mais 12 %
      do que o previsto. Nova paragem: …»). A voz desliga-se em «Filtrar» › «Plano de carregamento» › «Avisar por voz se
      o plano mudar». Enquanto carrega não avisa (foi decisão sua).
  - «Condução»: a próxima manobra em grande, com uma barra que se esvazia até à viragem, as faixas e a manobra seguinte;
    a velocidade com o sinal do limite, o rumo, a altitude, a inclinação e o sol até ao pôr do sol.
  - «Viagens»: a viagem em curso e as guardadas, com o percurso, consumo, desnível e custo; os km dos últimos 14 dias e
    os recordes. **Toque numa viagem** para a abrir em grande: o percurso num mapa (OpenStreetMap), a partida, a chegada
    e **as paragens** (2 minutos ou mais no mesmo sítio, com a duração, a hora e o km), e os seus valores. As paragens
    conhecem-se nas viagens a partir da 0.2.7. **O fantasma:** se repetir um caminho (mesma partida, mesmo percurso),
    «Em curso» diz-lhe em direto quanto vai à frente ou atrás do seu melhor tempo até onde está («Fantasma: 1:20 atrás
    do seu melhor tempo»), e a viagem mais rápida de cada caminho repetido leva «Recorde da rota».
  - «Instrumentos»: velocímetro com **o sinal do limite em grande** por baixo do número (com um anel âmbar se for acima
    e vermelho se passar dos 10 %) e a máxima, forças G com o rasto dos últimos segundos e os picos, inclinação e uma
    nota de suavidade (0-100) pelos solavancos ao acelerar, travar e virar. Por baixo dos km/h, o **cronómetro 0-50 e 0-100 km/h**: arranca sozinho quando sai de parado e, com o GPS do telemóvel, acerta a uma ou duas décimas.
  - **O limite de velocidade** (Condução e Instrumentos) vem do OpenStreetMap: o da via no seu sentido ou o da sua zona
    («DE:urban», «AT:rural»…). Onde falta, assume-se o limite geral do país para o tipo de via (Espanha, Portugal,
    Alemanha, Áustria, Suíça, Itália, França, Países Baixos, Bélgica e Luxemburgo), com «estimado». Na Autobahn sem
    limite aparece o sinal de fim de limitação, sem cores; com painéis variáveis, nenhum. As estradas das suas viagens
    ficam guardadas no telemóvel (60 dias): nas habituais, o limite aparece mesmo com os servidores do OpenStreetMap
    sobrecarregados. Se não se souber, não aparece nenhum sinal (melhor do que um errado).
  - «Eficiência»: a potência dos últimos 2 minutos (a verde o que se recupera), o consumo agora, da viagem e médio, para
    onde vai a energia, o custo da viagem, o CO₂ que não saiu por um tubo de escape e uma dica.
  - «Estado» (com a conta Leapmotor): a bateria, a autonomia, a carga, as pressões, as portas e o conta-quilómetros
    reais do carro, com a idade do dado; as pressões, sobre **um C10 em 3D que roda com o dedo** (as portas e a mala
    abertas aparecem abertas, a âmbar). Sem conta, explica como a configurar.
  - **Com o telemóvel bloqueado: «Localização sempre».** Rota, Condução, Viagens, Instrumentos e Eficiência usam o GPS
    do telemóvel. Se a localização do Qonecta+ for só «Permitir durante a utilização da app», o Android só lhe dá o
    GPS com o Qonecta+ à vista ou se a ligação passou a primeiro plano com o Qonecta+ à frente. Quando arranca sem ele
    (a ligação automática por Bluetooth, o widget, o arranque do Android Auto…), ao bloquear o telemóvel o ecrã do
    carro continua e os sensores de movimento também, mas a velocidade, a rota, a viagem e o consumo param até
    desbloquear. O Qonecta+ recupera-o sozinho assim que o vê com o telemóvel desbloqueado, mas para não depender disso
    a «Verificação» recomenda no «Auto estendido» **«Localização sempre»**: «Abrir» › «Permitir sempre» (ou Definições ›
    Apps › Qonecta+ › Autorizações › Localização). No «Auto» não é preciso. O Qonecta+ só usa o GPS com a ligação em
    curso ou os ecrãs «Carro» abertos.
  - **Sem GPS, sem números congelados.** Com mais de 5 s sem posições, a velocidade mostra «—» e os painéis dizem «GPS
    em pausa · telemóvel bloqueado (ative a localização «sempre»)» (ou «sem GPS», por exemplo num túnel). Quando volta,
    o troço sem posições soma-se à viagem em linha reta, à sua velocidade média, em vez de contar como se o carro
    tivesse estado parado.
- **Ecrã tátil:** funciona como no Android Auto, com **multitoque** até 3 dedos (por exemplo, juntar os dedos para fazer
  zoom no mapa).
- **Botões do volante:** reproduzir/pausa, seguinte e anterior funcionam através do **Bluetooth do carro**, sem
  emparelhar mais nada.
- **Som:** a música e as indicações saem do telemóvel pelo **Bluetooth do carro**, por isso o telemóvel tem de estar
  ligado a ele como de costume. As chamadas vão pelo mãos-livres do carro.

### Cortes e religação automática

- Se a ligação ao carro cair por um momento, a linha «Carro» diz «A voltar a ligar… (Android Auto em espera)» e a
  imagem volta sozinha, normalmente em menos de um segundo, **sem reiniciar o Android Auto** (com o motor QDAuto, o
  predefinido).
- Se o carro **desaparecer durante mais tempo** (por exemplo, porque o desliga numa paragem curta), ao fim de 30
  segundos o Qonecta+ deixa de enviar imagem e põe o **Android Auto em pausa**, mas **continua à escuta do carro**
  durante «Esperar pelo carro» (**5 minutos** por predefinição; muda-se em «Definições de imagem» › «Avançado»). A
  notificação diz «A aguardar o carro · Android Auto em pausa». Se o carro voltar nesse tempo, a imagem regressa **de
  imediato**, sem desbloquear o telemóvel nem tocar em nada.
- Passado «Esperar pelo carro», o Qonecta+ fecha o Android Auto e a ligação. **O servidor do Android Auto fica ligado
  para a próxima viagem**: assim o Android Auto arranca mesmo com o telemóvel bloqueado. Desliga-se sozinho se o
  telemóvel se ligar a uma Wi-Fi sem palavra-passe (cafés, áreas de serviço…), ou ao fechar se já estiver numa; muda-se
  em Definições › «Ligação» › «Servidor do Android Auto ligado entre viagens». Com o arranque manual do servidor fica
  sempre ligado ([Sem acessibilidade](#sem-acessibilidade-arranque-manual-do-servidor-do-android-auto)). Para voltar a
  usar o Qonecta+, toque em «Ligar», ou deixe isso à ligação automática por Bluetooth.
- Se tocar em «Ligar» e em **5 minutos** (ou «Esperar pelo carro», se for mais) não aparecer nenhum carro, o Qonecta+
  para sozinho. Enquanto o carro se continuar a anunciar, mesmo sem chegar a ligar, a espera recomeça.

### O vídeo adapta-se à ligação

A rádio entre o telemóvel e o carro nem sempre leva os 5 Mbit/s que o C10 pede: com o carro longe do telemóvel, em
2,4 GHz ou com interferências, a imagem ia aos saltos e com atraso. Agora, com os perfis «Carro», «Automático», «Médio»
e «Muito baixo» (os que recodificam no telemóvel):

- O Qonecta+ mede a ligação dez vezes por segundo (dados à espera de envio e tempo de ida e volta) e, se entupir a
  sério (meio segundo seguido com dados acumulados ou com o tempo de ida e volta disparado), **baixa a taxa de bits**
  (×0,75 de cada vez, nunca abaixo de metade do que o carro pede: 2,5 Mbit/s no C10); se mesmo assim continuar
  entupida, desce para **24 fps**. Quando a ligação leva 3 segundos limpa, volta depressa (primeiro os fps, depois
  +25 % de taxa de bits a cada 3 s): do mínimo ao que o carro pede em cerca de 12 s. As retransmissões soltas do Wi-Fi
  não contam (são normais).
- O que não cabe na ligação é descartado no telemóvel antes de acumular atraso (no máximo ~150 ms em fila).
- Se o carro deixar de ler por um momento mas continuar a falar (heartbeats, toques), a sessão aguenta até **20 s**
  antes de a dar por perdida (antes, 10 s), deitando fora o vídeo velho e mandando uma imagem fresca assim que puder.

No registo (secção 8) vê-se como `enlace: congestión (outq 96 KB 300 ms, retrans +21) → bitrate 3.6 Mbit/s`,
`enlace: enlace limpio 5 s → bitrate 4.1 Mbit/s`, e no resumo de cada sessão `enlace: bitrate mín. 2.5 Mbit/s ·
congestiones 4`.

### No fim da viagem

- Desligue o carro (o Qonecta+ fecha-se sozinho quando termina «Esperar pelo carro», 5 minutos por predefinição) ou
  toque em «Desligar» para o fechar já. Sem mexer no telemóvel: no carro, Definições › Ligação › «Desligar» (pede um
  segundo toque), ou o botão das definições rápidas, que funciona com o telemóvel bloqueado. Se só tirar o cabo, a
  viagem fica guardada na mesma; a app fecha-se quando termina «Esperar pelo carro».
- Se o telemóvel estava bloqueado quando se fechou, verá a notificação «Auto em espera até desbloquear o telemóvel
  (depois fecha-se sozinho)». **Desbloqueie o telemóvel uma vez** para que feche de vez: verá durante uns segundos «A
  fechar o Auto…» (secção 9). Se voltar ao carro antes de o desbloquear e usar a ligação automática por Bluetooth, o
  Android Auto regressa de imediato, sem passar por «A fechar o Auto…». Com o arranque manual não é preciso: o Android
  Auto fecha-se logo e o servidor dele continua ligado.
- «A fechar o Auto…» e «A iniciar o Auto…» duram uns segundos. Se algo os prender, desaparecem sozinhos ao fim de
  15 s; se o servidor do Android Auto puder ter ficado ligado, verá «O servidor do Android Auto continua ligado · Toque
  para o desligar»: toque nela com o telemóvel desbloqueado.
- Desligue o hotspot se não precisar dele.

### Diário da viagem

No separador «Viagens» do telemóvel › «Percursos», abra uma viagem e toque em **«Postal da viagem»**: uma imagem
com a data, os km e o tempo, o percurso com as paragens, o consumo, o custo, o desnível, até três fotos que tirou
com o telemóvel durante a viagem e os sítios que a Guia da estrada lhe contou. Primeiro vê-a; «Sem fotos» tira-as e
«Partilhar» envia-a para onde quiser. Não sai do telemóvel se não a partilhar. Depois de uma viagem de 50 km ou
mais, um aviso discreto oferece-a.

### Relatório do mês

O seu mês em números, no separador «Viagens» do telemóvel › «Ver o relatório». Com ‹ e › passa de um mês para outro.

- **Em cima:** «O seu outubro com o C10» com os km, o consumo médio (kWh/100 km), a energia e o que gastou. Cada número
  mostra a variação face ao mês anterior: a verde se melhora, a âmbar se piora.
- **O que poupa** face a um carro a gasolina, com o consumo e o preço da gasolina das definições da viagem.
- **Carregamentos:** quantos, os kWh em casa e rápidos, o mais rápido e quanto custaram (guardados pelo carregamento em direto).
- **Com o carro parado:** o que a bateria perdeu no mês.
- **Destaques:** a viagem mais eficiente, a mais longa e o dia com mais km.
- **«Partilhar»:** uma imagem só com os números, sem locais nem percursos.
- **No dia 1** (até ao dia 7) chega um aviso com o mês que acabou de terminar.

As viagens são as do carro (conta Leapmotor) se o seu histórico cobrir o mês inteiro; se não, as que a app gravou. A
nuvem só guarda 35 dias, por isso cada mês fica guardado em resumo no telemóvel. O primeiro mês aparece sem comparação.

### Planear a rota no telemóvel (separador «Rota»)

O quinto separador da app do telemóvel, **«Rota»**, faz em casa o que o separador Rota do carro faz: planeia a viagem e
os carregamentos antes de entrar no carro.

- **Para onde:** escreva a morada com o teclado do telemóvel e toque em Procurar (ou toque em Casa, Trabalho, um local
  guardado ou um recente). Pode juntar até 3 **paragens intermédias** e marcar **ida e volta**.
- **Partida:** de onde está o telemóvel ou de Casa; a **bateria à partida** é a da nuvem da Leapmotor com a sua idade
  («Nuvem da Leapmotor, há 2 h: 74 %»), e com um toque escolhe 80, 90 ou 100 % ou outro valor (sem conta, a que indicou
  no carro). A **hora**: «Agora», «Hoje às…» ou «Amanhã às…»: o tempo e o vento de cada troço são os dessa hora.
- **«Calcular rota»:** os km, as horas a conduzir e a carregar, com quanto chega, o conselho de velocidade, cada paragem
  de carregamento (km, com quanto chega, até quanto carregar, minutos e o custo quando se sabe) com **«Trocar»**, como no
  carro, e o mapa. Sem o carro não há trânsito: os tempos são ajustados com o Google Maps à partida.
- **«Ir com as paragens»** abre já o Google Maps. **«Usar na próxima viagem»** guarda-a (só uma, 48 h): ao ligar no
  «Auto estendido», o carro pergunta **«Usar a rota que planeou?»**; com «Sim» recalcula-a com a bateria real e os
  tempos do Google, abre o Maps com as paragens e diz-lhe se o plano mudou («Ontem: 1 paragem de carregamento; hoje:
  2»); com «Não» é descartada. No «Auto», ao ligar não se abre nada sozinho: aparece uma notificação no telemóvel (o
  Android Auto também a mostra) com **«Usar a rota que planeou?»**, o destino e as paragens de carregamento; **«Ir com
  as paragens»** abre o Google Maps com as paragens tal como saíram no telemóvel e **«Não»** descarta-a. Se não
  responder, desaparece sozinha ao desligar do carro ou quando a rota caduca.

### Guia da estrada («Auto estendido»)

Conta-lhe o que vale a pena perto da estrada: castelos, catedrais, vilas com história, albufeiras, serras… Vem da
Wikipédia, no idioma da aplicação.

- **Como se liga:** vem desligado. No carro, «Definições» › «Botões do painel lateral» › «Guia» (Sim). A partir daí,
  «Guia» aparece no painel.
- **O que vê:** um cartão com a foto, o nome, a que distância e de que lado fica («2,8 km · à direita») e um resumo;
  por baixo, o que vem mais à frente. «Contar» lê-o em voz alta e «Levar-me lá» abre a navegação até lá. Ao tocar num
  local da lista, passa para o cartão.
- **Voz:** com «Voz» ligado (em cima, à direita), conta só os locais mais destacados a menos de 5 km à frente, cada um
  uma vez e no máximo um a cada 4 minutos. Nunca fala por cima de uma chamada, das indicações do navegador nem de outro
  aviso, e a música baixa um momento enquanto fala. Enquanto fala aparece «Parar», que a corta logo. «Sem
  voz»: só os cartões (e corta o que estiver a contar).
- **Quiz:** «? Quiz» (em cima) faz perguntas de três respostas sobre os sítios à volta, para quem vai no carro: de
  que século é, o que é (uma vila, um monumento, uma albufeira…), qual está mais perto e qual tem mais visitas na
  Wikipédia. A certa fica a verde e, com «Voz», diz-se em voz alta; conta os acertos. «Voltar à guia» fecha-o.
- **Parado:** após um minuto parado (por exemplo, a carregar), mostra o que tem perto a pé, com os minutos a andar.
- **Ecrã dividido:** com «Dividir ecrã», o guia fica ao lado do Android Auto, numa coluna, e pode ser usado em
  andamento, sem aviso.
- Funciona enquanto o guia está aberto, sozinho ou ao lado do Android Auto. Precisa da posição do GPS e de muito
  poucos dados móveis. Textos e fotos: Wikipédia e Wikimedia Commons (CC BY-SA).

### Karaoke («Auto estendido»)

A letra do que está a tocar no Android Auto (Spotify, YouTube Music…), sincronizada com a música. Vem do LRCLIB
(lrclib.net).

- **Como se liga:** vem desligado. No carro, «Definições» › «Botões do painel lateral» › «Karaoke» (Sim).
- **Parado:** a letra inteira, com a linha atual destacada e a avançar sozinha.
- **Em andamento:** só a linha atual e a seguinte, grandes e paradas, para não distrair.
- Em cima, a capa, o título e anterior / pausa / seguinte.
- Precisa do «Acesso às notificações» (o mesmo de «Ler a rota do Google Maps», no menu ⚙ do telemóvel). Se uma música
  não tiver letra sincronizada, aparece o texto sem tempos; se não houver nenhuma, diz-lo.
- Com «Dividir ecrã» fica ao lado do Android Auto; como o resto do lazer, melhor com o carro parado.

### Companheiro de voz (IA) («Auto estendido»)

Fale com o Claude (da Anthropic) no carro: conversa, curiosidades, perguntas ou histórias para as crianças nas
viagens longas. Toca no microfone, fala e a resposta, curta, ouve-se em voz alta e vê-se no ecrã.

- **Configuração:** no telemóvel, menu ⚙ › «Companheiro de voz (IA)»: cole a sua chave de API da Anthropic
  (console.anthropic.com › API Keys; fica guardada cifrada no telemóvel) e, se quiser, «Mais rápido e barato» (Claude
  Haiku 5.5 em vez do Claude Opus 5.5). No carro, «Definições» › «Botões do painel lateral» › «Companheiro» (Sim).
- **Custo:** cada pergunta é cobrada na sua conta da Anthropic, cerca de 1–2 cêntimos com o Opus e muito menos no
  modo rápido.
- **O que se envia:** o que diz, com a hora, a bateria e a autonomia do carro; a sua posição, nunca. O registo da
  aplicação não guarda o que diz nem a resposta.
- Tocar enquanto fala cala-o; «Nova conversa» começa do zero (a cada 12 perguntas começa outra sozinha). Precisa do
  Android 8 ou superior e de dados móveis.

### Ligação automática: «Ligar ao detetar o Bluetooth do carro»

Com este interruptor, o Qonecta+ começa a aguardar o carro assim que o telemóvel se liga ao Bluetooth dele, sem abrir
a aplicação.

1. Ative-o no ecrã principal.
2. No aviso «Ligação automática», escreva um texto contido no **nome Bluetooth do carro** (vem `Leapmotor_BT`; não
   distingue maiúsculas) e toque em «Guardar». Se o Bluetooth do seu carro tiver outro nome, não é preciso mudá-lo:
   depois da primeira sessão com o carro, o Qonecta+ reconhece-o pelo endereço.
3. Conceda a autorização de Bluetooth e retire as restrições de bateria quando lhe for pedido. Caso contrário, o
   Android não o deixa arrancar em segundo plano.

Depois:

- Se o Bluetooth se desligar sem ter chegado a ligar ao carro, o Qonecta+ para. Se se desligar depois de uma sessão
  (desliga o carro), continua a aguardar o carro até terminar «Esperar pelo carro».
- Se o Android Auto ainda estava em pausa (volta antes de terminar «Esperar pelo carro», ou ficou em espera com o
  telemóvel bloqueado), a imagem regressa de imediato, **sem desbloquear o telemóvel**.
- Se o Android não o deixar arrancar em segundo plano, verá a notificação «Carro detetado · Toque para ligar o
  Qonecta+». Toque nela.
- Se for preciso iniciar o Android Auto e o telemóvel estiver bloqueado, verá a notificação **«Desbloqueie o telemóvel
  para iniciar o Android Auto»**. Desbloqueie-o (com o carro parado): o Qonecta+ inicia-o sozinho, sem abrir a
  aplicação (verá por um momento «A iniciar o Auto…»).

### Widget e botão das definições rápidas

Para ligar sem abrir a aplicação:

- **Widget «Qonecta+»** (ecrã principal): menu ⚙ › «Adicionar widget ao ecrã principal», ou mantenha premido um espaço
  livre do ecrã principal › Widgets › Qonecta+. Ocupa 4x2 e pode reduzi-lo até 2x2.
  - O **botão grande** faz o mesmo que «Ligar» / «Desligar» na aplicação: se faltar algo obrigatório, abre a
    «Verificação». A cor indica o estado: cinzento desligado, âmbar a procurar ou a aguardar o carro, verde com imagem no
    carro (com os fps e os Mbit/s, atualizados a cada 5 s) e vermelho se houver um problema (por exemplo, o QDLink
    aberto).
  - Em baixo, a **ligação**: «Hotspot», «Wi-Fi Direct» ou «Cabo USB». Toque noutra para a mudar; com o Qonecta+ em
    funcionamento muda de imediato, sem reiniciar o Android Auto. Se o cabo do carro estiver ligado e em uso, continua a
    ter prioridade: a ligação escolhida é aquela a que volta ao retirá-lo.
  - Em cima, o **modo** («Auto» / «Estendido»). Com o Qonecta+ em funcionamento, mudá-lo volta a ligar o vídeo e o
    Android Auto, como ao guardar outro perfil de imagem.
  - Em 2x2 ficam o botão, o estado e o ícone da ligação: toque nele para passar à seguinte.
  - «HEADQLINK» abre a aplicação sem ligar. O widget só se atualiza quando algo muda: não gasta bateria em segundo
    plano.
- **Botão «Qonecta+» das definições rápidas** (Android 8+): com Android 13+, menu ⚙ › «Adicionar botão às definições
  rápidas»; caso contrário, abra as definições rápidas, toque no lápis (editar) e arraste-o. Ao tocar nele liga ou
  desliga (para ligar com o telemóvel bloqueado, pede primeiro para o desbloquear); mantendo-o premido abre a aplicação.
  Por baixo indica o estado («A procurar o carro…», «30 fps · 4,8 Mbit/s»…).

---

## 5. Definições úteis

Está tudo no menu ⚙ do ecrã principal, um painel que sobe de baixo. Em cima está «Carro virtual» e em baixo
«Diagnóstico». No meio, grupos que se abrem ao tocar (cada um diz quantas opções tem):

- **Carro:** «Verificação», «Definições de imagem» e «Dados do carro».
- **Conteúdo do modo alargado** (só no «Auto estendido»): «Lista de TV», «Lista de rádio», «Marcadores web» e «Home Assistant».
- **Jogos** (só no «Auto estendido»): «Pasta de jogos».
- **App:** «Procurar versão nova», «Idioma», «Adicionar widget ao ecrã principal» e «Adicionar botão às definições
  rápidas» (Android 13+).

### «Definições de imagem»

<!-- captura: Definições de imagem -->

**«Perfil de imagem».** A aplicação marca com «Recomendado» o que melhor se adapta ao seu telemóvel. Em telemóveis
potentes é «Carro».

| Perfil | O que faz |
|---|---|
| «Automático (…)» | Segue o recomendado para este telemóvel. **É a melhor opção se não sabe qual escolher.** |
| «Carro» (recomendado) | O que o carro pede: 30 fps (60 com «Fluidez») e cerca de 5 Mbit/s. Resolução completa se o telemóvel se manteve fresco nas viagens anteriores e 720p se aqueceu; em andamento só desce para 720p se aquecer (volta a ligar: 2-4 s a preto). No painel aparece um aviso com a resolução, os fps e a temperatura do telemóvel. O que menos aquece em resolução completa. |
| «Máximo (cabo)» | Para o cabo: 60 fps em resolução completa e a imagem mais nítida (H.264 High, codificador no máximo). Por Wi-Fi, 30 fps. O que mais aquece o telemóvel. Se o ecrã do carro ficar preto, volte a «Carro». |
| «Muito alto» | Por cabo, 60 fps em resolução completa com o menor atraso (codificador no máximo). Por Wi-Fi, 30 fps. Aquece bastante. |
| «Alto» | Por cabo, 60 fps em resolução completa sem forçar o telemóvel (um pouco mais de atraso que «Muito alto»). Por Wi-Fi, 30 fps. |
| «Médio» | 720p a 45 fps constantes, sem forçar o telemóvel. |
| «Básico» | 720p a 30 fps e pouca taxa de bits: mais leve que «Carro». |
| «Muito baixo» | 720p a 20 fps e muito pouca taxa de bits: o mínimo para a bateria e a ligação. |

Se estiver ligado, ao guardar outro perfil o carro e o Android Auto voltam a ligar-se sozinhos em poucos segundos.

> [!TIP]
> Se numa versão anterior escolheu «Muito alto» à mão, fica assim. Mude para «Automático» ou «Carro»: é o que evita que o
> telemóvel aqueça (secção 6).

**«Fluidez».** Só conta com os perfis «Carro» e «Automático»:

- «30 fps · menos calor (recomendado)»: o que o carro pede (30 fps e cerca de 5 Mbit/s no C10). É o que menos aquece
  o telemóvel.
- «60 fps · fluidez máxima»: 60 fps e entre 8 e 12 Mbit/s, como o HeadQLink original (o C10 aceita-os). A imagem fica
  mais fluida, mas o telemóvel aquece mais: se chegar ao estado térmico «moderado», o Qonecta+ desce sozinho para
  30 fps (secção 6). Se estiver ligado, ao guardar o carro e o Android Auto voltam a ligar-se sozinhos; se não, vale
  para a próxima sessão.

**«Imagem 2K (experimental)».** Só no Auto estendido e em ecrãs de 14,6 polegadas (C10, B10). O carro pede a imagem com 1920
de largura e estica-a para os 2560 do seu ecrã, por isso vê-se um pouco desfocada. Com isto enviamo-la já a 2560. Vem
desligada. Na primeira vez, o carro pergunta «A imagem 2K vê-se bem?»:

- Se estiver nítida e fluida, toque em «Sim, deixar».
- Se não tocar em nada durante 25 segundos (por exemplo, porque o ecrã fica preto), volta sozinha a de sempre.

Experimente com o carro parado e de preferência por cabo: o telemóvel aquece mais e, se aquecer muito, desce sozinho para
720p. Não conta com os perfis a 720p. No T03 não existe: o ecrã tem 1024 de largura.

**Outras opções de «Definições de imagem»:**

- «Ocultar o painel lateral após alguns segundos (Auto estendido)»: ativada por predefinição.
- «Manter o ecrã do telemóvel ligado (mais calor e bateria; caso contrário, desliga-se como sempre e a projeção
  continua)»: desativada por predefinição. **Deixe-a desativada**, salvo se precisar dela.
- «Proteção térmica»: o que o Qonecta+ faz quando o Android avisa que o telemóvel está a aquecer (secção 6).
  - «Normal (recomendada)»: desce para 30 fps em «moderado» (só se a sessão vai a 60), para 24 fps em «grave» e para
    20 fps em «crítico», sempre com menos taxa de bits.
  - «Suave»: só baixa a taxa de bits; os fps não descem de 30, salvo em «crítico» (20 fps). Para quem prefere a fluidez
    mesmo com o telemóvel mais quente.
  - «Desligada»: não muda nada, só o anota no registo.

  Aplica-se de imediato, sem voltar a ligar.
- «Avançado ▾» › «Motor do protocolo»:
  - «QDAuto (recomendado)»: o motor predefinido, com religação sem reiniciar o Android Auto e adaptação ao calor.
  - «headqlink original»: o motor do HeadQLink original, como **plano B** se o QDAuto lhe der problemas.

  A mudança «Aplica-se na próxima ligação»: toque em «Desligar» e depois em «Ligar».
- «Avançado ▾» › «Esperar pelo carro»: «1 min», «5 min (recomendado)» ou «15 min». É o tempo que o Qonecta+ continua
  à escuta do carro, com o Android Auto em pausa, depois de o perder (secção 4). Mais tempo = regressa de imediato
  depois de paragens mais longas; menos = o servidor do Android Auto desliga-se mais cedo. Vale já para a próxima
  paragem.
- «Avançado ▾» › «Arranque do servidor do Android Auto»: «Automático (acessibilidade) · Recomendado» ou «Manual (sem
  acessibilidade)» (secção 3, [Sem acessibilidade](#sem-acessibilidade-arranque-manual-do-servidor-do-android-auto)).
  Vale de imediato.
- Definições › «Ligação» › «Servidor do Android Auto ligado entre viagens» (só com o arranque automático; vem ativado):
  o servidor não se desliga no fim, e a viagem seguinte arranca o Android Auto com o telemóvel bloqueado (ligá-lo
  precisa das definições do Android Auto, que com o telemóvel bloqueado não se podem usar). Desliga-se sozinho numa
  Wi-Fi sem palavra-passe (Android 12 ou superior; antes não se consegue saber e fica ligado). Ao reiniciar o telemóvel
  ou atualizar o Android Auto desliga-se, e da primeira vez volta a aparecer «Desbloqueie o telemóvel para iniciar o
  Android Auto». Desativado: desliga-se no fim de cada viagem, como antes.
- O resto de «Avançado» (fps, kbps, largura, altura, perfil H.264, otimizações de latência, limitador) é para testes.
  Deixe-o vazio ou como está.

### Definições a partir do carro («Auto estendido»)

O botão «Definições» do painel do carro permite mudar o perfil de imagem e a «Fluidez» («Aplicar · volta a ligar em
poucos segundos»), ocultar o painel sozinho e as otimizações de latência, o «Preço da eletricidade» (€/kWh, para o custo
das viagens; 0,20 por omissão), e ver a ligação e o motor em uso. Use-o só com o carro parado.

«Combustível» (no carro, Definições › Viagem; no telemóvel, nas Definições): «Preço da gasolina» e «Preço do gasóleo»
(€/l; 1,60 e 1,50 por omissão), «Comparar com» (gasolina ou gasóleo) e o «Consumo do carro de comparação» (6,5 e
5,5 l/100 km por omissão). Com eles saem a poupança face a um carro a combustão (Eficiência, relatório do mês) e o CO₂
que evita; no REEV, a gasolina que o gerador gasta conta sempre ao preço da gasolina.

«Moeda» (no telemóvel, nas Definições, por cima dos preços): a dos preços e custos. Em «Automática», a do país do seu
cartão SIM, que não muda em viagem (com um cartão português na Suíça, continua em euros); ou escolhe uma: euro, franco
suíço, libra, coroas dinamarquesa, sueca, norueguesa e islandesa, zlóti, coroa checa, forinte ou leu. Ao mudá-la, os
seus preços são convertidos com uma taxa aproximada: reveja-os.

«Cor do painel lateral»: «Automático» (escuro à noite e claro de dia, como o ecrã do carro) ou uma de 16 cores fixas,
que fica igual de dia e de noite. Aplica-se logo, e o texto do painel passa a claro ou escuro para se ler.

Por baixo, «Tom» e «Claro / escuro» dão qualquer outra cor, e «Transparência» funde-a com o preto do ecrã. «Painel
lateral à direita» põe o painel do outro lado, com o Android Auto encostado à borda esquerda. «Ecrã dividido: Android Auto à direita» faz o mesmo que o botão ⇄ do
ecrã dividido. «Botões do painel lateral»
escolhe quais se veem (Sim / Não) e por que ordem (setas); «Auto» e «Definições» ficam fixos. Com o painel reduzido a
ícones, em baixo aparecem o tempo (um emoji) com a temperatura exterior e a bateria do telemóvel (quando há dado); a hora
não, porque já a mostram o LeapOS e o Android Auto. E no ecrã principal do
telemóvel, quando sai uma versão nova aparece um aviso com as novidades e «Transferir e instalar» (a aplicação transfere o APK e abre o instalador do
Android; da primeira vez pede para permitir ao Qonecta+ instalar aplicações desconhecidas); da primeira vez que
arranca uma versão acabada de instalar, mostram-se as suas novidades. No menu ⚙, «Procurar versão nova» verifica
logo.

«Avisos de radar por voz» (ativado de origem, exceto na Alemanha e na Suíça, onde a lei proíbe o condutor de usar avisos de radar; aí ficam desligados enquanto não os ligar): ao aproximar-se de um radar, «Radar a 700 metros, limite 80», uma vez
por radar; e se a 400 metros ou menos for acima do limite, «Vai a 95, limite 80». Os radares vêm do OpenStreetMap,
por isso pode faltar algum.

«Volume dos avisos de voz» (de 50 a 150 %, 100 de origem, em Definições > Viagem, junto aos avisos de radar): vale para radares, plano de carga, guia do caminho e avisos do cabo; acima de 100 % o volume multimédia do telemóvel é aumentado enquanto fala e depois reposto (no carro conta também o volume do próprio carro).

### «Idioma»

«Idioma» (Android 13 ou superior): «Idioma do sistema», «Español», «English», «Português (Portugal)», «Português
(Brasil)», «Italiano», «Français», «Deutsch» ou «Nederlands». A interface do carro muda na próxima ligação. No Android 12 ou anterior, a aplicação usa o idioma do
sistema.

### «Lista de TV» e «Lista de rádio» («Auto estendido»)

Cole o URL de uma lista M3U (na TV, também a lista JSON do TDTChannels: `https://www.tdtchannels.com/lists/tv.json`) e
toque em **«Adicionar lista»**: aparece em cima com um ✓. Se fechar com o URL colado sem tocar nele, é adicionada na
mesma. Também pode tocar em «Escolher ficheiro». Sem lista de rádio, o carro mostra as estações populares: as mais
ouvidas do seu país (o da região do telemóvel ou, se não a indicar, o da rede móvel). No carro, Rádio › «Populares» ›
«Mudar de país» escolhe outro, e «Automático» volta ao seu.
Numa lista comprida, a caixa «Procurar estações…» do carro filtra enquanto escreve com o teclado do painel (por nome ou grupo, sem distinguir maiúsculas nem acentos), «✕ Limpar» esvazia-a e «Ordem» alterna entre a ordem da lista, A–Z e por grupo (fica guardado). Em «Populares», procura também em todo o diretório radio-browser.info (primeiro as estações do seu país, depois as do resto do mundo). No Android Auto, a pesquisa e o «põe X» por voz encontram entre os favoritos e os recentes.

### «A minha música» (Rádio, «Auto estendido»)

No carro, Rádio › «♪ A minha música» mostra as músicas do telemóvel (MP3, FLAC, OGG, M4A… as que o Android tem na
biblioteca: pasta Música, Transferências ou uma pen USB), por artista e álbum. Toque numa e seguem-se as outras;
«Aleatório» mistura-as. Toca como a rádio: continua ao mudar de ecrã, com o mini leitor do painel e os comandos do
volante. Precisa da permissão «Fotos, vídeos, música e localização» (Android 13 ou superior).

Se a rádio ou «A minha música» estava a tocar quando a ligação ao carro terminou (ao desligá-lo, por exemplo),
continua sozinha na ligação seguinte; uma música, onde ia. Se a tinha parado, não. Funciona nos dois modos: em
«Auto» (sem o painel), a estação volta uns segundos depois de ligar, quando o Android Auto já está no carro, e não se
já estiver a tocar outra música. Desliga-se em Definições › «Ecrã do carro» › «Continuar a rádio ao ligar».

### A rádio no Android Auto

Enquanto toca a rádio (ou «A minha música») do Qonecta+, **o Android Auto mostra-a como o que está a tocar**: a
música, se a estação a indicar, ou o nome da estação, com o seu logótipo. Os seus botões, e os do volante ou dos
auscultadores, comandam então a rádio (⏯, estação anterior e seguinte) até pôr outra música (o Spotify, a TV ou outra
aplicação). O mesmo aparece na notificação do telemóvel e, por Bluetooth, no painel de instrumentos do carro (o
logótipo, só se o carro mostrar capas por Bluetooth). Entre as aplicações de música do Android Auto aparece o
**Qonecta+**, com as suas estações **Favoritos** (as de ★) e **Recentes**: toque numa e começa a tocar. O Qonecta+
**nunca liga a rádio sozinho** ao ligar-se ao carro: toca o que escolher, e o que tocava ao desligar o carro só com
«Continuar a rádio ao ligar».

> [!NOTE]
> Para o Qonecta+ aparecer no Android Auto, ative uma vez **«Fontes desconhecidas»** nas definições de programador do
> Android Auto («Abrir AA» › ⋮ › definições de programador), se ainda não o fez: é a única forma de o Android Auto
> mostrar aplicações instaladas fora do Google Play. Sem isso a rádio toca na mesma, mas o Android Auto continua a
> mostrar a última aplicação de música (por exemplo, o Spotify).

### «Marcadores web» («Auto estendido»)

Os atalhos do ecrã «Web» do carro (de origem, YouTube, Google, Wikipedia e Twitch). Adicione os seus com nome e
endereço, retire-os ou mude a ordem com as setas; «Os de origem» repõe os quatro iniciais.

### «Home Assistant» («Auto estendido»)

Se tem Home Assistant, ponha o endereço exterior da sua casa (Nabu Casa ou o seu domínio: no carro o telemóvel usa dados
móveis) e um token de acesso de longa duração (Home Assistant › o seu perfil › Segurança), e toque em «Testar e
guardar». No carro, o botão **«Home Assistant»** do painel lateral abre **o seu painel completo**, com os seus cartões,
sem voltar a iniciar sessão (usa o mesmo token). Em «O meu painel no carro» escolhe outro painel (o seu caminho, como
`lovelace/carro`, ou cole o seu endereço); vazio, o de sempre. Se também escolher elementos no telemóvel (luzes,
tomadas, garagem, estores, cenas, sensores), «‹ Os meus botões» mostra-os em botões grandes e «▦ O meu painel» volta ao
painel; fica guardado o último que viu. O token fica cifrado; enquanto o painel está aberto, a sua página usa-o, e ao
fechar é apagado dela.

Com 📌 ao lado de um elemento escolhido **fixa-o no painel lateral** do carro (até 3): basta um toque, sem sair do
Android Auto (a garagem ao sair de casa). Fechaduras e portas pedem um segundo toque em 4 s. Ao tocar num botão, aí ou
em «Os meus botões», aparece um **✓ verde** se o Home Assistant o fez, ou um ✕ vermelho se não.

### «Aquário» (Jogos › Para a espera)

Para as crianças, com o carro parado: peixes coloridos a nadar, bolhas, algas e raios de luz. Ao **tocar na água** cai
comida e os peixes vão comê-la; se tocar num peixe, assusta-se e foge. «Outro peixe» acrescenta um (até 14).

### «Pasta de jogos»: NES, Mega Drive e Super Nintendo («Auto estendido»)

Menu ⚙ › Jogos. Escolha a pasta do telemóvel com os seus jogos: uma só pasta para todas as consolas, e os .zip servem
tal como estão (a aplicação não traz nenhum). No carro, Jogos › NES, Mega Drive ou SNES abrem essa pasta com as
subpastas, cada um com os seus jogos (.nes; .md, .gen, .bin ou .smd; .sfc ou .smc; e os .zip que os contêm). Toque num jogo para
jogar, com botões táteis ou com um comando Bluetooth ligado ao telemóvel. Na Mega Drive, X, A e B do comando são A, B e
C; LB, Y e RB são X, Y e Z (jogos de seis botões), e Select é Mode. Na Super Nintendo seguem a posição do seu comando: A, B, X e Y do comando são B, A, Y e X, e LB e RB são L e R. Ao começar, no telemóvel aparece «Comando ligado ao
carro»: deixe-a à frente para que todo o comando chegue ao jogo. Só com o carro parado. Os jogos com gravação gravam
sozinhos. Os núcleos são os do RetroArch: Nestopia (NES), ClownMDEmu (Mega Drive), bsnes (Super Nintendo, com os chips dos cartuchos: Super FX, SA-1, DSP…) e PCSX ReARMed (PlayStation).

PlayStation (Jogos › PS1): os discos em .chd (o melhor: um só arquivo comprimido), .cue com os seus .bin ao lado, .pbp, .iso ou uma lista .m3u para jogos de vários discos; também dentro de um .zip. Na primeira vez o disco é copiado para o telefone (mostra quanto falta); depois abre na hora. Ficam os três últimos discos jogados. Não é preciso a BIOS da Sony: o núcleo tem a sua. Se tiver a sua (scph1001.bin, scph5501.bin…), coloque-a na pasta de jogos (ou ao lado do jogo) e é usada essa. Alguns jogos precisam dela: sem ela, Gran Turismo fica preto ao começar a corrida. Os botões vão por posição, como no comando dela: A, B, X e Y do comando são ✕, ○, □ e △; LB e RB são L1 e R1, e os gatilhos L2 e R2. O progresso fica no cartão de memória, como na consola.

### «Diagnóstico»

- «Exportar registo»: secção 8.
- «Sessões»: as últimas sessões com o carro, uma por linha: quando, quanto durou, por que ligação, os fps, os cortes
  e como acabou. Para ver o que falhou sem enviar o registo.
- «Teste sem Android Auto (padrão)»: mostra no carro uma imagem de teste em vez do Android Auto. Serve para saber se o
  que falha é a ligação ou o Android Auto. **Desative-o no fim.**
- «Opções de teste (QDAuto)»: para testar o motor. Normalmente, deixe-as como estão. Entre elas está «Esperar que o carro
  volte, em segundos (5-600; vazio = 30)».
- «Pré-visualização do modo estendido»: o painel do carro no telemóvel (na horizontal), com um trajeto de demonstração;
  toca-se como no carro. Nada é guardado e não está disponível com o carro ligado.

### Dados reais do carro (conta Leapmotor)

**O que é.** Opcional. Com a sua conta Leapmotor, o Qonecta+ lê da nuvem da Leapmotor o estado do seu carro (bateria e
autonomia, carga, pressões dos pneus, portas, mala e fecho, temperaturas e conta-quilómetros) e usa-o no «Auto
estendido»:

- **«Estado»** (o sexto separador de «Carro»): a bateria num anel com a autonomia e os kWh que restam; a carga
  (corrente alternada ou carga rápida, com a potência e o tempo que falta) ou, sem cabo, a potência que sai ou entra; a
  temperatura da bateria (com «Bateria fria: menos carga rápida e menos regeneração» abaixo de 10 °C); as quatro
  pressões sobre **um C10 em 3D** que roda com o dedo, a âmbar o pneu baixo (abaixo de 2,1 bar, 0,3 bar ou mais abaixo
  dos outros, ou com o aviso do próprio carro); as portas e a mala abertas (abertas no modelo), o fecho, o
  conta-quilómetros e de quando é o dado. A nuvem não indica as janelas. O 3D só se desenha enquanto o move (não aquece o
  telemóvel); sem WebGL aparece o carro visto de cima.
- **«O meu carro»** (quarto separador da app do telemóvel, 0.3.10): o seu carro como na app da Leapmotor, mas aqui. Em
  cima a autonomia, a bateria e se está trancado; no meio **o C10 em 3D** (roda com o dedo; portas e mala abertas
  abrem no modelo); em baixo, a fila de ordens **Abrir · Fechar · Mala · Clima · Localizar** (as mesmas do widget
  «Carro», com confirmação: precisam do PIN do carro guardado em «Dados do carro» e das ordens ativadas; sem isso a
  fila aparece apagada; quando se sabe como está o carro, «Abrir» e «Fechar» são um só botão, aqui e no widget: carro trancado, «Abrir» com o cadeado a verde; destrancado, «Fechar» a vermelho; se não se sabe, os dois) os cartões **«Carregamento»** (como o centro de carregamento da app da Leapmotor: a % sobre uma bateria desenhada, o estado do carregamento (sem cabo, os km desde o último carregamento que o Qonecta+ viu), o botão **«Desbloquear o cabo de carregamento»** enquanto o cabo está ligado, a carregar ou já carregado (no widget «Carro», «Localizar» passa a «Cabo» entretanto), e os últimos carregamentos que o Qonecta+ viu, com a % e o carregador) e **«Consumo»** (Semana / Mês / Ano: km, energia, consumo aos 100 km e a repartição Condução / Climatização / Outros, os mesmos valores da app da Leapmotor, e as últimas viagens; «Todas as viagens ›» e «Todos os carregamentos ›» levam a Viagens), e dois cartões que se abrem: **«Clima»** (temperatura do habitáculo, o clima ligado daqui e o
  botão do clima) e **«Estado»** (as quatro pressões, a âmbar a roda baixa ou com aviso; portas e mala; temperatura da
  bateria; conta-quilómetros). Só lê a nuvem enquanto o separador está à vista.
- **C10 REEV (autonomia alargada):** o Qonecta+ reconhece-o sozinho (o carro envia o depósito) e passa a bateria a
  28,4 kWh. Em «Estado», o **depósito** (%, litros exatos, autonomia com gasolina e autonomia total); em «Viagens», os
  **litros** de cada viagem e os L/100 km (com o gerador parado, «0 L: tudo elétrico»), e o custo com a gasolina; em
  «Rota», a bateria não desce dos 20 % (aí entra o gerador) e diz quantos litros vai gastar para chegar.
- **«Rota»**: a % de agora é a real (desaparecem «−5»/«+5») e a bateria à chegada sai dela com a capacidade da sua
  versão. A **previsão do consumo** ajusta-se ao seu carro: parte do consumo real das suas viagens (o histórico dele) e
  afinam-na as rotas que termina (ao chegar compara o previsto com o que a bateria desceu). A parte das subidas é física
  e não se mexe: se o que falta sobe, a previsão sobe mesmo que a sua média seja menor.
- **«Eficiência»**: o consumo da viagem é o real (o que a bateria desceu vezes a sua capacidade, entre os km do
  conta-quilómetros) assim que a bateria desce 2 %; antes diz «ainda pouco consumo para medir». Junto à potência
  estimada aparece a real se o dado for recente. A partir daí, o custo da viagem sai desse consumo real e «Para onde vai a
  energia» ajusta-se a ele: as percentagens são as do modelo, exceto o clima e «outros» se o carro já os tiver enviado.
  O carro não os envia em direto: chegam quando para e, até lá, continuam estimados. «Média viagens» usa o melhor dado de
  cada viagem: o do carro, o real ou o estimado.
- **«Viagens»**: o consumo de cada viagem é **o que diz o carro** no histórico dele (marcado «CARRO»; o mesmo da app
  oficial da Leapmotor) ou, se não houver, o real da descida da % (marcado «REAL»); em «Recordes», o total dos últimos
  30 dias segundo o carro.
- **Histórico do carro:** a nuvem guarda as suas viagens das últimas semanas com os kWh (e num REEV os litros) medidos
  pelo próprio carro, e o consumo médio semanal. O Qonecta+ lê-o no máximo a cada 30 minutos (aos 3 e 12 minutos de
  acabar uma viagem) e a média semanal a cada 12 horas.

Cada valor diz de onde vem: «real · há 40 s» (a idade do dado: a nuvem não é em tempo real e, com o carro desligado,
dá o último que soube) ou «estimado».

**Como se configura** (⚙ › «Dados do carro (conta Leapmotor)», Android 6 ou superior):

1. **Certificado de cliente.** É o mesmo que a app LMB10 pede; o Qonecta+ não o inclui nem o fornece. Toque em
   «Importar certificado…» e escolha no seletor de ficheiros app.crt e app.key: os dois de uma vez (toque longo para
   marcar dois) ou **um a seguir ao outro** (diz qual falta; «Começar de novo» esquece o que foi escolhido a meio), um
   .pem com os dois blocos ou um .p12/.pfx (se tiver palavra-passe, é pedida).
2. **Conta.** O seu e-mail e palavra-passe da Leapmotor, e «Entrar». A palavra-passe não é guardada.
3. **Carro.** Se a conta tiver um, fica escolhido; se tiver vários, escolha o seu.
4. **Bateria.** A nuvem não indica a versão: «C10 Life · 69,9 kWh», «C10 ProMax · 81,9 kWh», «C10 REEV · 28,4 kWh +
   gasolina» (escolhe-se sozinha se o carro tiver depósito) ou «Outra» (os kWh à mão). Serve para passar a % a kWh.
5. **«Ler o estado agora»** para o confirmar: bateria, autonomia, carga, pressões e a idade do dado.

Com o «Auto estendido» em funcionamento (ou a «Pré-visualização do modo estendido»), o Qonecta+ lê o carro a cada 2 minutos
(90 s com a secção «Carro» no ecrã, como o LMB10); se o carro não enviar nada novo (estacionado ou a dormir), a cada 5 e
depois a cada 15 minutos; se falhar, aos 2, 5 e 10 minutos; e no máximo 400 leituras por dia (contando o histórico),
para não abusar de uma API não oficial. Para ao desligar. «Usar os dados reais
do carro» desativa-o sem apagar nada.

**Trancar o carro quando me afastar** (opcional, desligado de origem; em «Dados do carro»). O C10 tranca-se sozinho
quando te afastas; o T03 não, e o Qonecta+ pode fazê-lo por ti (funciona com qualquer modelo; com um T03 sugere-o em «O
meu carro»). Quando o telemóvel perde o Bluetooth do carro, espera um minuto (se nesse minuto o Bluetooth voltar, não
faz nada) e verifica o carro na nuvem da Leapmotor:

- se já está trancado, ligado ou em andamento, não faz nada;
- se está destrancado com todas as portas e a mala fechadas, tranca-o e avisa «Tranquei o carro quando te afastaste»,
  com um botão **«Destrancar»** (pede para desbloquear o telemóvel e confirmar); se o carro não o confirmar, «Não
  consegui trancar o carro», com **«Tentar de novo»**;
- **não o tranca** se houver uma porta ou a mala abertas («O carro continua destrancado», com qual) nem se não
  conseguir um dado fiável: a nuvem não responde, a sessão expirou ou o dado é de antes de te afastares («Não consegui
  verificar o carro: pode continuar aberto»). Nunca tranca às cegas.

Precisa da conta Leapmotor ligada e do PIN do carro guardado (é enviada sem confirmação, como o plano de «Carregamento barato» e o aquecimento de «Bateria quente para o carregador» se os ativares, e só tranca). Vai
pela nuvem: demora uns segundos, o carro precisa de rede (numa garagem sem rede, o normal é o aviso de que não conseguiu
verificar) e o telemóvel, ligação. Uma só vez por afastamento, com uma leitura do limite diário (duas se tiver de
confirmar o trancamento).

Perder o Bluetooth nem sempre é afastar-se: o T03 desliga-o quando desligas o carro, por isso o minuto conta mesmo que
continues ao lado ou que o telemóvel tenha ficado lá dentro. Para isso há **«Só se me tiver afastado mesmo»**, por baixo do
interruptor (desligado de origem; precisa da localização «Permitir sempre»): o Qonecta+ compara as posições do próprio
telemóvel e só tranca quando te deslocaste uns 40 metros. Enquanto verifica (8 minutos no máximo) há um aviso com
**«Trancar já»** e **«Desta vez não»**. Se não conseguir confirmar que te afastaste (o telemóvel ficou lá dentro, estás em
casa com o carro à porta ou numa garagem sem sinal), não o tranca: avisa «O carro continua destrancado», com «Trancar já».
A tua localização não é guardada nem enviada. Atenção: não sabe onde estão as chaves; se te afastares com o telemóvel e
elas ficarem lá dentro, tranca.

**Carregamento barato** (em testes, opcional e desligado de origem; em ⚙ › «Carregamento barato»). Ao ligares o carro
**em casa**, o Qonecta+ escolhe o período seguido mais barato antes da tua hora de saída e define a janela de
carregamento do carro pela cloud da Leapmotor.

- **Tarifa:** «PVPC (Espanha, preços por hora)», lidos da Red Eléctrica (os de amanhã saem ao fim da tarde; até lá a
  janela é provisória e recalcula-se sozinha); «Três períodos (vazio, cheias, ponta)», com os teus preços e as tuas
  horas; ou «Tarifa simples», em que não há hora barata e o carro carrega ao ligar.
- **Definições:** «Hora de saída», «Objetivo da bateria» (50–100 %) e «Potência do carregador de casa».
- **Aviso** com a janela, o custo e a poupança, e o botão **«Carregar já»** (tira a janela e o carro carrega). De
  manhã, outro com o que custou. Em «O meu carro» há um cartão com o estado e, com PVPC, os preços por hora.
- **O teu plano volta a ficar como estava ao desligares o cabo** (ou com «Carregar já», ou ao desligar a função). Se
  já tinhas uma janela definida por ti no carro, é respeitada e não se mexe em nada.

Precisa da conta Leapmotor ligada, do PIN do carro guardado e de «Casa» guardada no separador Rota (o carro tem de
estar a menos de 300 m). Só com carregamento lento (CA). A ligação do cabo é detetada pela verificação em segundo
plano (de 15 em 15 minutos ou mais), por isso a janela pode demorar uns minutos; entretanto o carro carrega.

**Bateria quente para o carregador** (em testes, opcional e desligada de origem; em ⚙, junto a «Carregamento barato», e
no carro em Rota › «Filtrar» › «Plano de carregamento»). Se o plano da rota tiver uma **paragem de carregamento rápido**
(CC, 40 kW ou mais) e lá fora estiverem **menos de 15 °C**, cerca de **25 minutos antes de chegares** o Qonecta+ pede ao
carro, pela cloud da Leapmotor, que aqueça a bateria, para carregar depressa desde o primeiro minuto (com a bateria fria,
o carregamento rápido é muito mais lento). Aparece no ecrã do carro («A aquecer a bateria para o carregador … · chega
dentro de 24 min») e por voz (se «Avisar por voz se o plano mudar» estiver ligado), com um botão **«Cancelar»**.

- Uma só vez por paragem. Não é enviada se a bateria já estiver quente ou a aquecer, se chegarias com menos de 10 %
  (aquecer gasta bateria) ou se faltarem menos de 5 minutos. A temperatura é a do tempo mostrado no painel (sem ela, a
  previsão na paragem).
- **Desliga-se sozinha** se a chegada se atrasar 20 minutos ou mais (um engarrafamento, outro plano), se a paragem sair
  do plano, se a viagem acabar longe dela ou se passarem 20 minutos da hora prevista sem chegar. Ligado ao carregamento
  rápido, já não faz mais nada.
- Precisa da conta Leapmotor ligada e do PIN do carro guardado (é enviada sem confirmação). Se o carro responder que não
  tem a função (pode acontecer com o T03), fica desligada para esse carro e é dito uma vez.

**Privacidade e segurança.**

- Só de leitura, com uma exceção opcional: as **ordens do widget «Carro» e do separador «O meu carro»** (trancar, destrancar, bagageira,
  climatização, localizar e desbloquear o cabo de carregamento), e só se guardar o PIN do carro em «Dados do carro» → «5 · PIN do carro» e aí ativar as
  ordens a partir do widget (o PIN é o da app da Leapmotor; fica cifrado no telemóvel e nunca vai para o registo). Sem
  PIN, o Qonecta+ **nunca envia ordens ao carro**, e não existe nenhuma outra (nem o limite nem a programação do carregamento). Cada ordem é
  confirmada antes de ser enviada (exceto, se os ativares, «Trancar o carro quando me afastar», que só tranca, o plano de «Carregamento barato» e o aquecimento de «Bateria quente para o carregador», que é avisado com «Cancelar»); «Esquecer PIN» apaga-o.
- Os seus dados vão **só para os servidores da Leapmotor**. A posição do carro não é lida nem guardada.
- O certificado, a sessão e o histórico de viagens ficam **cifrados** com uma chave do Android Keystore, fora das
  cópias de segurança. A
  palavra-passe não é guardada: se a sessão expirar, «Estado» avisa e volta a entrar no telemóvel.
- O servidor da Leapmotor usa um certificado da sua própria autoridade. O Qonecta+ verifica que a chave é a conhecida;
  se um dia mudar, não se liga até que a aceite no telemóvel (só numa rede de confiança).
- No registo: o e-mail mascarado (c\*\*\*@e\*\*\*.com) e uma linha por leitura (%, autonomia, carga, kW, km e latência),
  sem tokens, VIN nem posição.
- «Terminar sessão e apagar dados» apaga deste telemóvel o certificado, a sessão e as definições da conta.

> [!WARNING]
> Usa uma **API não oficial** da Leapmotor: pode deixar de funcionar a qualquer momento, e o Qonecta+ não tem relação
> com a Leapmotor. Com o **C10 REEV**, o consumo real pela descida da % não serve quando o gerador carrega em andamento:
> aí mandam o histórico do carro e o seu contador de gasolina.

O protocolo vem do **[LMB10](https://github.com/txurtxil/LPB10)**, de **txurtxil** (GPL-3.0). Os sinais do depósito
dos REEV e o histórico de viagens vêm do **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)**
(ProtossBlaster), e o consumo semanal do **[leapmotor-api](https://github.com/markoceri/leapmotor-api)** (markoceri),
ambos AGPL-3.0.

---

## 6. Calor e bateria

Projetar vídeo, Wi-Fi e GPS ao mesmo tempo aquece o telemóvel. No primeiro teste longo, com o perfil «Muito alto» a
60 fps, o S25 Ultra chegou em 15 minutos ao estado térmico «grave» do Android e depois ao «crítico». Por isso esta
versão traz três mudanças:

1. **Perfil «Carro»:** envia 30 fps e a taxa de bits que o C10 pede (cerca de 5 Mbit/s). É exatamente o que o carro
   mostra: mais não se vê melhor e aquece mais.
2. **Ecrã do telemóvel desligado:** o ecrã apaga-se como de costume e a projeção continua. A opção de manter o ecrã
   ligado vem desativada.
3. **Adaptação térmica automática** (Android 10 ou superior e motor QDAuto; com «Básico» no modo «Auto» não atua,
   porque esse perfil não recodifica):

| Estado térmico do Android | «Proteção térmica» Normal (recomendada) | «Suave» |
|---|---|---|
| Normal ou ligeiro | Nada: os fps e a taxa de bits da sessão. | Nada. |
| Moderado | Para **30 fps** se a sessão vai a 60 por causa da «Fluidez» (a 30, os mesmos fps) e 80 % da taxa de bits. | Só a taxa de bits, para 80 %. |
| Grave | Desce para **24 fps** e no máximo **3,5 Mbit/s**. | **30 fps** no máximo e 3,5 Mbit/s. |
| Crítico ou pior | Desce para **20 fps** e no máximo **3 Mbit/s**. | O mesmo: 20 fps e 3 Mbit/s. |

Sobe de nível de imediato. Volta ao normal quando o telemóvel está **30 segundos seguidos** mais fresco. Fá-lo sem
cortar a sessão nem reiniciar o Android Auto, e sem avisos: só notará a imagem um pouco menos fluida. Fica anotado no
registo. Com a «Proteção térmica» em «Desligada» não muda nada (só o anota). Se além disso a ligação for à justa, manda
o limite mais baixo dos dois (calor ou ligação).

**Antecipação** (Android 11 ou superior): além do estado, o Android dá uma previsão da margem térmica. Se durante 20 segundos ficar perto do limite (0,85), a imagem desce para 45 fps (se estava a 60) e 90 % do bitrate; mais perto ainda (0,92), para 30 fps e 80 %. Assim o telemóvel não chega a «grave» e não há quebras bruscas. Volta passo a passo após um minuto mais fresco. Com «Desligada» também não atua.

**Carregamento e calor:** acima de 80 % é o carregamento que mais aquece. Se o telemóvel carregar acima de 80 % com a bateria a 39 °C ou mais, o Qonecta+ sugere (uma vez por dia) ativar «Proteger bateria» (carrega até 80 %), com um botão para as definições de bateria.

**Conselhos**

- Use o perfil «Automático» ou «Carro».
- **Bloqueie o telemóvel** assim que o Android Auto aparecer.
- Evite o **sol direto**: não o deixe no tablier nem encostado ao para-brisas.
- Prefira um **suporte ventilado ou com ventoinha**, por exemplo na grelha do ar condicionado, a um compartimento
  fechado. Se o carregador sem fios o aquecer muito, carregue-o por cabo.
- Enquanto projeta, **não grave vídeo em 4K**, não jogue nem use outras aplicações pesadas no telemóvel.
- Tire uma capa grossa no verão.
- Em viagens longas, leve o telemóvel a carregar; se possível, por cabo.

---

## Perguntas frequentes

**Depois de atualizar, porque tenho de voltar a ativar a acessibilidade?**
O Android (e alguns fabricantes) desativa os serviços de acessibilidade de uma app quando se atualiza a partir de um APK.
Desde a 0.2.62, se acontecer, o Qonecta+ avisa com uma notificação que abre a definição; também em ⚙ › «Verificação» ›
«Ativar».

**Ao instalar diz que a app não foi instalada por conflito com um pacote.**
Tem outra app com o mesmo identificador assinada com outra chave, quase sempre o HeadQLink original. Desinstale-a (perde
as definições dela) e instale o Qonecta+ de novo.

**Ao desligar, o telemóvel parece reiniciar (fica preto um momento e recarrega o ecrã inicial).**
Era o «modo carro» do Android: ao sair dele, o Android recarrega todas as apps. Desde a 0.2.62 o Qonecta+ não o usa. Para
o ter de volta: «Definições de imagem» › «Avançado» › «Modo carro do Android ao projetar».

**A música soa mais baixa do que com um dongle.**
Com o Qonecta+ o áudio vai pelo Bluetooth do carro, não pelo cabo. Ponha o volume multimédia do telemóvel no máximo e
regule com o do carro. Se continuar baixo, ative «Desativar volume absoluto» nas Opções de programador. E em
Definições › Som há **«Volume extra»**: aumenta até 300 % tudo o que toca no telemóvel enquanto está ligado ao carro
(música, voz do Maps, rádio e vídeos); ao desligar, o som volta ao normal.

**No T03 tudo se vê enorme.**
Desde a 0.2.55 o Android Auto ajusta-se sozinho aos ecrãs pequenos. Para mais pequeno ou maior: «Definições de imagem» ›
«Tamanho do Android Auto» (também no carro, Definições › Imagem).

**Com o perfil «Máximo (cabo)» o ecrã do carro fica preto ou com falhas.**
É o formato H.264 High, que nem todos os carros aceitam. Volte a «Carro», ou fique em «Máximo» com «Avançado» › «Perfil
H.264» › «Baseline».

**Não aparece a rota nem os carregadores.**
Quase sempre o serviço das altitudes do terreno estava saturado. Desde a 0.2.60 a rota aparece na mesma (sem contar as
subidas, e avisa). Se não aparece nada, confirme que o telemóvel tem dados.

**Na TV faltam canais nacionais.**
Não têm emissão aberta na internet, por isso nenhuma lista M3U os traz. Com a lista JSON do TDTChannels
(`https://www.tdtchannels.com/lists/tv.json`) alguns abrem a página web do seu direto, e aparecem os canais do YouTube.

**Com o comando Bluetooth, o ecrã do telemóvel acende-se com cada botão.**
É o Android, e uma app não o pode impedir. Desde a 0.2.60, durante o jogo o telemóvel mostra uma camada preta com o brilho
no mínimo; tocar no telemóvel tira-a.

**Posso apoiar o projeto?**
O Qonecta+ é gratuito e sem anúncios. Se lhe for útil, pode oferecer-me um café no [Ko-fi](https://ko-fi.com/charlysev)
(cartão ou PayPal) ou com [PayPal](https://www.paypal.me/CharlysEV); também na aplicação, em «Acerca e créditos».
Obrigado!

**Como peço ajuda?**
Exporte o registo (secção 8) e conte o que aconteceu e a que horas. Não leva palavras-passe, moradas nem o que escreve.
Para avisar de uma falha ou propor algo, abra um «Issue» em [github.com/CharlysEV/qonecta/issues](https://github.com/CharlysEV/qonecta/issues). É público: o registo, melhor em privado.

---

## 7. Resolução de problemas

Comece sempre pelo menu ⚙ › «Verificação»: cada linha a vermelho tem o seu botão.

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Por cabo, o ecrã do carro fica congelado e «Desligar» e «Ligar» não resolvem | A app de espelho do carro (QDLink) bloqueou com o cabo ligado: deixa de responder e nem lê o que lhe chega. É o carro, não o telemóvel. | Desligue o cabo, volte a ligá-lo e abra o QDLink no ecrã do carro; o Qonecta+ volta a ligar sozinho. Avisa por voz e com uma notificação no telemóvel («A app do carro bloqueou»). Se já houve imagem na viagem e o Bluetooth do carro continua ligado, não é preciso: o Qonecta+ continua sozinho por Wi-Fi Direct («Passar para Wi-Fi Direct se o cabo falhar», ativo de origem). |
| O carro não aparece («A procurar…» o tempo todo) | O carro não está no hotspot do telemóvel, o hotspot desligou-se sozinho, ou a aplicação de espelhamento não está aberta no carro. Com Wi-Fi Direct: o hotspot ativo ou o Wi-Fi desligado. | Veja a linha «Rede»: deve dizer «Hotspot ativo (…)». Ligue o carro ao hotspot (Definições › Wi-Fi do carro) e abra a aplicação de espelhamento. Desative o desligar automático do hotspot. Ao fim de 5 minutos sem anúncios do carro o Qonecta+ para: toque em «Ligar» outra vez. |
| «A porta 18463 está ocupada (o QDLink está aberto?)», ou «Porta 18463 · Ocupada» na «Verificação» | O QDLink (ou outra aplicação) está aberto no telemóvel e ocupa a porta. | «Forçar paragem» do QDLink. O Qonecta+ tenta de novo a cada 5 s e o aviso desaparece sozinho. |
| Ecrã preto no carro, ou a linha «Auto» com um erro | O Android Auto não arrancou: o telemóvel estava bloqueado («Não arranca: desbloqueie o telemóvel»), falta o modo de programador ou a acessibilidade. | Desbloqueie o telemóvel (com o aviso «Desbloqueie o telemóvel para iniciar o Android Auto», arranca sozinho ao desbloquear). Se continuar, veja a «Verificação» e toque em «Desligar» e «Ligar». Para saber o que falha, ative Diagnóstico › «Teste sem Android Auto (padrão)»: se vir a imagem de teste, a ligação está bem e o problema é o Android Auto (desative-o depois). Se nada resultar, experimente o motor «headqlink original». |
| A imagem vai aos solavancos ou com atraso | Hotspot em 2,4 GHz, telemóvel quente, perfil demasiado alto ou ecrã do telemóvel ligado (com ele, o Android procura redes Wi-Fi muitas vezes). | Hotspot em 5 GHz, perfil «Automático» ou «Carro», bloqueie o telemóvel e arrefeça-o. Se continuar, experimente «Médio». |
| Muitos cortes de rádio (a imagem para meio segundo vezes sem conta; no registo, linhas «Corte … RADIO» e «enlace muy congestionado») | O rádio entre o telemóvel e o carro não dá mais: hotspot em 2,4 GHz, o telemóvel num bolso, num tabuleiro metálico ou longe do ecrã. O Qonecta+ já baixa a qualidade o mais que pode (até 1,2 Mbit/s e 20 fps), mas com o rádio saturado não chega. | Ponha o hotspot em **5 GHz** (Definições › Hotspot › Banda). Tire o telemóvel de bolsos e tabuleiros metálicos e deixe-o perto do ecrã do carro. O mais estável é o **cabo USB**. No registo, a linha «radio de la zona Wi-Fi» diz a banda e o canal quando o Android os deixa ler. |
| A imagem fica menos fluida do que com o HeadQLink original | O original enviava 60 fps; o Qonecta+ envia 30 (o que o carro pede) para o telemóvel não aquecer. Ou o telemóvel já está quente e a adaptação térmica baixou os fps, ou a ligação vai à justa e baixaram-se a taxa de bits ou os fps. | «Definições de imagem» › «Fluidez» › «60 fps · fluidez máxima» (com o perfil «Carro» ou «Automático»). Se o calor baixa os fps, «Proteção térmica» › «Suave» (secção 6). No registo, as linhas «HQL/Térmico» («estado térmico 2» ou mais) e «enlace:» dizem qual das duas coisas se passa. |
| A imagem congela uns 10 s e depois volta a ligar | Em versões anteriores, uma imagem completa de mais de ~512 KB bloqueava o recetor do carro, que deixava de ler até a ligação cair. **Corrigido**: o Qonecta+ já não envia nenhuma tão grande e mantém-nas em cerca de 300 KB no máximo. | Atualize o Qonecta+. Se acontecer com o perfil «Básico» (aí o tamanho é decidido pelo Android Auto), use «Automático» ou «Carro». Se continuar, exporte o registo (secção 8). |
| Um vídeo ou um canal de TV vê-se sem som | O áudio é AC-3, E-AC-3 (Dolby Digital Plus) ou DTS, que muitos telemóveis não sabem descodificar. **Corrigido**: o Qonecta+ descodifica-o com o FFmpeg quando o telemóvel não consegue. | Atualize o Qonecta+. Se ainda aparecer «Sem som: este telemóvel não consegue descodificar o áudio…», exporte o registo (secção 8). |
| Desliga-se muitas vezes | Desligar automático do hotspot, poupança de bateria, QDLink aberto ou a aplicação de espelhamento do carro fechada. | Os cortes curtos voltam a ligar sozinhos («A voltar a ligar…»). Se forem longos ou frequentes: «Sem restrições de bateria», «Samsung: aplicações nunca suspensas», desative o desligar automático e feche o QDLink. Se continuar, exporte o registo (secção 8). |
| Notificação «Inicie (ou reinicie) o servidor do Android Auto», ou a linha «Auto» diz «À espera do servidor do Android Auto» | Arranque manual e o Android Auto não atende: o servidor está desligado (depois de reiniciar o telemóvel ou atualizar o Android Auto) ou bloqueado: uma ligação cortou-se a meio (algo se ligou e foi embora sem dizer nada, ou uma sessão caiu de repente). | Toque na notificação ou na linha: Android Auto › ⋮ › «Parar servidor» (se aparecer) e ⋮ › «Iniciar servidor da unidade principal». O Qonecta+ volta a tentar a cada 5 s e continua sozinho. |
| Notificação «O Qonecta+ não encontra o botão do servidor» | O Android Auto atualizou-se e mudou o menu ⋮ (a automatização procura-o pelo texto). | «Abrir AA» e inicie-o à mão, ou «Arranque manual». Veja [Versões do Android Auto](#versões-do-android-auto) e exporte o registo (secção 8). |
| Notificação «O Android Auto liga-se e corta ao fim de poucos segundos» | Sintoma conhecido de algumas versões novas do Android Auto (17.8). | Limpe a cache do Android Auto (Definições › Aplicações › Android Auto › Armazenamento › Limpar cache), pare e inicie o servidor, ou volte a uma versão testada ([Versões do Android Auto](#versões-do-android-auto)). |
| A acessibilidade desativa-se sozinha | O Android desativa-a ao atualizar a aplicação, ou se a aplicação fechou de repente. Alguns fabricantes também. | «Verificação» › «Ativar». Se disser «Ativada mas sem funcionar», desative-a e volte a ativá-la. Se disser «Definição restrita», «Permitir definições restritas» (secção 3). Retire as restrições de bateria. |
| O Android Auto pede no carro que olhe para o telemóvel | É a primeira vez que o Android Auto vê este «ecrã de carro», ou precisa de lhe pedir uma autorização ou confirmação. | Estacione, desbloqueie o telemóvel e aceite o que o Android Auto pedir. Normalmente só acontece uma vez. |
| O telemóvel aquece muito | Perfil «Muito alto» ou «Alto», sol direto, ecrã ligado, carregamento sem fios. | Secção 6. |
| Notificação «Servidor do Android Auto aberto · Desbloqueie o telemóvel para o fechar» | A sessão terminou com o telemóvel bloqueado e o servidor do Android Auto continua aberto. | Desbloqueie o telemóvel: o Qonecta+ fecha-o. |
| Depois de uma paragem demora muito a voltar, ou é preciso fechar e abrir a aplicação | A paragem durou mais do que «Esperar pelo carro» e o Qonecta+ fechou tudo; ao desbloquear, primeiro fecha o Android Auto («A fechar o Auto…») e depois é preciso iniciá-lo outra vez. | Suba «Esperar pelo carro» para «15 min» (Definições de imagem › Avançado) e ative a ligação automática por Bluetooth: ao voltar, o Android Auto regressa de imediato sem desbloquear. Se vir «Desbloqueie o telemóvel para iniciar o Android Auto», desbloqueie-o e aguarde: inicia sozinho, sem abrir a aplicação. |
| «A fechar o Auto…» ou «A iniciar o Auto…» não desaparece, ou a notificação «O servidor do Android Auto continua ligado · Toque para o desligar» | A automatização das definições do Android Auto não terminou (por exemplo, o telemóvel bloqueou-se a meio). | A camada desaparece sozinha ao fim de 15 s. Toque na notificação com o telemóvel desbloqueado para desligar o servidor. Se se repetir, exporte o registo (secção 8): as linhas «ciclo:» contam cada passo. |
| Os dados do carro congelam ao bloquear o telemóvel (velocidade, rota, viagem, consumo; voltam ao desbloquear) | A localização do Qonecta+ é só «durante a utilização da app» e o Android corta-lhe o GPS com o telemóvel bloqueado. O ecrã do carro e os sensores de movimento continuam; o GPS não. | «Verificação» › «Localização sempre» › «Abrir» › «Permitir sempre». No registo, «GPS: ubicación todo el tiempo sí · con el móvil bloqueado llega» confirma que já funciona. |
| A ligação automática não arranca | O nome Bluetooth não coincide, ou o Android não a deixa arrancar em segundo plano. | Reveja o texto do aviso «Ligação automática», retire as restrições de bateria ou toque na notificação «Toque para ligar o Qonecta+». |
| Não instala ou não atualiza | Play Protect, Bloqueador automático da Samsung ou uma versão com outra assinatura. | Secção 2. |

---

## 8. Exportar o registo para pedir ajuda

Se algo falhar, o registo ajuda muito a encontrar a causa. **Exporte-o logo a seguir ao problema** e, se puder, anote a
hora em que aconteceu.

1. Menu ⚙ › «Diagnóstico».
2. Toque em **«Exportar registo»**. Verá «A exportar o registo…» e depois «Guardado em Transferências/Qonecta/…».
3. Abre-se «Partilhar registo do Qonecta+»: envie-o por e-mail, Telegram, Drive ou a aplicação que quiser, ou deixe-o
   guardado.

<!-- captura: ecrã Diagnóstico com «Exportar registo» -->

**Onde fica:** `Transferências/Qonecta/Qonecta-log-AAAAMMDD-HHMMSS.zip`. No Android 9 ou anterior fica na pasta da
aplicação (`Android/data/com.headqlink.app/files/exports/`) e o aviso indica o caminho exato.

**O que tem o ZIP**

| Ficheiro | Conteúdo |
|---|---|
| `resumen.txt` | Versão da aplicação, modelo do telemóvel e versão do Android, as suas definições, ligação e motor, estado atual, interfaces de rede, últimas sessões e a lista de ficheiros incluídos (em espanhol). |
| `logs/` | O registo completo, com `sessions.csv` (uma linha por sessão com o carro). |
| `car/`, `perf/`, `logcat/`, `crash/` | Diário do carro, desempenho, registo do sistema da aplicação e encerramentos inesperados (os mais recentes). |

**Privacidade do registo**

- **Inclui:** identificadores do carro (CarUUID, ProjectID), endereços IP, nomes de rede, modelo do telemóvel e as suas
  definições.
- **Não inclui:** as suas viagens com GPS (`trips/` nunca é exportado), coordenadas nem destinos, nem capturas de ecrã.
  Os registos de versões anteriores podiam ter alguma localização.
- **Nada é enviado sozinho:** decide com quem o partilha. Melhor em privado, sem o publicar aberto.

Pode pedir ajuda na página do projeto no GitHub: [CharlysEV/qonecta](https://github.com/CharlysEV/qonecta).

---

## 9. Segurança, privacidade e aviso legal

### Autorizações e para que servem

| Autorização | Para quê | Quando |
|---|---|---|
| Acessibilidade «Qonecta+ tátil» | Iniciar e parar o servidor do Android Auto tocando no menu de programador dele, e receber os toques do carro. **Está limitada ao Android Auto:** não vê outras aplicações. | Android Auto 17.4 ou superior |
| Dispositivos Wi-Fi próximos (ou Localização no Android 12 ou anterior) | Entrar na rede Wi-Fi Direct do carro. | Só com «Wi-Fi Direct» |
| Notificações | Ver o estado da ligação e os avisos. | Sempre (recomendado) |
| Bluetooth (dispositivos próximos) | Reconhecer o Bluetooth do carro. | Só com a ligação automática |
| Sem restrições de bateria | Continuar a funcionar com o ecrã desligado. | Recomendado |
| Apresentar sobre outras aplicações | Abrir o Android Auto com o telemóvel em segundo plano. | Opcional |
| Fotos, vídeos, música e localização | Galeria, a sua música e painéis de condução. | Opcional, «Auto estendido» |
| Localização sempre | Que os painéis de «Carro» continuem com o telemóvel bloqueado. Só se usa com a ligação em curso ou os ecrãs «Carro» abertos. | Recomendado, «Auto estendido» |
| Microfone | «Falar» em «Procurar destino»: entende-o o reconhecimento de voz do telemóvel. | Opcional, «Auto estendido» |
| Internet | Serviços do «Auto estendido» (OpenStreetMap, OSRM, Open-Meteo, radio-browser.info), a procura de destinos (Photon e a pesquisa de moradas do Android, da Google: recebem o que escreve), o mapa das viagens (mosaicos do OpenStreetMap), as suas listas de TV e rádio e, se a configurar, a nuvem da Leapmotor (dados reais do carro, só de leitura). | Só essas funções |

- O Qonecta+ **não envia telemetria** nem tem anúncios.
- **Não partilha o GPS** com o Android Auto por predefinição.
- Os serviços internos não estão abertos a outras aplicações.
- O APK declara outras autorizações herdadas do Open Headunit. O Qonecta+ não as pede durante a configuração; o
  microfone só se usa para «Falar» na procura (se não estiver autorizado, o carro diz como o autorizar).
- Os **destinos recentes** da procura e os **percursos das viagens** ficam só no telemóvel (o registo não leva nem
  destinos nem posições).

> [!IMPORTANT]
> **O servidor do Android Auto.** Com o Android Auto 17.4 ou superior, o Qonecta+ liga o «servidor de unidade
> principal» do modo de programador do Android Auto. Enquanto está ligado, escuta em todas as redes do telemóvel, por
> isso **o Qonecta+ desliga-o quando termina**: ao tocar em «Desligar» ou quando acaba «Esperar pelo carro» (no
> máximo 15 minutos sem carro, com o Android Auto em pausa e a ocupar o servidor). Com o telemóvel bloqueado não o
> consegue desligar, e deixa-o em espera até o desbloquear («Auto em espera até desbloquear o telemóvel…»).
> **Desbloqueie o telemóvel depois de cada viagem.**
>
> Com o arranque manual (sem acessibilidade), o Qonecta+ não o consegue desligar: no fim fecha o Android Auto, mas o
> servidor continua ligado (é isso que deixa começar a viagem seguinte sem mexer em nada). **Pare-o** (Android Auto ›
> ⋮ › «Parar servidor da unidade principal») se não o for usar, sobretudo numa Wi-Fi pública.

**Quando não o usar:**

- Toque em «Desligar» se abriu o Qonecta+ fora do carro: começa a ligar sozinho quando se abre.
- Desligue o hotspot.
- Desative «Ligar ao detetar o Bluetooth do carro» se não quiser que arranque sozinho.
- Se deixar de o usar durante uns tempos, desative a acessibilidade «Qonecta+ tátil» e, se quiser, saia do modo de
  programador do Android Auto.

### Aviso legal

- **O software é fornecido «TAL COMO ESTÁ», SEM GARANTIAS de qualquer tipo.** É experimental, usa um protocolo não
  documentado e pode falhar ou deixar de funcionar a qualquer momento.
- **Os autores não se responsabilizam** por danos de qualquer tipo: acidentes, lesões, danos no carro, no telemóvel ou
  a terceiros, perda de dados, multas, perda de garantias ou incumprimento de condições de terceiros. Quem o usa fá-lo
  **por sua conta e risco**.
- **Não o use enquanto conduz.** O condutor é o único responsável por cumprir o código da estrada. Não veja vídeos, TV,
  páginas web nem jogos com o carro em andamento.
- O Qonecta+ **não é afiliado, apoiado nem patrocinado** pela Leapmotor, Google, Neusoft, Open Headunit nem por qualquer
  outra empresa ou projeto. Leapmotor, C10, Android Auto e QDLink são marcas dos respetivos proprietários.

### Licença e créditos

- **O Qonecta+ é de [CharlysEV](https://github.com/CharlysEV)** (Copyright © 2026 CharlysEV).
- Licença **[GNU AGPL-3.0](LICENSE)**. Tem direito a obter o código-fonte: está em
  [github.com/CharlysEV/qonecta](https://github.com/CharlysEV/qonecta). As secções 15 e 16 da licença (ausência de
  garantia e limitação de responsabilidade) também se aplicam.
- Baseado no **[headqlink](https://github.com/ryazrm/headqlink)** de **ryazrm**, que por sua vez parte do
  **[Open Headunit](https://github.com/andreknieriem/open-headunit)** de **André Rinas (andreknieriem)**, e do trabalho
  original de **Michael Reid** ([aviso de copyright](COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt)). O Qonecta+ é um projeto
  independente, sem relação com o HeadQLink, o Open Headunit nem os seus autores.
- Motor de protocolo **QDAuto**: [CharlysEV/qdauto](https://github.com/CharlysEV/qdauto).
- Dados reais do carro (conta Leapmotor): o protocolo, portado do **[LMB10](https://github.com/txurtxil/LPB10)**, de
  **txurtxil** (GPL-3.0); as ordens do widget «Carro» e o consumo semanal, segundo
  **[leapmotor-api](https://github.com/markoceri/leapmotor-api)**, de **markoceri**; o depósito do REEV e o histórico de
  viagens, segundo **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)**, de **ProtossBlaster** (ambos
  AGPL-3.0).
- Carro 3D: **[three.js](https://threejs.org)** (MIT) e o modelo «LEAPMOTORS C10», de **vinishows-1753d1** (CC BY 4.0,
  modificado). Mapas: **[Leaflet](https://leafletjs.com)** (BSD 2-Clause).
- Dados online: mapas, estradas e carregadores © colaboradores do **OpenStreetMap** (ODbL), através do Overpass, OSRM,
  Photon (komoot) e Nominatim; tempo e altitude da **Open-Meteo.com** (CC BY 4.0) e Open Topo Data; carregadores em
  Espanha do registo do MITECO publicado pela DGT e na Alemanha do Ladesäulenregister da **Bundesnetzagentur**
  (CC BY 4.0) e na Suíça do **Serviço Federal de Energia** (ich-tanke-strom.ch, dados abertos); rádio do **radio-browser.info**; lugares do Guia da estrada da **Wikipedia** (CC BY-SA); letras do
  Karaoke do **LRCLIB**.
- Emuladores: Nestopia, halfNES, bsnes, ClownMDEmu e PCSX ReARMed, cada um com a sua licença. Tudo no
  [NOTICE](NOTICE).
