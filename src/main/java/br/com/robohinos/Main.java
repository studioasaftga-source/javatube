package br.com.robohinos;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
            new Button("🚀  BAIXAR ÁUDIO MP3");

    private final ComboBox<String> downloadFormatChoice = new ComboBox<>();

    // Biblioteca e reprodução local
    private final ObservableList<Path> libraryFiles =
            FXCollections.observableArrayList();

    private final ListView<Path> libraryList =
            new ListView<>(libraryFiles);

    private final Label libraryCountLabel =
            new Label("0 arquivos na biblioteca");

    private final Label nowPlayingLabel =
            new Label("Selecione um arquivo para reproduzir.");

    private final Label playerTimeLabel =
            new Label("00:00 / 00:00");

    private final Slider seekSlider =
            new Slider(0, 100, 0);

    private final Slider volumeSlider =
            new Slider(0, 100, 70);

    private final Button playerPlayButton =
            new Button("▶  REPRODUZIR");

    private final Button playerStopButton =
            new Button("■  PARAR");

    private final Button playerPreviousButton =
            new Button("⏮  ANTERIOR");

    private final Button playerNextButton =
            new Button("⏭  PRÓXIMA");

    private MediaPlayer mediaPlayer;
    private MediaView mediaView;
    private StackPane videoStage;
    private Label videoPlaceholder;

    private volatile boolean videoDownloadMode = false;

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

        // FORMATO DE SAÍDA: MP3 OU MP4
        downloadFormatChoice.getItems().setAll(
                "Áudio MP3",
                "Vídeo MP4"
        );
        downloadFormatChoice.setValue("Áudio MP3");
        downloadFormatChoice.setPrefWidth(190);
        downloadFormatChoice.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-background-radius: 9px;"
        );
        downloadFormatChoice.valueProperty().addListener((obs, oldValue, newValue) -> {
            boolean video = "Vídeo MP4".equals(newValue);
            downloadButton.setText(
                    video ? "🚀  BAIXAR VÍDEO MP4" : "🚀  BAIXAR ÁUDIO MP3"
            );
        });

        Label formatLabel = new Label("FORMATO:");
        formatLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        HBox formatRow = new HBox(10, formatLabel, downloadFormatChoice);
        formatRow.setAlignment(Pos.CENTER_LEFT);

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
                        formatRow,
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

        Tab downloadTab = new Tab("⬇  Baixar", card);
        downloadTab.setClosable(false);

        Tab libraryTab = new Tab("♫  Biblioteca e player", createLibraryCard());
        libraryTab.setClosable(false);

        TabPane mainTabs = new TabPane(downloadTab, libraryTab);
        mainTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        mainTabs.setMaxWidth(Double.MAX_VALUE);

        VBox.setVgrow(mainTabs, Priority.ALWAYS);

        VBox root =
                new VBox(
                        20,
                        header,
                        mainTabs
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
        // Permite que a interface se ajuste à área visível sem forçar rolagem.
        root.setMinHeight(0);

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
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

        refreshLibrary();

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

        videoDownloadMode =
                "Vídeo MP4".equals(downloadFormatChoice.getValue());

        downloading = true;

        downloadFormatChoice.setDisable(true);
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
            downloadFormatChoice.setDisable(false);

            refreshLibrary();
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
        // FORMATO DE SAÍDA
        // =====================================================

        if (videoDownloadMode) {

            // Baixa vídeo e áudio separadamente para garantir uma conversão real.
            // O MKV intermediário obriga o yt-dlp a executar o VideoConvertor.
            // O resultado final será MP4 H.264 8-bit yuv420p + AAC.
            cmd.add("-f");
            cmd.add("bv+ba");

            cmd.add("--merge-output-format");
            cmd.add("mkv");

            cmd.add("--recode-video");
            cmd.add("mp4");

            cmd.add("--postprocessor-args");
            cmd.add("VideoConvertor:-c:v libx264 -profile:v baseline -pix_fmt yuv420p -preset veryfast -crf 23 -c:a aac -b:a 192k -movflags +faststart");

            append("🎬 Modo vídeo: convertendo para MP4 H.264/AAC compatível com o player.");

        } else {

            cmd.add("-x");

            cmd.add("--audio-format");
            cmd.add("mp3");

            cmd.add("--audio-quality");
            cmd.add("320K");

            append("🎵 Modo áudio: salvando em MP3.");
        }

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
        // SOBRESCRITA CONTROLADA
        // =====================================================

        if (videoDownloadMode) {
            // Substitui um MP4 antigo para garantir que a nova versão
            // convertida para H.264/AAC entre na biblioteca.
            cmd.add("--force-overwrites");
        } else {
            // Mantém o comportamento seguro para os arquivos MP3.
            cmd.add("--no-overwrites");
        }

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

            refreshLibrary();
        }
    }


    // =========================================================
    // BIBLIOTECA LOCAL E PLAYER
    // =========================================================

    private VBox createLibraryCard() {

        Label title = new Label("MINHA BIBLIOTECA");
        title.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Selecione uma música ou vídeo. Dê dois cliques para reproduzir."
        );
        description.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");

        libraryCountLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #334155;"
        );

        libraryList.setPlaceholder(
                new Label("Nenhum MP3 ou MP4 encontrado na pasta de destino.")
        );
        libraryList.setPrefHeight(300);
        libraryList.setMinHeight(170);
        libraryList.setStyle(
                "-fx-background-color: #f8fafc;" +
                "-fx-control-inner-background: #f8fafc;" +
                "-fx-border-color: #dbe4f0;" +
                "-fx-border-radius: 11px;" +
                "-fx-background-radius: 11px;"
        );

        libraryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Path item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                String artistFolder = item.getParent() == null
                        ? ""
                        : item.getParent().getFileName().toString();

                String icon = isVideoFile(item) ? "🎬" : "♫";
                setText(icon + "  " + item.getFileName() + "\\n" + artistFolder);
                setWrapText(true);
                setPrefHeight(48);
                setStyle("-fx-padding: 5px 8px;");
            }
        });

        libraryList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                playSelectedMedia();
            }
        });

        Button refreshButton = new Button("↻  ATUALIZAR");
        refreshButton.setStyle(buttonBlue());
        refreshButton.setOnAction(event -> refreshLibrary());

        Button openLibraryFolderButton = new Button("📁  ABRIR PASTA");
        openLibraryFolderButton.setStyle(buttonLight());
        openLibraryFolderButton.setOnAction(event -> openOutputFolder());

        HBox libraryActions = new HBox(8, refreshButton, openLibraryFolderButton);
        libraryActions.setAlignment(Pos.CENTER_LEFT);

        VBox libraryPanel = new VBox(
                8,
                libraryCountLabel,
                libraryList,
                libraryActions
        );
        libraryPanel.setMinWidth(270);
        libraryPanel.setPrefWidth(410);
        VBox.setVgrow(libraryList, Priority.ALWAYS);
        HBox.setHgrow(libraryPanel, Priority.ALWAYS);

        // PLAYER — cabeçalho compacto e área de reprodução em destaque.
        Label playerHeading = new Label("PLAYER INTEGRADO");
        playerHeading.setStyle(
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #64748b;"
        );

        Label playerFormat = new Label("MP3  /  MP4");
        playerFormat.setStyle(
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1d4ed8;" +
                "-fx-background-color: #eaf1ff;" +
                "-fx-background-radius: 20px;" +
                "-fx-padding: 4px 9px;"
        );

        HBox playerHeader = new HBox(playerHeading, playerFormat);
        playerHeader.setAlignment(Pos.CENTER_LEFT);
        playerHeader.setSpacing(8);
        HBox.setHgrow(playerHeading, Priority.ALWAYS);

        videoViewPlaceholderSetup();

        videoStage = new StackPane(mediaView, videoPlaceholder);
        videoStage.setMinHeight(72);
        videoStage.setPrefHeight(72);
        videoStage.setMaxHeight(210);
        videoStage.setMaxWidth(Double.MAX_VALUE);
        videoStage.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #080e1d, #17243d);" +
                "-fx-background-radius: 15px;" +
                "-fx-border-color: #263753;" +
                "-fx-border-radius: 15px;" +
                "-fx-border-width: 1px;"
        );

        mediaView.setPreserveRatio(true);
        mediaView.setSmooth(true);
        mediaView.fitWidthProperty().bind(videoStage.widthProperty().subtract(20));
        mediaView.fitHeightProperty().bind(videoStage.heightProperty().subtract(20));
        mediaView.setVisible(false);

        nowPlayingLabel.setWrapText(true);
        nowPlayingLabel.setMaxHeight(38);
        nowPlayingLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;" +
                "-fx-padding: 2px 2px 0 2px;"
        );

        playerTimeLabel.setStyle(
                "-fx-font-family: Consolas;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #64748b;"
        );

        seekSlider.setMaxWidth(Double.MAX_VALUE);
        seekSlider.setDisable(true);
        seekSlider.setStyle("-fx-accent: #f59e0b;");
        seekSlider.setOnMouseReleased(event -> seekToSelectedPosition());

        volumeSlider.setPrefWidth(115);
        volumeSlider.setMinWidth(75);
        volumeSlider.setStyle("-fx-accent: #2563eb;");
        volumeSlider.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (mediaPlayer != null) {
                mediaPlayer.setVolume(newValue.doubleValue() / 100.0);
            }
        });

        // Comandos secundários compactos e botão principal em destaque.
        playerPreviousButton.setText("⏮");
        playerPreviousButton.setTooltip(new javafx.scene.control.Tooltip("Faixa anterior"));
        playerPreviousButton.setMinSize(42, 40);
        playerPreviousButton.setPrefSize(42, 40);
        playerPreviousButton.setStyle(
                "-fx-background-color: #edf2fa;" +
                "-fx-text-fill: #334155;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 12px;" +
                "-fx-cursor: hand;"
        );
        playerPreviousButton.setOnAction(event -> playPreviousMedia());

        playerPlayButton.setText("▶  REPRODUZIR");
        playerPlayButton.setMinHeight(42);
        playerPlayButton.setPrefWidth(142);
        playerPlayButton.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #2563eb, #1d4ed8);" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 10px 15px;" +
                "-fx-background-radius: 13px;" +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.22), 9, 0.12, 0, 3);" +
                "-fx-cursor: hand;"
        );
        playerPlayButton.setOnAction(event -> togglePlayPause());

        playerStopButton.setText("■");
        playerStopButton.setTooltip(new javafx.scene.control.Tooltip("Parar reprodução"));
        playerStopButton.setMinSize(42, 40);
        playerStopButton.setPrefSize(42, 40);
        playerStopButton.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-text-fill: #64748b;" +
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 12px;" +
                "-fx-cursor: hand;"
        );
        playerStopButton.setOnAction(event -> stopMediaPlayback());

        playerNextButton.setText("⏭");
        playerNextButton.setTooltip(new javafx.scene.control.Tooltip("Próxima faixa"));
        playerNextButton.setMinSize(42, 40);
        playerNextButton.setPrefSize(42, 40);
        playerNextButton.setStyle(
                "-fx-background-color: #edf2fa;" +
                "-fx-text-fill: #334155;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 12px;" +
                "-fx-cursor: hand;"
        );
        playerNextButton.setOnAction(event -> playNextMedia());

        HBox playbackButtons = new HBox(
                10,
                playerPreviousButton,
                playerPlayButton,
                playerStopButton,
                playerNextButton
        );
        playbackButtons.setAlignment(Pos.CENTER);
        playbackButtons.setPadding(new Insets(1, 0, 1, 0));

        HBox timeline = new HBox(
                9,
                seekSlider,
                playerTimeLabel
        );
        timeline.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(seekSlider, Priority.ALWAYS);

        Label volumeIcon = new Label("🔊");
        volumeIcon.setStyle("-fx-font-size: 13px;");

        Label volumeText = new Label("VOLUME");
        volumeText.setStyle(
                "-fx-font-size: 9px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #64748b;"
        );

        HBox volumeLabel = new HBox(5, volumeIcon, volumeText);
        volumeLabel.setAlignment(Pos.CENTER_LEFT);

        HBox volumeRow = new HBox(volumeLabel, volumeSlider);
        volumeRow.setSpacing(9);
        volumeRow.setAlignment(Pos.CENTER);
        volumeRow.setPadding(new Insets(5, 10, 5, 10));
        volumeRow.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-background-radius: 10px;"
        );

        VBox playerBox = new VBox(
                7,
                playerHeader,
                videoStage,
                nowPlayingLabel,
                playbackButtons,
                timeline,
                volumeRow
        );
        playerBox.setMinWidth(320);
        playerBox.setPrefWidth(470);
        playerBox.setPadding(new Insets(12));
        playerBox.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #ffffff, #f8fafc);" +
                "-fx-background-radius: 16px;" +
                "-fx-border-color: #e2e8f0;" +
                "-fx-border-radius: 16px;" +
                "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.08), 14, 0.10, 0, 3);"
        );
        HBox.setHgrow(playerBox, Priority.ALWAYS);

        HBox libraryContent = new HBox(
                12,
                libraryPanel,
                playerBox
        );
        libraryContent.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(libraryContent, Priority.ALWAYS);

        VBox card = new VBox(
                9,
                title,
                description,
                libraryContent
        );
        card.setPadding(new Insets(16));
        card.setStyle(
                "-fx-background-color: #ffffff;" +
                "-fx-background-radius: 20px;" +
                "-fx-border-color: rgba(148,163,184,0.22);" +
                "-fx-border-radius: 20px;"
        );

        return card;
    }

    private void videoViewPlaceholderSetup() {
        mediaView = new MediaView();
        mediaView.setPreserveRatio(true);

        videoPlaceholder = new Label("JAVATUBE PLAYER\nSelecione uma música ou vídeo da biblioteca.");
        videoPlaceholder.setStyle(
                "-fx-text-fill: #cbd5e1;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-alignment: center;" +
                "-fx-alignment: center;"
        );
        videoPlaceholder.setWrapText(true);
        videoPlaceholder.setMaxWidth(Double.MAX_VALUE);
    }

    private void refreshLibrary() {

        List<Path> foundFiles = new ArrayList<>();

        try {
            if (Files.isDirectory(outputDir)) {
                try (Stream<Path> walk = Files.walk(outputDir)) {
                    walk.filter(Files::isRegularFile)
                            .filter(this::isSupportedMediaFile)
                            .forEach(foundFiles::add);
                }
            }
        } catch (IOException ex) {
            append("⚠ Não foi possível atualizar a biblioteca: " + ex.getMessage());
        }

        foundFiles.sort(
                Comparator.comparing(
                        path -> path.getFileName().toString().toLowerCase(Locale.ROOT)
                )
        );

        Platform.runLater(() -> {
            Path selected = libraryList.getSelectionModel().getSelectedItem();
            libraryFiles.setAll(foundFiles);

            if (selected != null && libraryFiles.contains(selected)) {
                libraryList.getSelectionModel().select(selected);
            }

            libraryCountLabel.setText(
                    libraryFiles.size() + " arquivo(s) na biblioteca"
            );
        });
    }

    private boolean isSupportedMediaFile(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".mp3") ||
                name.endsWith(".mp4") ||
                name.endsWith(".m4a") ||
                name.endsWith(".aac") ||
                name.endsWith(".wav") ||
                name.endsWith(".aif") ||
                name.endsWith(".aiff");
    }

    private boolean isVideoFile(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".mp4");
    }

    private void playSelectedMedia() {

        Path selected = libraryList.getSelectionModel().getSelectedItem();

        if (selected == null) {
            alert("Selecione um arquivo na biblioteca para reproduzir.");
            return;
        }

        if (!Files.isRegularFile(selected)) {
            alert("O arquivo selecionado não foi encontrado.");
            refreshLibrary();
            return;
        }

        try {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.dispose();
                mediaPlayer = null;
            }

            boolean video = isVideoFile(selected);

            Media media = new Media(selected.toUri().toString());
            MediaPlayer newPlayer = new MediaPlayer(media);
            mediaPlayer = newPlayer;
            mediaView.setMediaPlayer(newPlayer);

            // Mantém o MediaView ativo durante o carregamento do vídeo.
            mediaView.setVisible(video);
            videoPlaceholder.setVisible(video);
            videoPlaceholder.setText(
                    video
                            ? "CARREGANDO VÍDEO..."
                            : "♫  REPRODUZINDO ÁUDIO"
            );

            videoStage.setMinHeight(video ? 170 : 72);
            videoStage.setPrefHeight(video ? 190 : 72);
            videoStage.setMaxHeight(video ? 210 : 72);

            nowPlayingLabel.setText(
                    (video ? "🎬  " : "♫  ") + selected.getFileName() +
                    "\\n" + selected.getParent().getFileName()
            );

            seekSlider.setValue(0);
            seekSlider.setDisable(true);
            playerTimeLabel.setText("00:00 / 00:00");
            playerPlayButton.setText("⌛  CARREGANDO");

            newPlayer.setVolume(volumeSlider.getValue() / 100.0);

            // Os dois eventos são observados: falha ao analisar o arquivo
            // e falha ocorrida durante a inicialização/reprodução.
            boolean[] errorAlreadyShown = { false };

            Runnable handleMediaError = () -> {
                if (errorAlreadyShown[0]) {
                    return;
                }
                errorAlreadyShown[0] = true;

                Throwable failure = newPlayer.getError() != null
                        ? newPlayer.getError()
                        : media.getError();

                String message = failure == null || failure.getMessage() == null
                        ? "Formato ou codec não compatível com o player."
                        : failure.getMessage();

                append("❌ Erro ao reproduzir " + selected.getFileName() + ": " + message);

                Platform.runLater(() -> {
                    if (video) {
                        mediaView.setVisible(false);
                        videoPlaceholder.setText(
                                "NÃO FOI POSSÍVEL EXIBIR ESTE VÍDEO\n" +
                                "O arquivo pode usar um codec incompatível."
                        );
                        videoPlaceholder.setVisible(true);
                    }

                    playerPlayButton.setText("▶  REPRODUZIR");

                    alert(
                            "Não foi possível reproduzir este arquivo.\n\n" +
                            "Para vídeos, o JAVATUBE precisa de MP4 com vídeo H.264/AVC " +
                            "e áudio AAC. Baixe novamente o vídeo após atualizar o programa.\n\n" +
                            message
                    );
                });
            };

            media.setOnError(handleMediaError);
            newPlayer.setOnError(handleMediaError);

            // As dimensões podem ser notificadas depois da criação do MediaPlayer.
            // Zero significa "ainda desconhecido" e não deve esconder o MediaView.
            Runnable updateVideoView = () -> {
                if (!video) {
                    return;
                }

                int width = media.getWidth();
                int height = media.getHeight();

                if (width > 0 && height > 0) {
                    mediaView.setVisible(true);
                    videoPlaceholder.setVisible(false);
                    append("🎬 Vídeo reconhecido pelo JavaFX: " + width + "x" + height + ".");
                }
            };

            media.widthProperty().addListener((obs, oldWidth, newWidth) -> updateVideoView.run());
            media.heightProperty().addListener((obs, oldHeight, newHeight) -> updateVideoView.run());

            newPlayer.setOnReady(() -> {
                Duration total = newPlayer.getTotalDuration();

                seekSlider.setMax(
                        total == null || total.isUnknown()
                                ? 0
                                : Math.max(1, total.toMillis())
                );
                seekSlider.setDisable(total == null || total.isUnknown());
                playerTimeLabel.setText(
                        formatMediaTime(Duration.ZERO) + " / " + formatMediaTime(total)
                );

                if (video) {
                    append(
                            "🎞 Player pronto. Faixas detectadas: " +
                            media.getTracks().size() +
                            "; resolução atual: " +
                            media.getWidth() + "x" + media.getHeight() + "."
                    );
                    updateVideoView.run();
                }

                newPlayer.play();
            });

            newPlayer.setOnPlaying(() -> playerPlayButton.setText("⏸  PAUSAR"));
            newPlayer.setOnPaused(() -> playerPlayButton.setText("▶  CONTINUAR"));
            newPlayer.setOnStopped(() -> playerPlayButton.setText("▶  REPRODUZIR"));

            newPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                Duration total = newPlayer.getTotalDuration();
                if (!seekSlider.isValueChanging() && total != null && !total.isUnknown()) {
                    seekSlider.setValue(newTime.toMillis());
                }
                playerTimeLabel.setText(
                        formatMediaTime(newTime) + " / " + formatMediaTime(total)
                );
            });

            newPlayer.setOnEndOfMedia(this::playNextMedia);

        } catch (Exception ex) {
            append("❌ Falha ao abrir mídia: " + ex.getMessage());

            if (isVideoFile(selected)) {
                mediaView.setVisible(false);
                videoPlaceholder.setText(
                        "FORMATO DE VÍDEO NÃO COMPATÍVEL\n" +
                        "Baixe novamente em MP4 H.264 + AAC."
                );
                videoPlaceholder.setVisible(true);
            }

            playerPlayButton.setText("▶  REPRODUZIR");

            alert(
                    "Não foi possível abrir o arquivo selecionado.\n\n" +
                    "Para vídeos, use MP4 com vídeo H.264/AVC e áudio AAC.\n\n" +
                    ex.getMessage()
            );
        }
    }

    private void togglePlayPause() {
        if (mediaPlayer == null) {
            playSelectedMedia();
            return;
        }

        if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
            playerPlayButton.setText("▶  CONTINUAR");
        } else {
            mediaPlayer.play();
            playerPlayButton.setText("⏸  PAUSAR");
        }
    }

    private void stopMediaPlayback() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.seek(Duration.ZERO);
            playerPlayButton.setText("▶  REPRODUZIR");
            seekSlider.setValue(0);
        }
    }

    private void seekToSelectedPosition() {
        if (mediaPlayer != null && !seekSlider.isDisabled()) {
            mediaPlayer.seek(Duration.millis(seekSlider.getValue()));
        }
    }

    private void playNextMedia() {
        int index = libraryList.getSelectionModel().getSelectedIndex();
        if (index >= 0 && index + 1 < libraryFiles.size()) {
            libraryList.getSelectionModel().select(index + 1);
            playSelectedMedia();
        } else {
            stopMediaPlayback();
        }
    }

    private void playPreviousMedia() {
        if (mediaPlayer != null &&
                mediaPlayer.getCurrentTime() != null &&
                mediaPlayer.getCurrentTime().toSeconds() > 3) {
            mediaPlayer.seek(Duration.ZERO);
            return;
        }

        int index = libraryList.getSelectionModel().getSelectedIndex();
        if (index > 0) {
            libraryList.getSelectionModel().select(index - 1);
            playSelectedMedia();
        }
    }

    private String formatMediaTime(Duration duration) {
        if (duration == null || duration.isUnknown() || duration.isIndefinite()) {
            return "00:00";
        }

        long totalSeconds = Math.max(0, (long) duration.toSeconds());
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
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

        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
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