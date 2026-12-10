import type { CSSProperties, ReactNode } from "react";
import coordenadas from "./coordenadas.json";
import {
  AbsoluteFill,
  Easing,
  Img,
  Interactive,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";

export const largura = 1920;
export const altura = 1080;

type Ease = (t: number) => number;
export const camera = Easing.bezier(0.24, 0.75, 0.18, 1);
export const corte = Easing.bezier(0.72, 0, 0.24, 1);
export const plano = (t: number, a: number, b: number, ease: Ease = camera) =>
  interpolate(t, [a, b], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: ease,
  });
export const mistura = (a: number, b: number, p: number) => a + (b - a) * p;
export const useSegundo = () => useCurrentFrame() / useVideoConfig().fps;

export type Rect = [x: number, y: number, width: number, height: number];
const retângulos = coordenadas as unknown as Record<
  string,
  Record<string, Rect>
>;
export function posição(tela: string, elemento: string): Rect {
  const rect = retângulos[tela]?.[elemento];
  if (!rect) throw Error(`Coordenadas ausentes para ${tela} / ${elemento}`);
  return rect;
}
export type View = { x: number; y: number; scale: number };
export const centro = ([x, y, w, h]: Rect): [number, number] => [
  x + w / 2,
  y + h / 2,
];

export function Enquadramento({
  view,
  children,
  className = "",
  width = 1440,
  height = 900,
}: {
  view: View;
  children: ReactNode;
  className?: string;
  width?: number;
  height?: number;
}) {
  return (
    <div
      className={`enquadramento ${className}`}
      style={{ left: view.x, top: view.y, width, height, scale: view.scale }}
    >
      {children}
    </div>
  );
}

export function Tela({
  nome,
  style,
  width = 1440,
  height = 900,
}: {
  nome: string;
  style?: CSSProperties;
  width?: number;
  height?: number;
}) {
  return (
    <Img
      src={staticFile(`telas/${nome}.png`)}
      alt=""
      className="tela"
      style={{ width, height, ...style }}
    />
  );
}

export function Recorte({
  nome,
  rect,
  style,
  className = "",
  height = 900,
}: {
  nome: string;
  rect: Rect;
  style?: CSSProperties;
  className?: string;
  height?: number;
}) {
  const [x, y, width, cropHeight] = rect;
  return (
    <div
      className={`recorte ${className}`}
      style={{ width, height: cropHeight, ...style }}
    >
      <Tela nome={nome} height={height} style={{ left: -x, top: -y }} />
    </div>
  );
}

export function Desktop({
  view,
  children,
}: {
  view: View;
  children: ReactNode;
}) {
  return (
    <Enquadramento view={view} className="desktop">
      <div className="desktop-interior">{children}</div>
    </Enquadramento>
  );
}

export function Aparelho({
  view,
  children,
}: {
  view: View;
  children: ReactNode;
}) {
  return (
    <Enquadramento view={view} width={430} height={890} className="aparelho">
      <div className="aparelho-interior">{children}</div>
    </Enquadramento>
  );
}

export function TelaMobile({
  nome,
  style,
}: {
  nome: string;
  style?: CSSProperties;
}) {
  return <Tela nome={nome} width={430} height={890} style={style} />;
}

export function Cursor({
  x,
  y,
  t,
  click,
  opacity = 1,
}: {
  x: number;
  y: number;
  t: number;
  click: number;
  opacity?: number;
}) {
  const pulso = plano(t, click, click + 0.47, Easing.out(Easing.quad));
  const press =
    plano(t, click - 0.055, click, corte) -
    plano(t, click + 0.03, click + 0.16);
  return (
    <div className="cursor" style={{ left: x, top: y, opacity }}>
      {t >= click && pulso < 1 && (
        <span
          className="pulso"
          style={{
            width: 20 + pulso * 51,
            height: 20 + pulso * 51,
            opacity: (1 - pulso) * 0.85,
          }}
        />
      )}
      <svg
        width="27"
        height="35"
        viewBox="0 0 27 35"
        style={{ scale: 1 - press * 0.17 }}
        aria-hidden="true"
      >
        <path
          d="M2 2 24 20.2 14.8 21.3 18.6 30.3 13.4 32.7 9.4 23.2 2 29.1Z"
          fill="var(--acorde-primary)"
          stroke="white"
          strokeWidth="2.4"
          strokeLinejoin="round"
        />
      </svg>
    </div>
  );
}

export function Toque({
  x,
  y,
  t,
  hit,
}: {
  x: number;
  y: number;
  t: number;
  hit: number;
}) {
  const enter = plano(t, hit - 0.22, hit - 0.05);
  const exit = plano(t, hit, hit + 0.46);
  return (
    <div
      className="toque"
      style={{
        left: x,
        top: y,
        opacity: enter * (1 - exit),
        scale: 0.72 + enter * 0.28 + exit * 0.9,
      }}
    />
  );
}

export function Titulo({
  children,
  t,
  start = 0.12,
  className = "",
  style,
}: {
  children: ReactNode;
  t: number;
  start?: number;
  className?: string;
  style?: CSSProperties;
}) {
  const p = plano(t, start, start + 0.88);
  return (
    <div className={`titulo-mascara ${className}`} style={style}>
      <Interactive.H1
        name="Título"
        className="titulo"
        style={{ translate: `0 ${(1 - p) * 106}%`, opacity: p }}
      >
        {children}
      </Interactive.H1>
    </div>
  );
}

export function CreditoDados({ className = "" }: { className?: string }) {
  return (
    <div className={`origem-dados ${className}`}>
      <span />
      Dados de teste
    </div>
  );
}

export function Apertura({
  progress,
  lateral = "direita",
  children,
  className = "",
}: {
  progress: number;
  lateral?: "direita" | "esquerda" | "baixo";
  children: ReactNode;
  className?: string;
}) {
  const x = mistura(112, -12, progress);
  let clipPath: string;
  if (lateral === "baixo")
    clipPath = `polygon(0% ${x + 5}%, 100% ${x - 5}%, 100% 100%, 0 100%)`;
  else if (lateral === "esquerda")
    clipPath = `polygon(0 0, ${100 - x + 6}% 0, ${100 - x - 6}% 100%, 0 100%)`;
  else clipPath = `polygon(${x + 6}% 0, 100% 0, 100% 100%, ${x - 6}% 100%)`;
  return (
    <AbsoluteFill
      className={className}
      style={{
        isolation: "isolate",
        clipPath: progress >= 1 ? undefined : clipPath,
      }}
    >
      {children}
    </AbsoluteFill>
  );
}
