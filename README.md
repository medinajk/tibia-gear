# Tibia Gear

Aplicativo Android para pesquisar equipamentos de Tibia, consultar seus atributos, salvar favoritos e comparar dois itens lado a lado. O catálogo e os detalhes vêm da [API pública da TibiaWiki](https://tibiawiki.dev).

## Pré-requisitos

- Android Studio compatível com o Android Gradle Plugin 9.4.1, com um JDK 17 ou superior para o Gradle. O JDK integrado do Android Studio serve.
- Android SDK Platform 36, instalado pelo SDK Manager.
- Emulador ou celular com Android 8.0 (API 26) ou superior e acesso à internet. Para usar um celular via USB, habilite a depuração USB.
- Internet no primeiro build para baixar o Gradle e as dependências.

## Compilar e executar

1. Abra a pasta que contém `settings.gradle.kts` no Android Studio.
2. Aguarde o Gradle Sync e instale os componentes solicitados pelo Android Studio.
3. Selecione um emulador no Device Manager ou conecte um celular.
4. Selecione a configuração `app` e clique em **Run**.

Pelo terminal, a partir da raiz do projeto, com `JAVA_HOME` e `ANDROID_HOME` apontando para o JDK e o SDK:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:installDebug
adb shell am start -n com.example.tibiagear/.MainActivity
```

No macOS e Linux, use `sh ./gradlew` no lugar de `.\gradlew.bat`. O ADB fica em `platform-tools` dentro do SDK. O APK é gerado em `app/build/outputs/apk/debug/app-debug.apk`.

A API é pública. Para executar o projeto, basta o ambiente acima e a conexão com a internet. Os arquivos locais `secrets.properties`, `.env` e `local.properties` estão no `.gitignore`. O aplicativo usa mensagens de erro próprias na interface e dispensa logs de requisições.

## Roteiro rápido

1. Em **Explorar**, digite `Demon` e escolha **Demon Shield**. O nome dos itens vem da TibiaWiki e a busca aceita filtros por categoria.
2. Confira os atributos e toque em **Salvar para comparar**. Volte e repita com **Dragon Shield**.
3. Abra **Salvos**, marque os dois itens e toque em **Comparar selecionados** para ver os atributos lado a lado.
4. Busque `zzzzzzzz` para verificar o estado sem resultados. Para verificar o erro de conexão, inicie o app sem internet e depois restaure a conexão e toque em **Tentar novamente**.

## Implementação

- **Interface.** Explorar, Detalhes, Salvos e Comparar usam Jetpack Compose e Material 3. Explorar e Salvos exibem listas com `LazyColumn`.
- **Navegação.** Uma única `MainActivity` hospeda o `NavDisplay` do Navigation 3. As chaves `NavKey` são serializáveis e identificam os destinos e seus argumentos.
- **Estado e coroutines.** Os `ViewModel` expõem `StateFlow` para a interface. O catálogo e os detalhes são carregados em coroutines. A comparação busca os dois itens em paralelo. As telas mostram carregamento, erro, resultado e ausência de dados quando aplicável.
- **Dados.** Retrofit usa `kotlinx.serialization` para ler o JSON da API. O mapeador aceita atributos opcionais, como texto e nível, que podem estar ausentes ou chegar em formatos diferentes. O DataStore mantém os nomes dos itens salvos no dispositivo.
