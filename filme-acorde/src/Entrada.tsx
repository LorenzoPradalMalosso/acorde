import {
  Apertura,
  Aparelho,
  centro,
  corte,
  Cursor,
  mistura,
  plano,
  posição,
  Recorte,
  TelaMobile,
  Titulo,
  Toque,
  useSegundo,
} from "./movimento";
import type { Rect } from "./movimento";
import { gestos } from "./montagem.json";

function CliqueNoRecorte({
  tela,
  alvo,
  rect,
  x,
  y,
  scale,
  t,
  instante,
}: {
  tela: string;
  alvo: string;
  rect: Rect;
  x: number;
  y: number;
  scale: number;
  t: number;
  instante: number;
}) {
  const [cx, cy] = centro(posição(tela, alvo));
  const avance = plano(t, instante - 1, instante);
  return (
    <Cursor
      t={t}
      click={instante}
      x={x + (cx - rect[0]) * scale + 96 * (1 - avance)}
      y={y + (cy - rect[1]) * scale + 83 * (1 - avance)}
      opacity={
        plano(t, instante - 0.92, instante - 0.67) *
        (1 - plano(t, instante + 0.12, instante + 0.35))
      }
    />
  );
}

export function CadastroEmpresa() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.78, corte);
  const cria = gestos.criarEmpresa;
  const criada = t >= cria + 0.12;
  const preenchido = plano(t, 0.77, 2.84);
  const rect = posição("empresa", "formulario");
  const x = 1043 + 118 * (1 - entrada);
  const y = 59 + 64 * (1 - entrada);
  const scale = 1.25;
  const destaque = plano(t, 1.26, 1.76) * (1 - plano(t, 3.0, 3.4));
  const nome = posição("empresa", "nome");
  const confirmação = plano(t, cria + 0.09, cria + 0.58);
  return (
    <Apertura progress={entrada} className="estudio ambiente">
      <div className="marcas-roteiro" aria-hidden="true" />
      <div
        className="sobretitulo"
        style={{ left: 110, top: 307, opacity: plano(t, 0.42, 1.22) }}
      >
        Cadastro da empresa
      </div>
      <Titulo
        t={t}
        start={0.48}
        className="titulo-retrato"
        style={{ left: 104, top: 371 }}
      >
        Estúdio
        <br />
        Horizonte.
      </Titulo>
      {criada ? (
        <Recorte
          nome="empresa-criada"
          rect={posição("empresa-criada", "formulario")}
          className="ficha-cadastro"
          style={{
            left: x,
            top: mistura(60, 184, confirmação),
            scale,
            transformOrigin: "0 0",
          }}
        />
      ) : (
        <>
          <Recorte
            nome="empresa-vazia"
            rect={rect}
            className="ficha-cadastro"
            style={{ left: x, top: y, scale, transformOrigin: "0 0" }}
          />
          <Recorte
            nome="empresa"
            rect={rect}
            className="ficha-cadastro"
            style={{
              left: x,
              top: y,
              scale,
              transformOrigin: "0 0",
              clipPath: `inset(0 0 ${100 * (1 - preenchido)}% 0)`,
            }}
          />
          <div
            className="contorno-campo"
            style={{
              left: x + (nome[0] - rect[0]) * scale,
              top: y + (nome[1] - rect[1]) * scale,
              width: nome[2] * scale,
              height: nome[3] * scale,
              opacity: destaque,
            }}
          />
        </>
      )}
      {t < cria + 0.34 && (
        <CliqueNoRecorte
          tela="empresa"
          alvo="salvar"
          rect={rect}
          x={x}
          y={y}
          scale={scale}
          t={t}
          instante={cria}
        />
      )}
    </Apertura>
  );
}

export function CadastroMembro() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.72, corte);
  const cadastra = gestos.cadastrarMembro;
  const cadastrado = t >= cadastra + 0.11;
  const avança = plano(t, 0.96, 2.19);
  const confirmação = plano(t, cadastra + 0.09, cadastra + 0.78);
  const form = posição("membro", "formulario");
  const rect: Rect = [form[0], 116, form[2], form[1] + form[3] - 116 + 29];
  const x = 112 + 194 * (1 - entrada);
  const y = mistura(272, 249, avança);
  const scale = 1.46 + 0.04 * avança;
  const pessoa = posição("membro-criado", "pessoa");
  const membros = posição("membro-criado", "membros");
  const email = posição("membro", "email");
  return (
    <Apertura progress={entrada} lateral="baixo" className="papel ambiente">
      <div
        className="sobretitulo"
        style={{ left: 111, top: 85, opacity: plano(t, 0.32, 0.84) }}
      >
        Estúdio Horizonte · Gestor
      </div>
      <Titulo t={t} start={0.39} style={{ left: 105, top: 135 }}>
        Marina entra na equipe.
      </Titulo>
      {cadastrado ? (
        <>
          <Recorte
            nome="membro-criado"
            rect={membros}
            className="ficha-acao"
            style={{
              left: 112,
              top: mistura(326, 286, confirmação),
              scale: 1.51,
              transformOrigin: "0 0",
              opacity: confirmação,
            }}
          />
          <div
            className="contorno-campo"
            style={{
              left: 112 + (pessoa[0] - membros[0]) * 1.51,
              top:
                mistura(326, 286, confirmação) +
                (pessoa[1] - membros[1]) * 1.51,
              width: pessoa[2] * 1.51,
              height: pessoa[3] * 1.51,
              opacity: confirmação,
            }}
          />
        </>
      ) : (
        <>
          <Recorte
            nome="membro"
            rect={rect}
            className="ficha-acao"
            style={{ left: x, top: y, scale, transformOrigin: "0 0" }}
          />
          <div
            className="contorno-campo"
            style={{
              left: x + (email[0] - rect[0]) * scale,
              top: y + (email[1] - rect[1]) * scale,
              width: email[2] * scale,
              height: email[3] * scale,
              opacity: plano(t, 1.39, 2.02) * (1 - plano(t, 3.08, 3.47)),
            }}
          />
        </>
      )}
      {t < cadastra + 0.34 && (
        <CliqueNoRecorte
          tela="membro"
          alvo="salvar"
          rect={rect}
          x={x}
          y={y}
          scale={scale}
          t={t}
          instante={cadastra}
        />
      )}
    </Apertura>
  );
}

export function LoginWeb() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.65, corte);
  const entra = gestos.entrarWeb;
  const retângulo = posição("login-web", "formulario");
  const x = 1027 + 84 * (1 - entrada);
  const y = 143 + 37 * (1 - entrada);
  const scale = 1.58;
  const email = posição("login-web", "email");
  const sessão = plano(t, entra + 0.12, entra + 0.55);
  return (
    <Apertura progress={entrada} className="estudio ambiente">
      <div
        className="sobretitulo"
        style={{ left: 111, top: 329, opacity: plano(t, 0.36, 1) }}
      >
        Colaboradora · Web
      </div>
      <Titulo
        t={t}
        start={0.39}
        className="titulo-retrato"
        style={{ left: 104, top: 392 }}
      >
        Marina Costa.
      </Titulo>
      <div
        className="linha-acesso clara"
        style={{ left: 111, top: 547, scale: `${plano(t, 0.68, 1.53)} 1` }}
        aria-hidden="true"
      />
      {sessão === 0 ? (
        <>
          <Recorte
            nome="login-web"
            rect={retângulo}
            className="ficha-cadastro"
            style={{ left: x, top: y, scale, transformOrigin: "0 0" }}
          />
          <div
            className="contorno-campo"
            style={{
              left: x + (email[0] - retângulo[0]) * scale,
              top: y + (email[1] - retângulo[1]) * scale,
              width: email[2] * scale,
              height: email[3] * scale,
              opacity: plano(t, 0.74, 1.27) * (1 - plano(t, 1.87, 2.2)),
            }}
          />
        </>
      ) : (
        <Recorte
          nome="sessao-web"
          rect={[258, 0, 1062, 662]}
          className="ficha-cadastro"
          style={{
            left: mistura(1027, 864, sessão),
            top: 182,
            scale: 0.88,
            transformOrigin: "0 0",
            opacity: sessão,
          }}
        />
      )}
      {t < entra + 0.31 && (
        <CliqueNoRecorte
          tela="login-web"
          alvo="entrar"
          rect={retângulo}
          x={x}
          y={y}
          scale={scale}
          t={t}
          instante={entra}
        />
      )}
    </Apertura>
  );
}

export function LoginMobile() {
  const t = useSegundo();
  const entrada = plano(t, 0, 0.75, corte);
  const entra = gestos.entrarMobile;
  const abre = gestos.abrirTrajeto;
  const [ex, ey] = centro(posição("login-mobile", "entrar"));
  const [dx, dy] = centro(posição("inicio-mobile", "deslocamento"));
  const sessão = t >= entra + 0.12;
  return (
    <Apertura
      progress={entrada}
      lateral="esquerda"
      className="hortelã ambiente"
    >
      <div
        className="sulco"
        style={{
          top: 608,
          scale: `${plano(t, 0.45, 1.18)} 1`,
          transformOrigin: "left",
        }}
      />
      <div
        className="sobretitulo"
        style={{ left: 1087, top: 334, opacity: plano(t, 0.32, 1.06) }}
      >
        Colaboradora · Mobile
      </div>
      <Titulo t={t} start={0.48} style={{ left: 1080, top: 392 }}>
        A mesma
        <br />
        conta.
      </Titulo>
      <Aparelho
        view={{
          x: 501 - 310 * (1 - entrada),
          y: 75 + 71 * (1 - entrada),
          scale: 1.04,
        }}
      >
        <TelaMobile nome={sessão ? "inicio-mobile" : "login-mobile"} />
        <Toque x={ex} y={ey} t={t} hit={entra} />
        <Toque x={dx} y={dy} t={t} hit={abre} />
      </Aparelho>
    </Apertura>
  );
}
