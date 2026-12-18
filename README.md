# JAVATUBE

Aplicativo desktop JavaFX para organizar e reproduzir arquivos de áudio e vídeo locais, além de processar links de fontes compatíveis quando o usuário tem autorização para baixar o conteúdo.

## Funcionalidades

- Baixar áudio em MP3 (320 kbps).
- Baixar vídeo em MP4, combinando os fluxos com FFmpeg quando necessário.
- Detectar automaticamente links individuais e links explícitos de playlist.
- Organizar arquivos por artista/canal e título.
- Biblioteca local com busca de arquivos MP3 e MP4 na pasta de destino e subpastas.
- Player integrado para arquivos compatíveis, com play/pause, parar, anterior/próxima, volume e barra de posição.
- Interface adaptável ao tamanho disponível do monitor.
- Registro técnico expansível para diagnóstico.

## Requisitos de desenvolvimento

- JDK 21+
- Maven 3.9+
- yt-dlp em `tools/yt-dlp.exe` (Windows) ou disponível no PATH
- FFmpeg e FFprobe em `tools/` ou disponíveis no PATH
- Deno 2.3+ recomendado para os desafios JavaScript do YouTube, quando a fonte exigir

O player usa JavaFX Media. A reprodução depende dos codecs disponibilizados pela plataforma; MP3 e MP4 com vídeo H.264 e áudio AAC são os formatos-alvo. Arquivos com codecs diferentes podem não ser reproduzidos pelo player nativo.

## Executar no Windows

```powershell
mvn clean javafx:run
```

## Gerar pacote Maven

```powershell
mvn clean package
```

## Observação sobre conteúdo

Use os recursos de download somente com arquivos próprios, conteúdo autorizado ou fontes que permitam expressamente o download e a conversão. O usuário é responsável por verificar as permissões e os direitos aplicáveis ao conteúdo processado.
