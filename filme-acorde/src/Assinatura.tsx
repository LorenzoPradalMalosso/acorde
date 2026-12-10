import { AbsoluteFill, Img, Interactive, staticFile } from "remotion";
import { mistura, plano, Titulo, useSegundo } from "./movimento";
import { cenas, duracao } from "./montagem.json";

const samples = Array.from({ length: 81 }, (_, i) => i / 80);
const reversed = [...samples].reverse();
type Ponto = [number, number];
type Fita = (u: number, v: number) => Ponto;
const caminho = (points: Ponto[]) =>
  points
    .map(([x, y], i) => `${i ? "L" : "M"}${x.toFixed(2)} ${y.toFixed(2)}`)
    .join(" ");
const contorno = (fita: Fita, a: number, b: number) =>
  caminho([
    ...samples.map((u) => fita(u, a)),
    ...reversed.map((u) => fita(u, b)),
  ]) + "Z";

function Superfície({ id, fita }: { id: "prata" | "verde"; fita: Fita }) {
  const top = caminho(samples.map((u) => fita(u, 0)));
  const bottom = caminho(samples.map((u) => fita(u, 1)));
  return (
    <g>
      <path d={contorno(fita, 0, 1.15)} fill={`url(#${id}-espessura)`} />
      <path d={contorno(fita, 0, 1)} fill={`url(#${id}-face)`} />
      <path d={contorno(fita, 0, 1)} fill="url(#incidencia)" opacity=".38" />
      {Array.from({ length: 27 }, (_, i) => (
        <path
          key={i}
          d={caminho(samples.map((u) => fita(u, (i + 0.3) / 27)))}
          fill="none"
          stroke={i % 5 === 0 ? "#f7faf8" : "#102c23"}
          strokeWidth={i % 5 === 0 ? ".8" : ".55"}
          opacity={i % 5 === 0 ? ".40" : ".31"}
        />
      ))}
      <path
        d={top}
        fill="none"
        stroke="#e8f6f0"
        strokeWidth="1"
        opacity=".66"
      />
      <path
        d={bottom}
        fill="none"
        stroke="#e8f6f0"
        strokeWidth="1"
        opacity=".24"
      />
      {Array.from({ length: 55 }, (_, i) => {
        const a = 0.12 + i * 0.0145;
        const p = fita(a, 0.05);
        const q = fita(a, i % 5 === 0 ? 0.44 : 0.21);
        return (
          <path
            key={i}
            d={caminho([p, q])}
            fill="none"
            stroke="#e8f6f0"
            strokeWidth={i % 5 === 0 ? 1.4 : 0.85}
            opacity={i % 5 === 0 ? ".48" : ".27"}
          />
        );
      })}
    </g>
  );
}

/** The material and its light are shared by the first and last frame. */
export function Fitas() {
  const t = useSegundo();
  const pressão =
    plano(t, 0.34, 5.43) *
    (1 - plano(t, cenas.solucao - 0.22, cenas.solucao + 1.22));
  const abrem =
    plano(t, cenas.solucao - 0.21, cenas.solucao + 2.64) *
    (1 - plano(t, cenas.empresa - 0.7, cenas.empresa + 0.77));
  const fecham = plano(t, duracao - 2.25, duracao - 0.26);
  const assinatura =
    plano(t, cenas.fecho - 0.37, cenas.fecho + 1.67) * (1 - fecham);
  if (t >= cenas.empresa + 0.85 && t < cenas.fecho - 0.37) return null;
  const mov = abrem - assinatura;
  const fase =
    Math.sin((Math.PI * 2 * t) / 18) *
    plano(t, 0.14, 0.85) *
    (1 - plano(t, duracao - 0.95, duracao - 0.14));
  const geometria =
    (indice: number): Fita =>
    (u, v) => {
      const torcao = Math.sin(u * Math.PI * 1.13 + 0.18);
      const contraste = 1 / (1 + Math.exp(-13 * (u - 0.63)));
      const x =
        mistura(493, 2194, u) +
        mov * (84 + 90 * u) +
        (indice ? -35 : 29) +
        v * (33 - 153 * u);
      const y =
        1029 -
        u * 990 +
        230 * torcao -
        157 * contraste +
        indice * (64 + 58 * u) * (1 - 0.71 * pressão) -
        pressão * 147 * torcao +
        mov * ((indice ? 143 : -80) * torcao + 42) +
        v * (16 + 91 * Math.sin(u * Math.PI * 0.85));
      return [x, y];
    };
  const prata = geometria(0);
  const verde = geometria(1);
  return (
    <AbsoluteFill className="estudio ambiente">
      <svg
        width="1920"
        height="1080"
        viewBox="0 0 1920 1080"
        aria-hidden="true"
      >
        <defs>
          <linearGradient id="prata-face" x1="0%" y1="100%" x2="91%" y2="2%">
            <stop offset="0" stopColor="#131f1b" />
            <stop offset=".26" stopColor="#31483f" />
            <stop offset=".42" stopColor="#a2b8ad" />
            <stop offset=".55" stopColor="#dce7de" />
            <stop offset=".66" stopColor="#68867a" />
            <stop offset=".74" stopColor="#2d5345" />
            <stop offset=".87" stopColor="#8eab9c" />
            <stop offset="1" stopColor="#f7faf8" />
          </linearGradient>
          <linearGradient id="verde-face" x1="0%" y1="100%" x2="87%" y2="0%">
            <stop offset="0" stopColor="#0d1a15" />
            <stop offset=".25" stopColor="#164034" />
            <stop offset=".41" stopColor="#1f6b58" />
            <stop offset=".56" stopColor="#7fd8b0" />
            <stop offset=".67" stopColor="#499d7c" />
            <stop offset=".76" stopColor="#133e32" />
            <stop offset=".91" stopColor="#447e68" />
            <stop offset="1" stopColor="#b6e9d1" />
          </linearGradient>
          <linearGradient
            id="prata-espessura"
            x1="35%"
            y1="100%"
            x2="85%"
            y2="0%"
          >
            <stop stopColor="#0b1712" />
            <stop offset="1" stopColor="#829a8d" />
          </linearGradient>
          <linearGradient
            id="verde-espessura"
            x1="35%"
            y1="100%"
            x2="85%"
            y2="0%"
          >
            <stop stopColor="#0b1712" />
            <stop offset="1" stopColor="#284d3f" />
          </linearGradient>
          <radialGradient
            id="incidencia"
            gradientUnits="userSpaceOnUse"
            cx={1310 + mov * 240 + fase * 28}
            cy={458 - mov * 170}
            r="474"
          >
            <stop stopColor="#f7faf8" />
            <stop offset=".31" stopColor="#e8f6f0" stopOpacity=".5" />
            <stop offset="1" stopColor="#e8f6f0" stopOpacity="0" />
          </radialGradient>
          <linearGradient id="atmosfera">
            <stop stopColor="#0a1310" />
            <stop offset=".38" stopColor="#0a1310" stopOpacity=".94" />
            <stop offset=".74" stopColor="#0a1310" stopOpacity="0" />
          </linearGradient>
        </defs>
        <g opacity={1 - assinatura * 0.44}>
          <Superfície fita={verde} id="verde" />
          <Superfície fita={prata} id="prata" />
        </g>
        <rect width="1920" height="1080" fill="url(#atmosfera)" />
      </svg>
    </AbsoluteFill>
  );
}

export function Abertura() {
  const t = useSegundo();
  const inicio = plano(t, 0.19, 1.19);
  const saída = plano(t, 5.99, 6.72);
  const consequência = plano(t, 2.56, 3.26);
  if (inicio === 0 || saída === 1) return null;
  return (
    <AbsoluteFill
      className="estudio"
      style={{
        background: "transparent",
        opacity: 1 - saída,
        translate: `${-44 * saída}px 0`,
      }}
    >
      <div
        className="sobretitulo"
        style={{
          left: 108,
          top: 270,
          opacity: inicio,
          color: "var(--acorde-accent)",
        }}
      >
        Gases de efeito estufa
      </div>
      <Titulo
        t={t}
        start={0.46}
        className="titulo-abertura"
        style={{ left: 103, top: 335 }}
      >
        Mais emissões.
        <br />
        <em>Mais aquecimento.</em>
      </Titulo>
      <Interactive.P
        name="Consequência do aquecimento"
        className="texto-editorial"
        style={{
          left: 110,
          top: 610,
          opacity: consequência,
          translate: `0 ${21 * (1 - consequência)}px`,
        }}
      >
        Ondas de calor mais frequentes.
      </Interactive.P>
    </AbsoluteFill>
  );
}

export function Solução() {
  const t = useSegundo();
  const entrada = plano(t, 0.09, 1.0);
  const corpo = plano(t, 1.2, 2.28);
  const saída = plano(t, 6.19, 7.18);
  return (
    <AbsoluteFill
      className="estudio"
      style={{ background: "transparent", opacity: 1 - saída }}
    >
      <Img
        className="marca-abertura"
        alt="Acorde"
        src={staticFile("marca/acorde-horizontal-inverso.svg")}
        style={{
          clipPath: `inset(0 ${100 * (1 - entrada)}% 0 0)`,
          translate: `${-21 * (1 - entrada)}px 0`,
        }}
      />
      <Titulo
        t={t}
        start={0.69}
        className="titulo-abertura"
        style={{ left: 103, top: 347 }}
      >
        A medida
        <br />
        da operação.
      </Titulo>
      <Interactive.P
        name="Proposta do Acorde"
        className="texto-editorial"
        style={{ left: 111, top: 611, opacity: corpo }}
      >
        Acompanhe as emissões de energia e deslocamento.
        <br />
        Organize as ações da equipe.
      </Interactive.P>
    </AbsoluteFill>
  );
}

export function Fecho() {
  const t = useSegundo();
  const impacto = plano(t, 0.42, 1.12) * (1 - plano(t, 2.56, 3.09));
  const sobe = plano(t, 2.72, 3.45);
  const texto = plano(t, 3.24, 3.79);
  const some = plano(t, 5.47, 6.02);
  return (
    <>
      {impacto > 0 && (
        <div className="estudio" style={{ background: "transparent" }}>
          <Titulo
            t={t}
            start={0.32}
            className="titulo-impacto"
            style={{ left: 110, top: 394, opacity: impacto }}
          >
            Emissões acompanhadas.
            <br />
            <em>Ações com responsável.</em>
          </Titulo>
        </div>
      )}
      {sobe > 0 && some < 1 && (
        <div className="marca" style={{ opacity: 1 - some }}>
          <Img
            src={staticFile("marca/acorde-horizontal-inverso.svg")}
            alt="Acorde"
            style={{
              clipPath: `inset(0 ${100 - 100 * sobe}% 0 0)`,
              translate: `${(1 - sobe) * -24}px 0`,
            }}
          />
          <Interactive.P
            name="Slogan oficial"
            style={{ opacity: texto, translate: `0 ${(1 - texto) * 21}px` }}
          >
            Gestão em sintonia.
          </Interactive.P>
        </div>
      )}
    </>
  );
}
