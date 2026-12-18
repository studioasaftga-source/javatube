# JAVATUBE — Java + JavaFX

Aplicativo desktop para baixar e organizar áudio em MP3 a partir de links de vídeos ou playlists compatíveis.

## Requisitos

- JDK 21+
- Maven 3.9+
- yt-dlp
- FFmpeg + ffprobe

O aplicativo procura `yt-dlp.exe` e `ffmpeg.exe` dentro da pasta `tools/` primeiro. Se não encontrar, tenta usar os comandos disponíveis no PATH.

### Windows

Uma forma simples de instalar pelo terminal:

```powershell
winget install yt-dlp
winget install Gyan.FFmpeg
```

Ou coloque os executáveis manualmente:

```text
tools/
  yt-dlp.exe
  ffmpeg.exe
  ffprobe.exe
```

## Executar

```powershell
mvn clean javafx:run
```

## Funcionalidades

- Um ou vários links, um por linha.
- Escolha da pasta de saída.
- Conversão para MP3.
- Qualidade 320 kbps.
- Nome baseado no título do vídeo.
- Progresso e mensagens de erro.
- Botão para abrir a pasta de destino.

Use somente para conteúdo que você tenha direito/autorização para baixar e converter.
