![Mostra](docs/banner.svg)

Envie vídeos do celular para a TV pela rede local, sem conta e sem nuvem. Não é espelhamento de tela: a TV recebe o arquivo e o reproduz.

![Celular enviando vídeos para a TV](docs/enviando.gif)

### No celular

![Conexão, galeria e reprodução](docs/celular.png)

### Na TV

![Tela de pareamento com QR Code e PIN](docs/tv-pareamento.png)

## O que faz

- **Pareamento** por QR Code, por busca automática na rede ou pelo endereço, com PIN de 6 dígitos
- **Vídeos** com prévia antes de enviar
- **Controles** de reproduzir, pausar, avançar, anterior e próximo, no celular e no controle da TV
- **Volume da TV** pelo app e pelos botões físicos do celular
- Interface em português (Brasil) e inglês

## Módulos

| Módulo | O que é |
|---|---|
| `mobile` | App do celular (`com.midiacast.mobile`) |
| `tv` | App da Android TV (`com.midiacast.tv`) |
| `protocol` | Biblioteca Kotlin/JVM com as mensagens, o pareamento e a conexão, testada sem Android |

## Como funciona

A TV se anuncia na rede como `_midiacast._tcp` e abre um canal de controle na porta 47800 (ou em outra, se essa estiver ocupada). O celular se conecta, informa o PIN e troca mensagens JSON, uma por linha. A mídia sai do celular e vai direto para a TV.

> A comunicação **não é criptografada**. O PIN controla quem pareia, mas não protege o tráfego. Use em uma rede de confiança.

## Tecnologias

Kotlin, Jetpack Compose, Material 3, Coroutines, kotlinx.serialization, Media3 (ExoPlayer), Coil (miniaturas), ZXing e Google Code Scanner.

## Como rodar

Requisitos: JDK 17 ou mais recente, Android SDK 36 e Android 8.0 (API 26) ou mais recente no celular e na TV. O leitor de QR Code depende do Google Play Services.

```bash
./gradlew :mobile:assembleDebug :tv:assembleDebug
adb -s <celular> install mobile/build/outputs/apk/debug/mobile-debug.apk
adb -s <tv> install tv/build/outputs/apk/debug/tv-debug.apk
```

Os dois aparelhos precisam estar na mesma rede. Abra o **Mostra** na TV e depois no celular.

Testes:

```bash
./gradlew test
```
