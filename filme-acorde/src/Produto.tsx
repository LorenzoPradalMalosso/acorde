import { AbsoluteFill } from "remotion";
import { cenas, gestos } from "./montagem.json";
import {
  Apertura,
  Aparelho,
  centro,
  corte,
  CreditoDados,
  Cursor,
  Desktop,
  mistura,
  plano,
  posição,
  Recorte,
  Tela,
  TelaMobile,
  Titulo,
  Toque,
  useSegundo,
} from "./movimento";
import type { Rect } from "./movimento";

export function Energia() {
  const t = useSegundo();
  const entra = plano(t, 0, 0.72, corte);
  const aproxima = plano(t, 1.8, 3.05);
  const salva = gestos.salvarEnergia;
  const recompõe = plano(t, salva + 0.22, salva + 1.35);
  const formulário = t < salva + 0.1;
  const consumo = posição("energia", "consumo");
  const [bx, by] = centro(posição("energia", "salvar"));
  const marcha = plano(t, salva - 1.23, salva - 0.04);
  const digita = plano(t, 2.15, 2.92);
  const cursor =
    plano(t, salva - 1.23, salva - 0.92) *
    (1 - plano(t, salva + 0.14, salva + 0.42));
  const resultado = plano(t, salva + 0.2, salva + 0.68);
  return (
    <Apertura progress={entra} className="papel ambiente">
      <div
        className="sulco"
        style={{ top: 708, scale: `${entra} 1`, transformOrigin: "left" }}
      />
      <div
        className="sobretitulo"
        style={{ left: 111, top: 355, opacity: plano(t, 0.38, 1.05) }}
      >
        Energia elétrica
      </div>
      <Titulo t={t} start={0.45} style={{ left: 105, top: 406 }}>
        Da fatura.
      </Titulo>
      <CreditoDados />
      <Desktop
        view={{
          x: 575 + 180 * (1 - entra) - 85 * aproxima + 46 * recompõe,
          y: 168 - 140 * aproxima + 91 * recompõe,
          scale: 1.05 + 0.24 * aproxima - 0.14 * recompõe,
        }}
      >
        <Tela nome={formulário ? "energia-vazia" : "energia-salva"} />
        {formulário && (
          <Recorte
            nome="energia"
            rect={consumo}
            style={{
              left: consumo[0],
              top: consumo[1],
              clipPath: `inset(0 ${100 - 100 * digita}% 0 0)`,
            }}
          />
        )}
        <Cursor
          t={t}
          click={salva}
          x={mistura(bx + 160, bx, marcha)}
          y={mistura(by + 144, by, marcha)}
          opacity={cursor}
        />
      </Desktop>
      <div
        className="foco-valor fundo-claro"
        style={{
          left: 107,
          top: 550,
          opacity:
            plano(t, 2.2, 2.91) * (1 - plano(t, salva - 0.06, salva + 0.2)),
          translate: `0 ${(1 - plano(t, 2.2, 2.91)) * 20}px`,
        }}
      >
        1.250<small>kWh de consumo</small>
      </div>
      <div
        className="foco-valor fundo-claro"
        style={{
          left: 107,
          top: 550,
          opacity: resultado,
          translate: `0 ${(1 - resultado) * 20}px`,
        }}
      >
        125<small>kg CO₂e estimados</small>
      </div>
    </Apertura>
  );
}

export function Mobilidade() {
  const t = useSegundo();
  const entra = plano(t, 0, 0.69, corte);
  const avanço = plano(t, 1.41, 2.54);
  const recua = plano(t, 3.91, 4.94);
  const salvo = gestos.salvarTrajeto;
  const fim = plano(t, 6.46, 7.73);
  const aparece = plano(t, salvo + 0.17, salvo + 0.78);
  const [sx, sy] = centro(posição("trajeto", "enviar"));
  const desloca = plano(t, 1.71, 2.34);
  const dias = plano(t, 2.87, 3.42);
  return (
    <AbsoluteFill className="hortelã ambiente" style={{ isolation: "isolate" }}>
      <div
        className="campo-trajeto"
        style={{
          opacity: entra,
          translate: `${-41 * (1 - entra) + 17 * avanço}px 0`,
        }}
        aria-hidden="true"
      >
        {Array.from({ length: 31 }, (_, i) => (
          <i key={i} style={{ left: 27 * i, height: i % 5 === 0 ? 25 : 9 }} />
        ))}
      </div>
      <div
        className="sobretitulo"
        style={{ left: 1104, top: 338, opacity: plano(t, 0.38, 1.03) }}
      >
        Mobilidade
      </div>
      <Titulo t={t} start={0.45} style={{ left: 1097, top: 392 }}>
        Ao trajeto.
      </Titulo>
      <div
        className="foco-valor fundo-claro"
        style={{
          left: 1094,
          top: 540,
          opacity: aparece,
          translate: `0 ${(1 - aparece) * 22}px`,
        }}
      >
        22,5<small>kg CO₂e estimados</small>
      </div>
      <Aparelho
        view={{
          x: 501 - 81 * avanço + 132 * recua + 52 * fim,
          y: 75 - 64 * avanço + 68 * recua - 18 * fim,
          scale: 1.04 + 0.16 * avanço - 0.14 * recua,
        }}
      >
        <TelaMobile
          nome={t >= salvo + 0.12 ? "trajeto-salvo" : "trajeto-vazio"}
        />
        {t < salvo + 0.12 && (
          <>
            <TelaMobile
              nome="trajeto"
              style={{
                clipPath: `inset(320px ${430 * (1 - desloca)}px 499px 0)`,
              }}
            />
            <TelaMobile
              nome="trajeto"
              style={{ clipPath: `inset(391px ${430 * (1 - dias)}px 427px 0)` }}
            />
            <Toque x={sx} y={sy} t={t} hit={salvo} />
          </>
        )}
      </Aparelho>
      <CreditoDados />
    </AbsoluteFill>
  );
}

export function Indicadores() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.79, corte);
  const aproxima = plano(t, 3.91, 4.82, corte);
  const graficos = posição("dashboard", "graficos");
  const curvaRect = posição("dashboard", "curva");
  const curva = plano(t, 4.5, 5.66);
  return (
    <Apertura progress={entrada} lateral="baixo" className="papel ambiente">
      <div
        className="sobretitulo"
        style={{ left: 111, top: 82, opacity: plano(t, 0.37, 1.08) }}
      >
        Meses depois · Gestor
      </div>
      <Titulo t={t} start={0.56} style={{ left: 105, top: 124 }}>
        Emissões por fonte.
      </Titulo>
      <div
        className="sobretitulo"
        style={{ right: 112, top: 176, opacity: plano(t, 1.02, 1.91) }}
      >
        Cobertura parcial
      </div>
      <Desktop
        view={{
          x: 112 - 110 * aproxima,
          y: 264 + 140 * (1 - entrada) + 81 * aproxima,
          scale: 1.17 + 0.07 * aproxima,
        }}
      >
        <Tela nome="dashboard" height={1120} />
      </Desktop>
      <div
        className="janela-graficos"
        style={{ clipPath: `inset(${(1 - aproxima) * 100}% 0 0 0)` }}
      >
        <div
          className="enquadramento"
          style={{ left: 106, top: 147 - 52 * aproxima, scale: 1.54 }}
        >
          <Recorte
            nome="dashboard"
            rect={graficos}
            height={1120}
            className="ficha-graficos"
          />
          {curva < 1 && (
            <div
              style={{
                position: "absolute",
                left: curvaRect[0] - graficos[0],
                top: curvaRect[1] - graficos[1],
                width: curvaRect[2],
                height: curvaRect[3],
                background: "white",
              }}
            >
              <Recorte
                nome="dashboard"
                rect={curvaRect}
                height={1120}
                style={{ clipPath: `inset(0 ${(1 - curva) * 100}% 0 0)` }}
              />
            </div>
          )}
        </div>
      </div>
      <div className="faixa-dados">
        <CreditoDados />
      </div>
    </Apertura>
  );
}

export function Histórico() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.72, corte);
  const aproxima = plano(t, 1.05, 2.44);
  const tabela = posição("historico", "tabela");
  const [rx, ry, largura, altura] = posição("historico", "recentes");
  const rect: Rect = [tabela[0], tabela[1] - 69, tabela[2], 354];
  const x = 142 + (1 - entrada) * 160 - 34 * aproxima;
  const y = 344 - 29 * aproxima;
  const scale = 1.45 + 0.095 * aproxima;
  const destaque = plano(t, 2.17, 2.89) * (1 - plano(t, 4.63, 5.15));
  return (
    <Apertura progress={entrada} className="papel ambiente">
      <div
        className="sobretitulo"
        style={{ top: 106, left: 111, opacity: plano(t, 0.39, 1.0) }}
      >
        Histórico · Estúdio Horizonte
      </div>
      <Titulo t={t} start={0.48} style={{ left: 105, top: 153 }}>
        Os dois registros, lado a lado.
      </Titulo>
      <Recorte
        nome="historico"
        rect={rect}
        className="ficha-historico"
        style={{ left: x, top: y, scale, transformOrigin: "0 0" }}
      />
      <div
        className="contorno-campo"
        style={{
          left: x + (rx - rect[0]) * scale,
          top: y + (ry - rect[1]) * scale,
          width: largura * scale,
          height: altura * scale * 2,
          opacity: destaque,
        }}
      />
      <CreditoDados />
    </Apertura>
  );
}

export function PlanoDeAção() {
  const t = useSegundo();
  const entra = plano(t, 0, 0.7, corte);
  const abre = gestos.novaAcao;
  const cria = gestos.atribuirAcao;
  const aproxima = plano(t, abre + 0.09, abre + 1.14);
  const recua = plano(t, cria + 0.15, cria + 1.03);
  const [ax, ay] = centro(posição("meta", "acao"));
  const [cx, cy] = centro(posição("atribuir", "criar"));
  const moveMeta = plano(t, abre - 1.09, abre);
  const moveCria = plano(t, cria - 1.1, cria);
  const gestoMeta =
    plano(t, abre - 1.19, abre - 0.84) *
    (1 - plano(t, abre + 0.09, abre + 0.3));
  const gestoCria =
    plano(t, cria - 1.2, cria - 0.85) *
    (1 - plano(t, cria + 0.07, cria + 0.37));
  const modal = t >= abre + 0.1 && t < cria + 0.1;
  const detalhe = posição("atribuir", "responsavel");
  const aro = plano(t, 4.16, 4.71) * (1 - plano(t, 6.64, 7.15));
  const pronto = plano(t, cria + 0.13, cria + 0.62);
  const desaparece = plano(t, abre - 0.15, abre + 0.18);
  return (
    <Apertura progress={entra} lateral="direita" className="estudio ambiente">
      <div
        className="sobretitulo"
        style={{
          left: 111,
          top: 147,
          opacity: plano(t, 0.43, 0.95) * (1 - desaparece),
          color: "var(--acorde-accent)",
        }}
      >
        Metas e ações
      </div>
      <Titulo
        t={t}
        start={0.3}
        style={{ left: 106, top: 200, opacity: 1 - desaparece }}
      >
        Da leitura à decisão.
      </Titulo>
      <Desktop
        view={{
          x: 111 + 95 * (1 - entra) - 376 * aproxima + 376 * recua,
          y: 328 - 496 * aproxima + 400 * recua,
          scale: 1.16 + 0.56 * aproxima - 0.56 * recua,
        }}
      >
        <Tela
          nome={t < abre + 0.1 ? "meta" : modal ? "atribuir" : "atribuida"}
        />
        {modal && (
          <div
            className="halo-responsavel"
            style={{
              left: detalhe[0] - 2,
              top: detalhe[1] - 2,
              width: detalhe[2] + 4,
              height: detalhe[3] + 4,
              opacity: aro,
            }}
          />
        )}
        <Cursor
          t={t}
          click={abre}
          x={mixX(ax, moveMeta)}
          y={mistura(ay - 111, ay, moveMeta)}
          opacity={gestoMeta}
        />
        <Cursor
          t={t}
          click={cria}
          x={mixX(cx, moveCria)}
          y={mistura(cy - 76, cy, moveCria)}
          opacity={gestoCria}
        />
      </Desktop>
      <div
        className="faixa-dados escura"
        style={{ opacity: 1 - aproxima + recua }}
      >
        <CreditoDados className="claro" />
      </div>
      <div
        className="trilho-transferencia"
        style={{ opacity: pronto, scale: `${plano(t, 9.1, 10.7)} 1` }}
      />
    </Apertura>
  );
}

const mixX = (x: number, p: number) => mistura(x + 106, x, p);

export function AçãoMobile() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.76, corte);
  const busca = gestos.buscarAcao;
  const abre = gestos.abrirAcao;
  const inicia = gestos.iniciarAcao;
  const avança = plano(t, abre + 0.12, 3.12);
  const andamento = plano(t, inicia + 0.19, inicia + 1.13);
  const saída = cenas.fecho - cenas.acao;
  const fecha = plano(t, saída - 0.14, saída + 0.72, corte);
  const [ax, ay] = centro(posição("acoes-mobile", "acao"));
  const [bx, by] = centro(posição("acoes-vazias", "atualizar"));
  const [tx, ty] = centro(posição("acao-planejada", "iniciar"));
  const linha = posição("atribuida", "linha");
  const corteWeb: Rect = [linha[0], linha[1] - 1, linha[2] - 341, linha[3] + 2];
  const lista = t < abre + 0.12;
  const iniciada = t >= inicia + 0.13;
  return (
    <AbsoluteFill
      style={{
        clipPath: `inset(${fecha * 52}% 0 ${fecha * 52}% 0)`,
        opacity: 1 - fecha,
      }}
    >
      <Apertura
        progress={entrada}
        lateral="esquerda"
        className="hortelã ambiente"
      >
        <div
          className="sobretitulo"
          style={{ left: 111, top: 203, opacity: plano(t, 0.36, 1.09) }}
        >
          Minhas ações · Mobile
        </div>
        <Titulo
          t={t}
          start={busca + 0.2}
          style={{
            left: 105,
            top: 253,
            opacity: 1 - plano(t, inicia + 0.04, inicia + 0.3),
          }}
        >
          A ação chega à Marina.
        </Titulo>
        {t > inicia + 0.33 && (
          <Titulo t={t} start={inicia + 0.33} style={{ left: 105, top: 253 }}>
            Em andamento.
          </Titulo>
        )}
        <Recorte
          nome="atribuida"
          rect={corteWeb}
          className="ficha-acao"
          style={{
            left: 109,
            top: 446,
            scale: 1.18,
            transformOrigin: "0 0",
            opacity: (1 - andamento) * plano(t, 0.25, 0.89),
          }}
        />
        <div
          className="regua-equipe"
          style={{ left: 110, bottom: 276, scale: `${plano(t, 0.54, 1.76)} 1` }}
        />
        <Aparelho
          view={{
            x: 1318 + 138 * (1 - entrada) - 59 * avança + 25 * andamento,
            y: 64 - 19 * avança,
            scale: 1.04 + 0.058 * avança,
          }}
        >
          <TelaMobile
            nome={
              t < busca + 0.13
                ? "acoes-vazias"
                : lista
                  ? "acoes-mobile"
                  : iniciada
                    ? "acao-andamento"
                    : "acao-planejada"
            }
          />
          <Toque x={bx} y={by} t={t} hit={busca} />
          <Toque x={ax} y={ay} t={t} hit={abre} />
          <Toque x={tx} y={ty} t={t} hit={inicia} />
        </Aparelho>
        <CreditoDados />
      </Apertura>
    </AbsoluteFill>
  );
}
