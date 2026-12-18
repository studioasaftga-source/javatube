package br.com.robohinos;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main extends Application {

    // =========================================================
    // INTERFACE
    // =========================================================

    private final TextArea links = new TextArea();
    private final TextArea log = new TextArea();

    private final ProgressBar progress = new ProgressBar(0);

    private final Label status =
            new Label("Pronto para decolar.");

    private final Label currentMusic =
            new Label("🚀 Nenhuma música em processamento.");

    private final Label percentLabel =
            new Label("0%");

    private final Label queueLabel =
            new Label("📥 Fila: 0 item(ns)");

    private final Button pasteButton =
            new Button("📋  COLAR LINK");

    private final Button addQueueButton =
            new Button("➕  ADICIONAR À FILA");

    private final Button downloadButton =
            new Button("🚀  BAIXAR MP3");

    private final Button stopButton =
            new Button("🛑  PARAR");

    private final Button clearButton =
            new Button("🗑  LIMPAR");

    private Label folderLabel;
    private TitledPane detailsPane;

    // =========================================================
    // CONTROLE
    // =========================================================

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private volatile Process currentProcess;

    private volatile boolean stopping = false;

    private volatile boolean downloading = false;

    // =========================================================
    // FILA
    // =========================================================

    private final BlockingQueue<String> downloadQueue =
            new LinkedBlockingQueue<>();

    private final List<String> pendingLinks =
            Collections.synchronizedList(
                    new ArrayList<>()
            );

    // =========================================================
    // PASTA DE SAÍDA
    // =========================================================

    private Path outputDir =
            Paths.get(
                    System.getProperty("user.home"),
                    "Downloads",
                    "Hinos"
            );

    // =========================================================
    // PROGRESSO
    // =========================================================

    private static final Pattern PERCENT_PATTERN =
            Pattern.compile(
                    "(\\d{1,3}(?:\\.\\d+)?)%"
            );

    // =========================================================
    // START
    // =========================================================

    @Override
    public void start(Stage stage) {

        stage.setTitle("JAVATUBE");

        // =====================================================
        // CABEÇALHO
        // =====================================================

        Label rocket =
                new Label("🚀");

        rocket.setStyle(
                "-fx-font-size: 38px;" +
                "-fx-text-fill: #111827;" +
                "-fx-background-color: #f59e0b;" +
                "-fx-background-radius: 16px;" +
                "-fx-padding: 10px 16px;"
        );

        Label title =
                new Label("JAVATUBE");

        title.setStyle(
                "-fx-font-size: 28px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: white;"
        );

        Label subtitle =
                new Label(
                        "Músicas e playlists organizadas automaticamente por artista"
                );

        subtitle.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #cbd5e1;"
        );

        VBox titleText =
                new VBox(
                        3,
                        title,
                        subtitle
                );

        titleText.setAlignment(
                Pos.CENTER_LEFT
        );

        HBox header =
                new HBox(
                        18,
                        rocket,
                        titleText
                );

        header.setAlignment(
                Pos.CENTER_LEFT
        );

        // =====================================================
        // LINKS
        // =====================================================

        Label linksTitle =
                new Label(
                        "ADICIONE MÚSICAS OU PLAYLISTS"
                );

        linksTitle.setStyle(
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        links.setPromptText(
                "Cole um link por linha. O Robô identifica automaticamente:\n\n" +
                "Música individual: baixa somente aquela música.\n" +
                "Playlist: baixa todas as músicas da playlist."
        );

        links.setPrefRowCount(4);
        links.setWrapText(true);

        links.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-control-inner-background: #f8fafc;" +
                "-fx-background-color: #f8fafc;" +
                "-fx-border-color: #dbe4f0;" +
                "-fx-border-width: 1px;" +
                "-fx-border-radius: 12px;" +
                "-fx-background-radius: 12px;"
        );

        // =====================================================
        // BOTÕES
        // =====================================================

        pasteButton.setPrefHeight(43);
        pasteButton.setStyle(buttonBlue());

        pasteButton.setOnAction(
                e -> pasteFromClipboard()
        );

        addQueueButton.setPrefHeight(43);
        addQueueButton.setStyle(buttonPurple());

        addQueueButton.setOnAction(
                e -> addLinksToQueue()
        );

        clearButton.setPrefHeight(43);
        clearButton.setStyle(buttonGray());

        clearButton.setOnAction(
                e -> {
                    links.clear();
                    append("🗑 Campo de links limpo.");
                }
        );

        HBox linkButtons =
                new HBox(
                        10,
                        pasteButton,
                        addQueueButton,
                        clearButton
                );

        linkButtons.setAlignment(
                Pos.CENTER_LEFT
        );

        // =====================================================
        // PASTA
        // =====================================================

        folderLabel =
                new Label(
                        "📁 " +
                        outputDir.toAbsolutePath()
                );

        folderLabel.setWrapText(true);
        folderLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #475569;"
        );

        Button chooseFolder =
                new Button("📁 Escolher pasta");

        chooseFolder.setStyle(
                buttonLight()
        );

        chooseFolder.setOnAction(
                e -> chooseOutputFolder(stage)
        );

        Button openFolder =
                new Button("📂 Abrir pasta");

        openFolder.setStyle(
                buttonLight()
        );

        openFolder.setOnAction(
                e -> openOutputFolder()
        );

        HBox folderButtons =
                new HBox(
                        10,
                        chooseFolder,
                        openFolder
                );

        folderButtons.setAlignment(
                Pos.CENTER_LEFT
        );

        VBox folderBox =
                new VBox(
                        9,
                        folderLabel,
                        folderButtons
                );

        folderBox.setPadding(new Insets(13));
        folderBox.setStyle(
                "-fx-background-color: #f8fafc;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #e2e8f0;" +
                "-fx-border-radius: 12px;"
        );

        // =====================================================
        // FILA
        // =====================================================

        queueLabel.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #3730a3;"
        );

        // =====================================================
        // DOWNLOAD
        // =====================================================

        downloadButton.setMaxWidth(
                Double.MAX_VALUE
        );

        downloadButton.setPrefHeight(52);

        downloadButton.setStyle(
                "-fx-background-color: linear-gradient(to right, #ea580c, #f59e0b);" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 12px;" +
                "-fx-padding: 12px 18px;" +
                "-fx-cursor: hand;"
        );

        downloadButton.setOnAction(
                e -> startQueue()
        );

        // =====================================================
        // PARAR
        // =====================================================

        stopButton.setMaxWidth(
                Double.MAX_VALUE
        );

        stopButton.setPrefHeight(52);

        stopButton.setDisable(true);

        stopButton.setStyle(
                "-fx-background-color: #dc2626;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 12px;" +
                "-fx-cursor: hand;"
        );

        stopButton.setOnAction(
                e -> stopDownload()
        );

        HBox actionButtons =
                new HBox(
                        10,
                        downloadButton,
                        stopButton
                );

        HBox.setHgrow(
                downloadButton,
                Priority.ALWAYS
        );

        HBox.setHgrow(
                stopButton,
                Priority.ALWAYS
        );

        // =====================================================
        // MÚSICA ATUAL
        // =====================================================

        currentMusic.setStyle(
                "-fx-font-size: 15px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        percentLabel.setStyle(
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #ea580c;"
        );

        HBox progressInfo =
                new HBox(
                        10,
                        currentMusic,
                        percentLabel
                );

        HBox.setHgrow(
                currentMusic,
                Priority.ALWAYS
        );

        progressInfo.setAlignment(
                Pos.CENTER_LEFT
        );

        // =====================================================
        // BARRA
        // =====================================================

        progress.setMaxWidth(
                Double.MAX_VALUE
        );

        progress.setPrefHeight(18);

        progress.setStyle(
                "-fx-accent: #ea580c;"
        );

        // =====================================================
        // STATUS
        // =====================================================

        status.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #475569;"
        );

        // =====================================================
        // LOG
        // =====================================================

        Label logTitle =
                new Label("📋 ATIVIDADE");

        logTitle.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        log.setEditable(false);
        log.setWrapText(true);
        log.setPrefRowCount(8);

        log.setStyle(
                "-fx-font-family: Consolas;" +
                "-fx-font-size: 12px;" +
                "-fx-control-inner-background: #0f172a;" +
                "-fx-text-fill: #dbeafe;"
        );

        VBox.setVgrow(
                log,
                Priority.ALWAYS
        );

        detailsPane = new TitledPane("Detalhes técnicos e mensagens", log);
        detailsPane.setExpanded(false);
        detailsPane.setAnimated(true);
        detailsPane.setCollapsible(true);
        detailsPane.setMaxWidth(Double.MAX_VALUE);
        detailsPane.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748b;"
        );

        // =====================================================
        // CARD
        // =====================================================

        VBox card =
                new VBox(
                        12,
                        linksTitle,
                        links,
                        linkButtons,
                        queueLabel,
                        folderBox,
                        actionButtons,
                        progressInfo,
                        progress,
                        status,
                        detailsPane
                );

        card.setPadding(
                new Insets(25)
        );

        card.setStyle(
                "-fx-background-color: #ffffff;" +
                "-fx-background-radius: 20px;" +
                "-fx-border-color: rgba(148,163,184,0.22);" +
                "-fx-border-radius: 20px;" +
                "-fx-effect: dropshadow(gaussian, rgba(2,6,23,0.22), 24, 0.12, 0, 8);"
        );

        // =====================================================
        // ROOT
        // =====================================================

        VBox root =
                new VBox(
                        20,
                        header,
                        card
                );

        root.setPadding(
                new Insets(28)
        );

        root.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #0b1224, #111c3a, #1b2b55);"
        );

        VBox.setVgrow(
                card,
                Priority.ALWAYS
        );

        // Mantém todo o conteúdo acessível em telas menores.
        // Se a altura disponível for insuficiente, a tela terá rolagem vertical.
        root.setMinHeight(Region.USE_PREF_SIZE);

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPannable(true);
        scrollPane.setStyle(
                "-fx-background: transparent;" +
                "-fx-background-color: transparent;"
        );

        // =====================================================
        // CENA ADAPTÁVEL AO MONITOR
        // =====================================================

        Rectangle2D areaUtil = Screen.getPrimary().getVisualBounds();

        // Reserva uma margem para a barra de tarefas e as bordas da janela.
        double larguraDisponivel = Math.max(480, areaUtil.getWidth() - 48);
        double alturaDisponivel = Math.max(420, areaUtil.getHeight() - 48);

        double larguraJanela = Math.min(1040, larguraDisponivel);
        double alturaJanela = Math.min(800, alturaDisponivel);

        Scene scene = new Scene(
                scrollPane,
                Math.max(440, larguraJanela - 24),
                Math.max(380, alturaJanela - 48)
        );

        stage.setScene(scene);

        // Os limites mínimos também acompanham o tamanho do monitor.
        stage.setMinWidth(Math.min(760, larguraJanela));
        stage.setMinHeight(Math.min(560, alturaJanela));

        stage.setWidth(larguraJanela);
        stage.setHeight(alturaJanela);

        // Centraliza a janela dentro da área visível, sem cobrir a barra de tarefas.
        stage.setX(
                areaUtil.getMinX() +
                (areaUtil.getWidth() - larguraJanela) / 2
        );
        stage.setY(
                areaUtil.getMinY() +
                (areaUtil.getHeight() - alturaJanela) / 2
        );

        stage.show();

        append(
                "🚀 JAVATUBE pronto para decolar."
        );

        append(
                "📁 Pasta padrão: " +
                outputDir.toAbsolutePath()
        );

        append(
                "🔧 Verificando ferramentas..."
        );

        verificarFerramentas();
    }

    // =========================================================
    // VERIFICAR FERRAMENTAS
    // =========================================================

    private void verificarFerramentas() {

        executor.submit(() -> {

            Path ytPath =
                    findToolPath(
                            "yt-dlp.exe",
                            "yt-dlp"
                    );

            Path ffPath =
                    findToolPath(
                            "ffmpeg.exe",
                            "ffmpeg"
                    );

            append(
                    "🔎 yt-dlp: " +
                    ytPath
            );

            append(
                    "🔎 FFmpeg: " +
                    ffPath
            );

            if (ytPath == null) {

                append(
                        "⚠ yt-dlp.exe não encontrado."
                );

            } else {

                append(
                        "✅ yt-dlp encontrado."
                );
            }

            if (ffPath == null) {

                append(
                        "⚠ ffmpeg.exe não encontrado."
                );

            } else {

                append(
                        "✅ FFmpeg encontrado."
                );
            }
        });
    }

    // =========================================================
    // CORES
    // =========================================================

    private String buttonBlue() {

        return
                "-fx-background-color: #1d4ed8;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 10px 16px;" +
                "-fx-background-radius: 10px;" +
                "-fx-cursor: hand;";
    }

    private String buttonPurple() {

        return
                "-fx-background-color: #475569;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 10px 16px;" +
                "-fx-background-radius: 10px;" +
                "-fx-cursor: hand;";
    }

    private String buttonGray() {

        return
                "-fx-background-color: #e2e8f0;" +
                "-fx-text-fill: #334155;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 10px 16px;" +
                "-fx-background-radius: 10px;" +
                "-fx-cursor: hand;";
    }

    private String buttonLight() {

        return
                "-fx-background-color: #eef2ff;" +
                "-fx-text-fill: #1e3a8a;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 9px 14px;" +
                "-fx-background-radius: 10px;" +
                "-fx-cursor: hand;";
    }

    // =========================================================
    // COLAR
    // =========================================================

    private void pasteFromClipboard() {

        try {

            javafx.scene.input.Clipboard clipboard =
                    javafx.scene.input.Clipboard
                            .getSystemClipboard();

            if (!clipboard.hasString()) {

                alert(
                        "A área de transferência não contém texto."
                );

                return;
            }

            String text =
                    clipboard
                            .getString()
                            .trim();

            if (text.isBlank()) {

                alert(
                        "Não encontrei nenhum link copiado."
                );

                return;
            }

            String existing =
                    links.getText().trim();

            if (existing.isBlank()) {

                links.setText(text);

            } else {

                links.appendText(
                        System.lineSeparator() +
                        text
                );
            }

            append(
                    "📋 Link colado automaticamente."
            );

        } catch (Exception e) {

            alert(
                    "Não foi possível acessar a área de transferência."
            );
        }
    }

    // =========================================================
    // ADICIONAR FILA
    // =========================================================

    private void addLinksToQueue() {

        List<String> urls =
                getLinksFromText();

        if (urls.isEmpty()) {

            alert(
                    "Cole pelo menos um link do YouTube."
            );

            return;
        }

        int added = 0;

        for (String url : urls) {

            synchronized (pendingLinks) {

                if (pendingLinks.contains(url)) {
                    continue;
                }

                pendingLinks.add(url);
            }

            downloadQueue.offer(url);

            added++;
        }

        links.clear();

        updateQueueLabel();

        append(
                "📥 " +
                added +
                " item(ns) adicionado(s) à fila."
        );

        append(
                "📊 Fila atual: " +
                downloadQueue.size() +
                " item(ns)."
        );

        if (!downloading) {

            status.setText(
                    "Pronto. " +
                    downloadQueue.size() +
                    " item(ns) na fila."
            );
        }
    }

    // =========================================================
    // LINKS
    // =========================================================

    private List<String> getLinksFromText() {

        return Arrays.stream(
                        links.getText()
                                .split("\\R")
                )
                .map(String::trim)
                .filter(
                        s -> !s.isBlank()
                )
                .distinct()
                .toList();
    }

    // =========================================================
    // INICIAR FILA
    // =========================================================

    private void startQueue() {

        if (
                !links.getText()
                        .trim()
                        .isBlank()
        ) {

            addLinksToQueue();
        }

        if (downloadQueue.isEmpty()) {

            alert(
                    "A fila está vazia.\n\n" +
                    "Cole um link ou playlist e clique em " +
                    "\"ADICIONAR À FILA\"."
            );

            return;
        }

        if (downloading) {

            append(
                    "ℹ O download já está em andamento."
            );

            return;
        }

        try {

            Files.createDirectories(
                    outputDir
            );

        } catch (IOException e) {

            alert(
                    "Não foi possível criar a pasta:\n" +
                    e.getMessage()
            );

            return;
        }

        stopping = false;

        downloading = true;

        downloadButton.setDisable(true);

        stopButton.setDisable(false);

        progress.setProgress(0);

        percentLabel.setText("0%");

        append("");

        append(
                "========================================"
        );

        append(
                "🚀 FILA DE DOWNLOAD INICIADA"
        );

        append(
                "========================================"
        );

        executor.submit(
                this::processQueue
        );
    }

    // =========================================================
    // PROCESSAR FILA
    // =========================================================

    private void processQueue() {

        int success = 0;
        int failed = 0;

        while (!stopping) {

            String url =
                    downloadQueue.poll();

            if (url == null) {
                break;
            }

            updateQueueLabel();

            append("");

            append(
                    "🚀 PRÓXIMO ITEM DA FILA"
            );

            append(
                    "🔗 " + url
            );

            updateStatus(
                    "Preparando download..."
            );

            resetProgress();

            try {

                runYtDlp(url);

                if (stopping) {
                    break;
                }

                success++;

                synchronized (pendingLinks) {
                    pendingLinks.remove(url);
                }

                append(
                        "✅ Concluído com sucesso."
                );

            } catch (Exception ex) {

                if (stopping) {

                    append(
                            "🛑 Download interrompido."
                    );

                    append(
                            "📥 O item permanecerá na fila."
                    );

                    downloadQueue.offer(url);

                    break;
                }

                failed++;

                synchronized (pendingLinks) {
                    pendingLinks.remove(url);
                }

                append(
                        "❌ Falha: " +
                        ex.getMessage()
                );
            }

            updateQueueLabel();

            if (!stopping) {

                updateStatus(
                        "Fila: " +
                        downloadQueue.size() +
                        " item(ns) restante(s)."
                );
            }
        }

        final int finalSuccess =
                success;

        final int finalFailed =
                failed;

        Platform.runLater(() -> {

            downloading = false;

            currentProcess = null;

            downloadButton.setDisable(false);

            stopButton.setDisable(true);

            updateQueueLabel();

            if (stopping) {

                status.setText(
                        "🛑 Download parado. " +
                        downloadQueue.size() +
                        " item(ns) ficaram na fila."
                );

            } else {

                status.setText(
                        "🎉 Fila concluída — " +
                        finalSuccess +
                        " sucesso(s), " +
                        finalFailed +
                        " erro(s)."
                );

                currentMusic.setText(
                        "🚀 Todos os downloads processados."
                );

                progress.setProgress(1);

                percentLabel.setText(
                        "100%"
                );
            }
        });
    }

    // =========================================================
    // IDENTIFICAR LINK DE PLAYLIST
    // =========================================================

    private boolean isPlaylistLink(String url) {

        if (url == null || url.isBlank()) {
            return false;
        }

        String normalized = url.trim().toLowerCase(Locale.ROOT);

        boolean hasListParameter =
                Pattern.compile("[?&]list=").matcher(normalized).find();

        boolean isIndividualVideo =
                normalized.contains("watch?v=") ||
                normalized.contains("youtu.be/") ||
                normalized.contains("/shorts/") ||
                normalized.contains("/live/");

        return hasListParameter && !isIndividualVideo;
    }

    // =========================================================
    // YT-DLP
    // =========================================================

    private void runYtDlp(
            String url
    ) throws Exception {

        Path ytdlpPath =
                findToolPath(
                        "yt-dlp.exe",
                        "yt-dlp"
                );

        Path ffmpegPath =
                findToolPath(
                        "ffmpeg.exe",
                        "ffmpeg"
                );

        if (ytdlpPath == null) {

            throw new IOException(
                    "yt-dlp.exe não encontrado.\n\n" +
                    "Coloque o arquivo em:\n" +
                    getApplicationDirectory()
                            .resolve("tools")
                            .toAbsolutePath()
            );
        }

        if (ffmpegPath == null) {

            throw new IOException(
                    "ffmpeg.exe não encontrado.\n\n" +
                    "Coloque o arquivo em:\n" +
                    getApplicationDirectory()
                            .resolve("tools")
                            .toAbsolutePath()
            );
        }

        List<String> cmd =
                new ArrayList<>();

        cmd.add(
                ytdlpPath.toAbsolutePath().toString()
        );

        cmd.add("--newline");
        cmd.add("--encoding");
        cmd.add("utf-8");

        // Diagnóstico: mostra detalhes quando o YouTube ou o formato falhar.
        cmd.add("--verbose");

        // Evita falhas HTTP 403 que podem ocorrer quando o YouTube
        // entrega URLs de mídia vinculadas a uma conexão IPv6.
        cmd.add("--force-ipv4");

        // =====================================================
        // IDENTIFICAR LINK INDIVIDUAL OU PLAYLIST
        // /playlist?list=... baixa a playlist completa.
        // /watch?v=... baixa somente o vídeo, mesmo com list=RD.
        // =====================================================

        if (isPlaylistLink(url)) {
            cmd.add("--yes-playlist");
            append("📚 Link de playlist identificado: baixando todas as faixas.");
        } else {
            cmd.add("--no-playlist");
            append("🎵 Link individual identificado: baixando somente esta música.");
        }

        // =====================================================
        // ÁUDIO
        // =====================================================

        cmd.add("-x");

        cmd.add("--audio-format");
        cmd.add("mp3");

        cmd.add("--audio-quality");
        cmd.add("320K");

        // =====================================================
        // FFMPEG
        // =====================================================

        cmd.add("--ffmpeg-location");

        cmd.add(
                ffmpegPath
                        .toAbsolutePath()
                        .toString()
        );

        // =====================================================
        // NÃO SOBRESCREVER
        // =====================================================

        cmd.add("--no-overwrites");

        // =====================================================
        // PASTA
        // =====================================================

        // O yt-dlp usa "|" para definir o valor padrão do campo.
        // Não usar Path.resolve() aqui: no Windows, Path rejeita "|"
        // como caractere inválido, mas o caractere faz parte do template.
        // A string é passada diretamente ao yt-dlp pelo ProcessBuilder.
        String outputTemplate =
                outputDir.toAbsolutePath().toString()
                        + File.separator
                        + "%(artist,creator,channel,uploader|Artista desconhecido)s"
                        + File.separator
                        + "%(title)s.%(ext)s";

        cmd.add("-o");

        cmd.add(outputTemplate);

        // =====================================================
        // METADADOS
        // =====================================================

        cmd.add("--embed-metadata");

        // =====================================================
        // PROGRESSO
        // =====================================================

        cmd.add("--progress-template");

        cmd.add(
                "download:%(progress._percent_str)s|%(info.title)s|%(playlist_index)s|%(n_entries)s"
        );

        // =====================================================
        // URL
        // =====================================================

        cmd.add(url);

        // =====================================================
        // PROCESSO
        // =====================================================

        ProcessBuilder pb =
                new ProcessBuilder(cmd);

        pb.directory(
                getApplicationDirectory()
                        .toFile()
        );

        pb.redirectErrorStream(true);

        Process process =
                pb.start();

        currentProcess =
                process;

        try (
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        process.getInputStream(),
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {

            String line;

            while (
                    (line =
                            reader.readLine()) != null
            ) {

                if (stopping) {
                    break;
                }

                processOutputLine(line);
            }
        }

        if (stopping) {

            terminateProcess(process);

            currentProcess = null;

            throw new IOException(
                    "Download interrompido pelo usuário."
            );
        }

        int exit =
                process.waitFor();

        currentProcess = null;

        if (exit != 0) {

            throw new IOException(
                    "yt-dlp terminou com código " +
                    exit
            );
        }
    }

    // =========================================================
    // PROCESSAR SAÍDA
    // =========================================================

    private void processOutputLine(
            String line
    ) {

        if (
                line == null ||
                line.isBlank()
        ) {
            return;
        }

        // Atualiza a interface quando receber o modelo de progresso.
        if (line.startsWith("download:")) {

            String data =
                    line.substring("download:".length());

            String[] parts = data.split("\\|", -1);

            String percentage =
                    parts.length > 0 ? parts[0] : "0%";

            String title =
                    parts.length > 1 ? parts[1] : "Processando...";

            String playlistIndex =
                    parts.length > 2 ? parts[2] : "";

            String totalEntries =
                    parts.length > 3 ? parts[3] : "";

            updateCurrentMusic(title);
            updateProgress(percentage);
            updatePlaylistInfo(playlistIndex, totalEntries);
            return;
        }

        // Também atualiza a barra para formatos de progresso padrão do yt-dlp.
        if (line.contains("[download]")) {

            Matcher matcher = PERCENT_PATTERN.matcher(line);

            if (matcher.find()) {
                updateProgress(matcher.group(1) + "%");
            }
        }

        // Não descarta mensagens: erros e avisos do yt-dlp são essenciais
        // para identificar por que um link específico falhou.
        append(line);

        String upperLine = line.toUpperCase(Locale.ROOT);
        if (upperLine.contains("ERROR:") || upperLine.contains("ERRO:")) {
            Platform.runLater(() -> {
                if (detailsPane != null) {
                    detailsPane.setExpanded(true);
                }
            });
        }
    }

    // =========================================================
    // PROGRESSO
    // =========================================================

    private void updateProgress(
            String percentage
    ) {

        try {

            Matcher matcher =
                    PERCENT_PATTERN.matcher(
                            percentage
                    );

            if (!matcher.find()) {
                return;
            }

            double value =
                    Double.parseDouble(
                            matcher.group(1)
                    );

            value =
                    Math.max(
                            0,
                            Math.min(
                                    100,
                                    value
                            )
                    );

            final double progressValue =
                    value / 100.0;

            final String percentText =
                    String.format(
                            Locale.US,
                            "%.1f%%",
                            value
                    );

            Platform.runLater(() -> {

                progress.setProgress(
                        progressValue
                );

                percentLabel.setText(
                        percentText
                );
            });

        } catch (Exception ignored) {
        }
    }

    // =========================================================
    // MÚSICA ATUAL
    // =========================================================

    private void updateCurrentMusic(
            String title
    ) {

        if (
                title == null ||
                title.isBlank()
        ) {
            return;
        }

        final String musicTitle =
                title.trim();

        Platform.runLater(() -> {

            currentMusic.setText(
                    "🎵 " +
                    musicTitle
            );

            status.setText(
                    "Baixando música..."
            );
        });
    }

    // =========================================================
    // PLAYLIST INFO
    // =========================================================

    private void updatePlaylistInfo(
            String index,
            String total
    ) {

        if (
                index == null ||
                index.isBlank()
        ) {
            return;
        }

        final String i =
                index.trim();

        final String t =
                total == null
                        ? ""
                        : total.trim();

        Platform.runLater(() -> {

            if (!t.isBlank()) {

                status.setText(
                        "🎵 Música " +
                        i +
                        " de " +
                        t +
                        " • Baixando..."
                );

            } else {

                status.setText(
                        "🎵 Música " +
                        i +
                        " • Baixando..."
                );
            }
        });
    }

    // =========================================================
    // RESET
    // =========================================================

    private void resetProgress() {

        Platform.runLater(() -> {

            progress.setProgress(0);

            percentLabel.setText(
                    "0%"
            );

            currentMusic.setText(
                    "🚀 Preparando próxima música..."
            );
        });
    }

    // =========================================================
    // FILA
    // =========================================================

    private void updateQueueLabel() {

        final int size =
                downloadQueue.size();

        Platform.runLater(() ->
                queueLabel.setText(
                        "📥 Fila: " +
                        size +
                        " item(ns) aguardando"
                )
        );
    }

    // =========================================================
    // PARAR
    // =========================================================

    private void stopDownload() {

        if (!downloading) {
            return;
        }

        if (stopping) {
            return;
        }

        stopping = true;

        append("");

        append(
                "🛑 PARANDO DOWNLOAD..."
        );

        append(
                "📥 Os itens restantes permanecerão na fila."
        );

        Platform.runLater(() -> {

            status.setText(
                    "🛑 Parando download..."
            );

            stopButton.setDisable(true);
        });

        Process process =
                currentProcess;

        if (
                process != null &&
                process.isAlive()
        ) {

            terminateProcess(process);
        }
    }

    // =========================================================
    // TERMINAR PROCESSO
    // =========================================================

    private void terminateProcess(
            Process process
    ) {

        try {

            process.destroy();

            if (
                    !process.waitFor(
                            1,
                            TimeUnit.SECONDS
                    )
            ) {

                process.destroyForcibly();
            }

        } catch (Exception e) {

            try {

                process.destroyForcibly();

            } catch (Exception ignored) {
            }
        }
    }

    // =========================================================
    // ESCOLHER PASTA
    // =========================================================

    private void chooseOutputFolder(
            Stage stage
    ) {

        DirectoryChooser chooser =
                new DirectoryChooser();

        chooser.setTitle(
                "Escolher pasta dos MP3"
        );

        File initial =
                outputDir.toFile();

        if (
                initial.exists() &&
                initial.isDirectory()
        ) {

            chooser.setInitialDirectory(
                    initial
            );

        } else {

            chooser.setInitialDirectory(
                    new File(
                            System.getProperty(
                                    "user.home"
                            )
                    )
            );
        }

        File selected =
                chooser.showDialog(stage);

        if (selected != null) {

            outputDir =
                    selected.toPath();

            folderLabel.setText(
                    "📁 " +
                    outputDir.toAbsolutePath()
            );

            append(
                    "📁 Pasta alterada para: " +
                    outputDir.toAbsolutePath()
            );
        }
    }

    // =========================================================
    // LOCALIZAR PASTA DO PROGRAMA
    // =========================================================

    private Path getApplicationDirectory() {

        try {

            Path location =
                    Paths.get(
                            Main.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI()
                    );

            if (
                    Files.isRegularFile(location)
            ) {

                return location
                        .getParent()
                        .toAbsolutePath()
                        .normalize();
            }

            return location
                    .toAbsolutePath()
                    .normalize();

        } catch (Exception e) {

            return Paths.get(
                    System.getProperty(
                            "user.dir"
                    )
            )
                    .toAbsolutePath()
                    .normalize();
        }
    }

    // =========================================================
    // LOCALIZAR FERRAMENTA
    // =========================================================

    private Path findToolPath(
            String localName,
            String command
    ) {

        // -----------------------------------------------------
        // 1. tools ao lado do JAR
        // -----------------------------------------------------

        Path applicationTool =
                getApplicationDirectory()
                        .resolve("tools")
                        .resolve(localName);

        if (
                Files.isRegularFile(
                        applicationTool
                )
        ) {

            return applicationTool
                    .toAbsolutePath()
                    .normalize();
        }

        // -----------------------------------------------------
        // 2. tools na pasta atual
        // -----------------------------------------------------

        Path currentTool =
                Paths.get(
                        "tools",
                        localName
                )
                        .toAbsolutePath()
                        .normalize();

        if (
                Files.isRegularFile(
                        currentTool
                )
        ) {

            return currentTool;
        }

        // -----------------------------------------------------
        // 3. PATH do Windows
        // -----------------------------------------------------

        try {

            Process process =
                    new ProcessBuilder(
                            "where",
                            command
                    )
                            .redirectErrorStream(true)
                            .start();

            try (
                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(
                                            process.getInputStream(),
                                            StandardCharsets.UTF_8
                                    )
                            )
            ) {

                String line =
                        reader.readLine();

                process.waitFor(
                        2,
                        TimeUnit.SECONDS
                );

                if (
                        line != null &&
                        !line.isBlank()
                ) {

                    Path path =
                            Paths.get(
                                    line.trim()
                            );

                    if (
                            Files.isRegularFile(
                                    path
                            )
                    ) {

                        return path
                                .toAbsolutePath()
                                .normalize();
                    }
                }
            }

        } catch (Exception ignored) {
        }

        return null;
    }

    // =========================================================
    // ABRIR PASTA
    // =========================================================

    private void openOutputFolder() {

        try {

            Files.createDirectories(
                    outputDir
            );

            new ProcessBuilder(
                    "explorer.exe",
                    outputDir
                            .toAbsolutePath()
                            .toString()
            ).start();

        } catch (Exception e) {

            alert(
                    "Não foi possível abrir a pasta."
            );
        }
    }

    // =========================================================
    // LOG
    // =========================================================

    private void append(
            String text
    ) {

        final String message =
                text;

        Platform.runLater(() ->
                log.appendText(
                        message +
                        System.lineSeparator()
                )
        );
    }

    // =========================================================
    // STATUS
    // =========================================================

    private void updateStatus(
            String text
    ) {

        final String newStatus =
                text;

        Platform.runLater(() ->
                status.setText(
                        newStatus
                )
        );
    }

    // =========================================================
    // ALERTA
    // =========================================================

    private void alert(
            String text
    ) {

        Platform.runLater(() ->
                new Alert(
                        Alert.AlertType.WARNING,
                        text,
                        ButtonType.OK
                ).showAndWait()
        );
    }

    // =========================================================
    // ENCERRAR
    // =========================================================

    @Override
    public void stop() {

        stopping = true;

        Process process =
                currentProcess;

        if (
                process != null &&
                process.isAlive()
        ) {

            try {

                process.destroyForcibly();

            } catch (Exception ignored) {
            }
        }

        executor.shutdownNow();
    }

    // =========================================================
    // MAIN
    // =========================================================

    public static void main(
            String[] args
    ) {

        launch(args);
    }
}