# WhatsApp Weekly

Aplicativo Android nativo em Java/XML, editável pelo VS Code e compilável com Gradle e Android SDK Command-line Tools. O repositório está sendo desenvolvido por etapas; esta primeira versão entrega navegação, dashboard, contatos locais e campanhas semanais que notificam o usuário para continuar manualmente.

## Arquitetura

- **Interface:** uma `MainActivity` hospeda fragments XML e navegação inferior Material.
- **MVVM:** fragments observam `AppViewModel`/`LiveData`; o ViewModel encaminha operações a `WhatsAppRepository`.
- **Dados:** Room guarda contatos, campanhas e histórico local. Operações de escrita ocorrem fora da thread principal.
- **Agendamento:** WorkManager programa verificações semanais e avisa quando uma campanha está pronta. Não envia mensagens sozinho.
- **WhatsApp pessoal:** oferece uma fila sequencial e abre a conversa oficial `wa.me` com a mensagem personalizada (`{nome}`). O usuário envia no WhatsApp e registra sua confirmação no app; isso não é confirmação técnica de envio/entrega. Cada campanha só pode iniciar uma fila por semana.
- **Preferências:** `SharedPreferences` será usado para opções locais; preferências de API não fazem parte desta etapa.

## Estrutura

```text
app/
  src/main/
    java/com/whatsappweekly/
      data/                 Entidades, DAOs, Room e repositório
      scheduling/           Worker e cálculo da recorrência
      ui/                    Activity, fragments e ViewModel
    res/
      layout/                Telas e itens XML
      menu/                  Navegação inferior
      values/                Tema, cores e strings
      drawable/              Ícones vetoriais
gradle/wrapper/              Gradle Wrapper
```

## Requisitos para Windows (sem Android Studio)

1. Instale **JDK 17** (por exemplo, Temurin) e configure `JAVA_HOME`.
2. Baixe **Android SDK Command-line Tools for Windows** da página oficial Android Developers.
3. Configure `ANDROID_SDK_ROOT` (por exemplo, `%LOCALAPPDATA%\Android\Sdk`) e adicione `%ANDROID_SDK_ROOT%\platform-tools` e `%ANDROID_SDK_ROOT%\cmdline-tools\latest\bin` ao `PATH`.
4. No PowerShell, instale os pacotes necessários e aceite as licenças:

   ```powershell
   sdkmanager.bat --sdk_root="$env:ANDROID_SDK_ROOT" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
   sdkmanager.bat --licenses
   ```

5. Instale as extensões Java para VS Code. Não é necessário instalar Android Studio.

## Compilar e instalar

Na raiz do projeto:

```powershell
.\gradlew.bat assembleDebug
```

O APK de depuração será criado em `app\build\outputs\apk\debug\app-debug.apk`. Para instalar com um dispositivo conectado e depuração USB habilitada:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

O `local.properties` é local à máquina e não deve ser compartilhado; o Gradle usa `ANDROID_SDK_ROOT` e o `sdk.dir` pode ser adicionado localmente caso necessário.

## APK release assinado

Gere uma chave de assinatura **uma única vez** e guarde-a com segurança (perdê-la impede atualizações instaladas sobre a mesma versão):

```powershell
keytool -genkeypair -v -keystore whatsapp-weekly-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias whatsapp-weekly
```

Configure estas propriedades em `~/.gradle/gradle.properties` (Windows: `%USERPROFILE%\.gradle\gradle.properties`):

```properties
WHATSAPP_WEEKLY_STORE_FILE=C:/Users/SEU_USUARIO/whatsapp-weekly-release.jks
WHATSAPP_WEEKLY_STORE_PASSWORD=sua-senha-do-keystore
WHATSAPP_WEEKLY_KEY_ALIAS=whatsapp-weekly
WHATSAPP_WEEKLY_KEY_PASSWORD=sua-senha-da-chave
```

O `app/build.gradle` aplica a assinatura somente quando as quatro propriedades estão presentes. Não coloque senhas nem o arquivo `.jks` no repositório. Então execute `.\gradlew.bat assembleRelease`; o APK fica em `app\build\outputs\apk\release\`.

## Limitações e próximas etapas

WorkManager é apropriado para trabalho adiado e recorrente, não para horário exato: Doze, economia de bateria e restrições do sistema podem atrasar notificações. Esta versão não solicita permissões de alarme exato. No modo pessoal, cada envio exige ação explícita no WhatsApp e o app não pode saber se o usuário tocou em Enviar.

Ainda são etapas futuras: importação da agenda, modelos de mensagens salvos, filtros e histórico individual mais completo, tela de configurações e integração Cloud API. A Cloud API exige um backend confiável para proteger o token; não é seguro embutir um token de longa duração no APK. Nenhuma mensagem é enviada automaticamente por esta versão.
