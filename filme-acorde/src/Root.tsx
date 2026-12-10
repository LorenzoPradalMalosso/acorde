import { Composition } from "remotion";
import { FilmeAcorde } from "./Composition";
import { altura, largura } from "./movimento";
import { duracao, fps } from "./montagem.json";

export function RemotionRoot() {
  return (
    <Composition
      id="Acorde"
      component={FilmeAcorde}
      width={largura}
      height={altura}
      fps={fps}
      durationInFrames={duracao * fps}
    />
  );
}
