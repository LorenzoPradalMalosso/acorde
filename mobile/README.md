# Acorde 2.0 Mobile

Aplicativo Flutter para colaboradores registrarem deslocamentos casa–trabalho, consultarem o próprio histórico e avançarem ações atribuídas. Na tela de entrada, é possível cadastrar uma empresa e seu primeiro gestor. Em **Meu perfil → Membros da organização**, gestores podem cadastrar colaboradores e outros gestores. A API valida os dados e calcula emissões; o app não implementa fatores nem cálculos ambientais. A barra superior permite alternar entre tema claro e escuro. Sessões ficam em memória e exigem novo login após expiração ou reinício.

## Desenvolvimento

O Mobile usa por padrão a API hospedada em `https://acorde-api.onrender.com`, inclusive com `flutter run`, sem precisar iniciar a API ou o PostgreSQL locais:

```powershell
cd mobile
flutter pub get
flutter analyze
flutter test
flutter run
```

Use `--dart-define=ACORDE_API_URL=...` para trocar a URL da API. Para desenvolvimento com backend local, inicie PostgreSQL e API conforme o [README principal](../README.md) e execute, no Android Emulator:

```powershell
flutter run --dart-define=ACORDE_API_URL=http://10.0.2.2:8080
```

No iOS Simulator, use `http://localhost:8080`; em dispositivo físico, use o endereço acessível do computador. HTTP é permitido somente em desenvolvimento local. Após alterar a URL, encerre a execução anterior e inicie novamente; hot reload não altera as definições de compilação.

## Build Android

`flutter build apk --release` gera `build/app/outputs/flutter-apk/app-release.apk`. Sem assinatura configurada, o build usa a chave debug apenas para demonstração local e imprime um aviso; esse APK não deve ser distribuído como release oficial.

Para assinatura de distribuição, configure fora do repositório as quatro variáveis abaixo antes do build. O arquivo keystore também deve permanecer fora do repositório e ser protegido por backup seguro.

```powershell
$env:ACORDE_ANDROID_KEYSTORE_PATH = 'C:\caminho-seguro\acorde-release.jks'
$env:ACORDE_ANDROID_KEYSTORE_PASSWORD = '<senha-do-keystore>'
$env:ACORDE_ANDROID_KEY_ALIAS = '<alias>'
$env:ACORDE_ANDROID_KEY_PASSWORD = '<senha-da-chave>'
flutter build appbundle --release
```

O Gradle rejeita uma configuração parcial. Gere e guarde a chave conforme o processo de release da equipe; não versione segredos nem o keystore. O identificador Android atual é `br.com.acorde.acorde_mobile`.

## Limites da validação

Analyze, testes de widget e build APK não substituem a validação em emulador/dispositivo Android e iOS. A API precisa estar acessível no ambiente-alvo e com HTTPS fora do desenvolvimento local.

A alteração do destino padrão (D-027, 08/12/2026) passou em `dart analyze mobile` e nos 7 testes de widget com `flutter test --no-pub`. Os testes usam API simulada; não validam a disponibilidade do serviço hospedado ou o login com contas reais.
