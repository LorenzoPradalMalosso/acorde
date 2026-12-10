# Acorde · A medida da operação

Filme de produto em português brasileiro. **1min28s · 1920 × 1080 · 60 FPS · 5.280 quadros.** Trilha estéreo original e efeitos sincronizados, sem narração.

## Prévia e exportação

Execute os comandos abaixo na pasta `filme-acorde` com Node.js 24.

```sh
npm ci
npm run dev
```

Abra a composição **Acorde** no Remotion Studio. Ative a repetição para conferir a passagem da assinatura de volta à abertura. Fontes, telas e trilha estão nesta pasta. A prévia funciona com os aplicativos Acorde desligados.

Quando quiser exportar, execute manualmente `npm run render`. O comando grava `out/acorde-1080p60.mp4` em H.264 com áudio AAC. A repetição é controlada pelo player de destino. [Remotion Studio](https://www.remotion.dev/docs/studio) · [Opções de exportação](https://www.remotion.dev/docs/cli/render)

## Montagem

Duas fitas representam as fontes que o filme acompanha. Elas se comprimem na abertura, se separam quando o Acorde entra e voltam à mesma posição depois da assinatura. A afirmação da abertura sobre aquecimento e ondas de calor se apoia na síntese do AR6. [IPCC](https://www.ipcc.ch/report/ar6/syr/summary-for-policymakers/)

| Entrada  | Quadro | Ação                                              |
| -------- | -----: | ------------------------------------------------- |
| 00:00.00 |      0 | Emissões e aquecimento                            |
| 00:06.50 |    390 | A proposta do Acorde                              |
| 00:13.00 |    780 | Cadastro do Estúdio Horizonte                     |
| 00:18.50 |  1.110 | Cadastro de Marina Costa pelo gestor              |
| 00:24.00 |  1.440 | Login da colaboradora na Web                      |
| 00:28.00 |  1.680 | Meses depois, dashboard do gestor                 |
| 00:35.50 |  2.130 | Registro de energia                               |
| 00:44.00 |  2.640 | Login de Marina no Mobile                         |
| 00:49.00 |  2.940 | Registro de deslocamento                          |
| 00:57.00 |  3.420 | Os dois registros no histórico                    |
| 01:02.50 |  3.750 | Meta de mobilidade e ação atribuída               |
| 01:13.50 |  4.410 | Marina atualiza a lista e inicia a ação no Mobile |
| 01:21.75 |  4.905 | Benefício, logotipo e “Gestão em sintonia.”       |

As entradas incluem o início das transições. [montagem.json](src/montagem.json) reúne duração, entradas e gestos para alinhar a composição e os efeitos sonoros. A trilha usa 44 compassos a 120 BPM. `node scripts/compor.mjs` recria a trilha e a textura.

## Origem das telas e dos dados

As telas vêm do React Web e do Flutter no Chrome, com o código do Acorde em `ee56c9e`. A captura intercepta a API localmente e reutiliza a mesma organização fictícia, o mesmo e-mail e a mesma ação entre as sessões. A passagem **“Meses depois”** introduz o dashboard com três meses de dados fictícios e um total de **329 kg CO₂e**. Os registros de novembro reaparecem no histórico com **125 kg CO₂e** de energia e **22,5 kg CO₂e** de deslocamento. O filme indica a cobertura parcial e mostra a ação em andamento como estado operacional.

O SVG de assinatura e os tokens vêm do Brand Kit. Manrope e Inter são as fontes locais da aplicação, incluídas com as licenças OFL. [Guia da marca](../assets/branding/Acorde_Brand_Kit/documentacao/GUIA_DA_MARCA.md)

Para recapturar as telas, use Chrome e os builds locais da Web e do Flutter. O build Flutter deve usar `--dart-define=ACORDE_API_URL=http://127.0.0.1:4219`. Passe os diretórios de build para `node scripts/capturar-telas.mjs <frontend/dist> <mobile/build/web>`. O roteiro registra as interações e publica os PNGs e as coordenadas após concluir o percurso. Nesta captura, a restrição do Dart foi ajustada na cópia temporária do Mobile para usar o SDK local 3.12.2.

## Revisão

`npm run lint` valida o código. `npm run build` prepara o bundle do Studio. `npm run review` grava quadros de inspeção e a folha de contato em `out/revisao`. Passe números de quadros depois de `--` para examinar um corte. Quando recebe os quadros 0 e 5.279, o roteiro compara as duas imagens.

A revisão deu mais tempo às confirmações de cadastro e aos dois registros no histórico. Na volta ao Mobile, o filme mostra a atualização da lista antes de abrir a ação. A mixagem foi conferida por medição.
