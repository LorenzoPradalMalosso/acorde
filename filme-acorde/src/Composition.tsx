import { loadFont } from "@remotion/fonts";
import { Audio } from "@remotion/media";
import {
  AbsoluteFill,
  Interactive,
  Sequence,
  staticFile,
  useVideoConfig,
} from "remotion";
import { Abertura, Fecho, Fitas, Solução } from "./Assinatura";
import {
  CadastroEmpresa,
  CadastroMembro,
  LoginMobile,
  LoginWeb,
} from "./Entrada";
import {
  Energia,
  AçãoMobile,
  Histórico,
  Indicadores,
  Mobilidade,
  PlanoDeAção,
} from "./Produto";
import { cenas, duracao } from "./montagem.json";
import "./estudio.css";

void loadFont({
  family: "Manrope",
  url: staticFile("fontes/manrope-latin.woff2"),
  weight: "400 800",
});
void loadFont({
  family: "Inter",
  url: staticFile("fontes/inter-latin.woff2"),
  weight: "100 900",
});

export function FilmeAcorde() {
  const { fps } = useVideoConfig();
  const trecho = (inicio: number, fim: number) => ({
    from: Math.round(inicio * fps),
    durationInFrames: Math.round(fim * fps) - Math.round(inicio * fps),
  });
  return (
    <AbsoluteFill className="filme" lang="pt-BR">
      <Fitas />
      <Sequence
        name="Emissões e aquecimento"
        {...trecho(cenas.abertura, cenas.solucao + 0.85)}
      >
        <Abertura />
      </Sequence>
      <Sequence name="Acorde" {...trecho(cenas.solucao, cenas.empresa + 0.85)}>
        <Solução />
      </Sequence>
      <Sequence
        name="Cadastro da empresa"
        {...trecho(cenas.empresa, cenas.membro + 0.85)}
      >
        <CadastroEmpresa />
      </Sequence>
      <Sequence
        name="Cadastro da colaboradora"
        {...trecho(cenas.membro, cenas.web + 0.85)}
      >
        <CadastroMembro />
      </Sequence>
      <Sequence
        name="Primeiro acesso · Web"
        {...trecho(cenas.web, cenas.dashboard + 0.85)}
      >
        <LoginWeb />
      </Sequence>
      <Sequence
        name="Dashboard do gestor"
        {...trecho(cenas.dashboard, cenas.energia + 0.85)}
      >
        <Indicadores />
      </Sequence>
      <Sequence
        name="Consumo elétrico na Web"
        {...trecho(cenas.energia, cenas.mobile + 0.85)}
      >
        <Energia />
      </Sequence>
      <Sequence
        name="Primeiro acesso · Mobile"
        {...trecho(cenas.mobile, cenas.trajeto + 0.85)}
      >
        <LoginMobile />
      </Sequence>
      <Sequence
        name="Deslocamento no Mobile"
        {...trecho(cenas.trajeto, cenas.historico + 0.85)}
      >
        <Mobilidade />
      </Sequence>
      <Sequence
        name="Histórico da organização"
        {...trecho(cenas.historico, cenas.metas + 0.85)}
      >
        <Histórico />
      </Sequence>
      <Sequence
        name="Meta e atribuição"
        {...trecho(cenas.metas, cenas.acao + 0.85)}
      >
        <PlanoDeAção />
      </Sequence>
      <Sequence
        name="A ação entra em andamento"
        {...trecho(cenas.acao, cenas.fecho + 0.85)}
      >
        <AçãoMobile />
      </Sequence>
      <Sequence name="Gestão em sintonia" {...trecho(cenas.fecho, duracao)}>
        <Fecho />
      </Sequence>
      <Interactive.Div name="Textura do filme" className="grão" />
      <Audio
        name="Trilha original e efeitos de interface"
        src={staticFile("audio/em-sintonia.wav")}
      />
    </AbsoluteFill>
  );
}
