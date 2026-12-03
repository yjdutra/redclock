<p align="center">
  <img src="docs/capa.png" alt="Relógio Vermelho: widget de relógio para Android" width="100%">
</p>

# Relógio Vermelho

Widget de relógio para a tela inicial do Android. À esquerda, um relógio analógico
vermelho com ponteiros de verdade (inclusive o de segundos); à direita, o horário em
algarismos **ou** por extenso, com a data logo abaixo, tudo em Cormorant Garamond Italic.
O corpo é uma pílula, e um toque abre o app de relógio do aparelho.

Feito em Java puro, sem dependências, com foco em visual caprichado, leitura fácil e
pouco consumo de bateria.

<p align="center">
  <img src="docs/widget-algarismos.png" alt="Widget 3×1 com o horário em algarismos" width="49%">
  <img src="docs/widget-extenso.png" alt="Widget 3×1 com o horário por extenso" width="49%">
</p>
<p align="center">
  <img src="docs/widget-4x2.png" alt="Widget maior, com dia da semana e data completa" width="70%">
</p>

## Recursos

- **Algarismos ou por extenso**: `22:04` ou "Vinte e duas e quatro", em português ou
  inglês, conforme o idioma do aparelho. Em 12h o extenso inclui o período ("da manhã",
  "da noite"…) e trata meia-noite, meio-dia e "e meia".
- **Ponteiros reais**: `AnalogClock` do sistema, que anda sozinho, segundos inclusive.
- **Se ajusta ao tamanho**: entra como 3×1 e vai de 150×50 dp a 440×280 dp. Numa linha
  aparecem horário e data curta; com mais altura entram o dia da semana e a data completa.
- **Tipografia**: Cormorant Garamond Italic com algarismos alinhados, o bloco de texto
  centrado no relógio e uma linha branca suave entre horário e data.
- **Opções por widget**: cada instância na tela tem as suas.

| Opção | Valores | Padrão |
|---|---|---|
| Horário | algarismos / por extenso | algarismos |
| Formato | do sistema / 24h / 12h | do sistema |
| Mostrar a data | sim / não | sim |
| Ponteiro de segundos | sim / não | sim |

<p align="center">
  <img src="docs/tela-inicial.png" alt="Tela inicial com três tamanhos do widget" width="32%">
  &nbsp;&nbsp;
  <img src="docs/opcoes.png" alt="Tela de opções do widget" width="32%">
</p>

## Instalar

Baixe o APK em [Releases](../../releases) e instale no aparelho, ou use o adb:

```
adb install -r relogio-vermelho-2.2.apk
```

Depois segure um espaço vazio na tela inicial → **Widgets** → **Relógio Vermelho**. Ou
abra o app e toque em **Adicionar à tela inicial**. Para mudar as opções, segure o widget
e toque no ícone de ajustes.

Requer Android 10 (API 29) ou mais novo. O APK é assinado com a chave de debug, então o
Android pode pedir permissão para instalar de fonte desconhecida.

## Compilar

```
./gradlew assembleRelease
```

O APK sai em `app/build/outputs/apk/release/app-release.apk`. minSdk 29, targetSdk 35,
JDK 17, sem dependências externas.

## Como funciona

- **Texto desenhado como imagem.** O launcher monta o widget num contexto restrito em
  que o `TextView` ignora fontes de `res/font` e cai na Roboto, em qualquer versão do
  Android. Por isso `fontFamily="@font/..."` e `TextClock` não servem aqui. O app desenha
  dia da semana, horário, linha e data num bitmap (`TextArt`) e entrega como imagem.
  O bitmap é `ALPHA_8` (1 byte por pixel, ~200 KB num 3×1) e ganha a cor branca por um
  filtro no `ImageView`. O tamanho do horário encolhe até caber, como o autosize.
  Cuidado ao testar: na prévia dentro do próprio app a fonte aparece, porque ali o
  contexto não é restrito. Só a tela inicial mostra o resultado real.
- **Centralização ótica.** O bloco de texto é posicionado pelo desenho das letras (do
  topo das maiúsculas à linha de base), não pela caixa da fonte, e por isso fica no meio
  do relógio.
- **Atualização.** Um alarme `RTC`, que não acorda o aparelho, redesenha o texto no
  início de cada minuto. Com a tela apagada o alarme fica retido e só dispara quando o
  aparelho acorda, sem gasto de bateria à toa. Efeitos colaterais: ao acender a tela, o
  minuto anterior pode aparecer por um instante; e se o sistema puser o app em
  "suspensão profunda", o texto para de andar (os ponteiros seguem).
- **Tamanho.** O relógio acompanha a altura do widget, lida de `OPTION_APPWIDGET_SIZES`
  na orientação atual. Abaixo de 145 dp de altura o layout fica compacto; abaixo de 78 dp
  a data some. A margem esquerda acompanha o raio da pílula para o relógio ficar
  concêntrico com a ponta.
- **Pílula.** O fundo é um `layer-list` com cantos de 999 dp: o `GradientDrawable` limita
  o raio à metade da altura, o que dá o formato de pílula em qualquer tamanho.
- **Toque.** Abre quem responde por `ACTION_SHOW_ALARMS`; se ninguém responder, tenta os
  apps de relógio conhecidos (Samsung, Google etc.).

## Arte e design

Tudo em `design/`, gerado com Python e Chrome headless:

- `gen.py` gera os SVGs do mostrador e dos ponteiros; os PNGs vão para
  `app/src/main/res/drawable-nodpi/`:
  ```
  cd design && python3 gen.py && for n in dial hand_hour hand_minute hand_second; do google-chrome --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 --force-device-scale-factor=1.25 --window-size=512,512 --screenshot=png/$n.png "file://$PWD/svg/$n.svg"; done
  ```
- `preview_single.html` gera a prévia do seletor de widgets (`widget_preview.png`):
  ```
  cd design && google-chrome --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --virtual-time-budget=3000 --default-background-color=00000000 --force-device-scale-factor=2 --window-size=320,140 --screenshot=png/widget_preview.png "file://$PWD/preview_single.html"
  ```
- `fontes.html` compara as fontes candidatas no tamanho real de um widget 3×1
  (406×98 dp num Galaxy A17, com a escala de 0,833 do One UI):
  ```
  cd design && google-chrome --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --virtual-time-budget=4000 --force-device-scale-factor=2.34375 --window-size=858,900 --screenshot=png/fontes.png "file://$PWD/fontes.html"
  ```
- `hero.html` gera a capa deste README (`docs/capa.png`), com prints do emulador:
  ```
  cd design && google-chrome --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --virtual-time-budget=3000 --force-device-scale-factor=1 --window-size=1600,820 --screenshot=../docs/capa.png "file://$PWD/hero.html"
  ```

<details>
<summary>Comparação de fontes que levou à Cormorant</summary>
<p align="center"><img src="design/png/fontes.png" alt="Seis fontes candidatas no widget" width="100%"></p>
</details>

## Licença

Código sob a [licença MIT](LICENSE). A fonte Cormorant Garamond é da Cormorant Project
e está sob a SIL Open Font License 1.1 (texto em `app/src/main/assets/`); as outras
fontes em `design/fonts/` também são OFL, do Google Fonts.
