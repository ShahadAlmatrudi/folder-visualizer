package com.code.foldervisualizer;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** The window: chooses a folder, scans it in the background and shows it with the selected strategy. */
public class FolderVisualizerApp extends Application {
    private final List<VisualizationStrategy> strategies = List.of(
            new TreemapVisualizationStrategy(),
            new BarChartVisualizationStrategy(),
            new TreeVisualizationStrategy());
    private VisualizationStrategy strategy = strategies.get(0);

    private final StackPane canvas = new StackPane();
    private final HBox breadcrumbs = new HBox(4);
    private final HBox viewButtons = new HBox();
    private final VBox sidebar = new VBox(10);
    private final Label status = new Label();
    private final PauseTransition resizeDelay = new PauseTransition(Duration.millis(90));

    private Stage stage;
    private FolderItem current;
    private Task<FolderItem> scan;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app");
        root.setTop(createHeader());
        root.setCenter(createMain());
        root.setRight(sidebar);
        sidebar.getStyleClass().add("sidebar");
        acceptDroppedFolders(root);

        Scene scene = new Scene(root, 1120, 720);
        scene.getStylesheets().add(getClass().getResource("app.css").toExternalForm());
        stage.setTitle("Folder Visualizer");
        stage.setMinWidth(820);
        stage.setMinHeight(520);
        stage.setScene(scene);
        stage.show();
        showWelcome();

        // Redraw after resizing stops, so the tiles always fill the window
        resizeDelay.setOnFinished(event -> draw());
        canvas.widthProperty().addListener((property, before, after) -> resizeDelay.playFromStart());
        canvas.heightProperty().addListener((property, before, after) -> resizeDelay.playFromStart());

        if (getParameters().getRaw().contains("--screenshots")) takeScreenshots(scene);
    }

    @Override
    public void stop() {
        if (scan != null) scan.cancel();
    }

    // ---------- layout ----------

    private Node createHeader() {
        Label title = new Label("Folder Visualizer");
        title.getStyleClass().add("title");

        ToggleGroup group = new ToggleGroup();
        for (VisualizationStrategy option : strategies) {
            ToggleButton button = new ToggleButton(option.name());
            button.getStyleClass().add("view-button");
            button.setToggleGroup(group);
            button.setSelected(option == strategy);
            button.setOnAction(event -> {
                button.setSelected(true);
                strategy = option;
                draw();
            });
            viewButtons.getChildren().add(button);
        }
        viewButtons.getChildren().get(0).getStyleClass().add("first");
        viewButtons.getChildren().get(strategies.size() - 1).getStyleClass().add("last");
        viewButtons.setAlignment(Pos.CENTER);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Button choose = new Button("Choose folder");
        choose.getStyleClass().add("primary");
        choose.setOnAction(event -> chooseFolder());

        HBox header = new HBox(18, title, space, viewButtons, choose);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private Node createMain() {
        breadcrumbs.setAlignment(Pos.CENTER_LEFT);
        breadcrumbs.setMinHeight(34);
        canvas.setMinSize(0, 0);
        VBox.setVgrow(canvas, Priority.ALWAYS);
        status.getStyleClass().add("muted");
        VBox main = new VBox(12, breadcrumbs, canvas, status);
        main.getStyleClass().add("main");
        return main;
    }

    private void showWelcome() {
        setLoaded(false);
        Label heading = new Label("See what is taking up space");
        heading.getStyleClass().add("heading");
        Label text = new Label("Choose a folder, or drop one here. Only names and sizes are read, never the contents.");
        text.getStyleClass().add("muted");
        text.setWrapText(true);
        Button choose = new Button("Choose folder");
        choose.getStyleClass().add("primary");
        choose.setOnAction(event -> chooseFolder());
        Button sample = new Button("Try a sample");
        sample.setOnAction(event -> open(SampleFolder.create()));
        HBox buttons = new HBox(10, choose, sample);
        buttons.setAlignment(Pos.CENTER);
        VBox welcome = new VBox(16, heading, text, buttons);
        welcome.setAlignment(Pos.CENTER);
        canvas.getChildren().setAll(welcome);
    }

    private void setLoaded(boolean loaded) {
        for (Node node : List.of(sidebar, viewButtons)) {
            node.setVisible(loaded);
            node.setManaged(loaded);
        }
    }

    // ---------- choosing and scanning ----------

    private void chooseFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose a folder");
        File chosen = chooser.showDialog(stage);
        if (chosen != null) startScan(chosen.toPath());
    }

    private void acceptDroppedFolders(Node target) {
        target.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        });
        target.setOnDragDropped(event -> {
            event.getDragboard().getFiles().stream().filter(File::isDirectory).findFirst()
                    .ifPresent(folder -> startScan(folder.toPath()));
            event.setDropCompleted(true);
            event.consume();
        });
    }

    /** Scans on another thread, so the window keeps responding with very large folders. */
    private void startScan(Path folder) {
        if (scan != null) scan.cancel();
        long[] unreadable = new long[1];
        Task<FolderItem> task = new Task<>() {
            @Override
            protected FolderItem call() {
                updateMessage("Reading files");
                FolderScanner scanner = new FolderScanner(
                        files -> updateMessage(String.format("%,d files read", files)), this::isCancelled);
                FolderItem result = scanner.scan(folder);
                unreadable[0] = scanner.getUnreadableCount();
                return result;
            }
        };
        task.setOnSucceeded(event -> {
            open(task.getValue());
            if (unreadable[0] > 0) {
                status.setText(status.getText() + String.format(". %,d items could not be read", unreadable[0]));
            }
        });
        task.setOnFailed(event -> {
            showWelcome();
            status.setText("That folder could not be read. Try another one.");
        });
        scan = task;
        showProgress(task);

        Thread thread = new Thread(task, "folder-scan");
        thread.setDaemon(true);
        thread.start();
    }

    private void showProgress(Task<FolderItem> task) {
        current = null;
        setLoaded(false);
        breadcrumbs.getChildren().clear();
        status.setText("");
        Label message = new Label();
        message.textProperty().bind(task.messageProperty());
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setMaxSize(52, 52);
        Button cancel = new Button("Cancel");
        cancel.setOnAction(event -> {
            task.cancel();
            showWelcome();
        });
        VBox box = new VBox(16, spinner, message, cancel);
        box.setAlignment(Pos.CENTER);
        canvas.getChildren().setAll(box);
    }

    // ---------- showing a folder ----------

    private void open(FolderItem folder) {
        current = folder;
        setLoaded(true);
        fillBreadcrumbs();
        fillSidebar();
        status.setText(String.format("%s in %,d files", folder.getFormattedSize(), folder.countFiles()));
        Platform.runLater(this::draw);
    }

    private void draw() {
        if (current == null) return;
        if (current.getSize() == 0) {
            Label empty = new Label("This folder has nothing to show.");
            empty.getStyleClass().add("muted");
            canvas.getChildren().setAll(empty);
            return;
        }
        canvas.getChildren().setAll(strategy.render(current, canvas.getWidth(), canvas.getHeight(), this::select));
    }

    private void select(FSItem item) {
        if (item instanceof FolderItem folder) {
            open(folder);
        } else {
            status.setText(item.getName() + ", " + item.getFormattedSize() + "  " + item.getPath());
        }
    }

    private void fillBreadcrumbs() {
        Deque<FolderItem> path = new ArrayDeque<>();
        for (FolderItem folder = current; folder != null; folder = folder.getParent()) path.addFirst(folder);
        breadcrumbs.getChildren().clear();
        for (FolderItem folder : path) {
            if (!breadcrumbs.getChildren().isEmpty()) {
                Label separator = new Label("/");
                separator.getStyleClass().add("muted");
                breadcrumbs.getChildren().add(separator);
            }
            Button step = new Button(folder.getName());
            step.getStyleClass().add("crumb");
            step.setDisable(folder == current);
            step.setOnAction(event -> open(folder));
            breadcrumbs.getChildren().add(step);
        }
    }

    private void fillSidebar() {
        sidebar.getChildren().setAll(section("Kinds of files"));
        FileKind.sizesIn(current).entrySet().stream()
                .sorted(Map.Entry.<FileKind, Long>comparingByValue().reversed())
                .forEach(entry -> sidebar.getChildren().add(
                        line(entry.getKey().color(), entry.getKey().label(), FSItem.formatSize(entry.getValue()))));

        Label largest = section("Largest files");
        largest.getStyleClass().add("spaced");
        sidebar.getChildren().add(largest);
        for (FileItem file : current.largestFiles(8)) {
            HBox line = line(file.getKind().color(), file.getName(), file.getFormattedSize());
            line.getStyleClass().add("clickable");
            line.setOnMouseClicked(event -> select(file));
            sidebar.getChildren().add(line);
        }
    }

    private Label section(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section");
        return label;
    }

    private HBox line(String color, String name, String value) {
        Region dot = new Region();
        dot.setMinSize(12, 12);
        dot.setMaxSize(12, 12);
        dot.setStyle("-fx-background-radius: 3; -fx-background-color: " + color + ";");
        Label left = new Label(name);
        left.setMinWidth(0);
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Label right = new Label(value);
        right.getStyleClass().add("muted");
        right.setMinWidth(Region.USE_PREF_SIZE);
        HBox line = new HBox(10, dot, left, space, right);
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }

    // ---------- README pictures ----------

    private record Shot(String name, Runnable prepare) { }

    /** Shows the sample folder in each view, saves the pictures in docs, then closes. */
    private void takeScreenshots(Scene scene) {
        FolderItem sample = SampleFolder.create();
        Deque<Shot> shots = new ArrayDeque<>();
        shots.add(new Shot("treemap", () -> open(sample)));
        shots.add(new Shot("bars", () -> showView(1)));
        shots.add(new Shot("tree", () -> showView(2)));
        takeNext(scene, shots);
    }

    private void showView(int index) {
        ((ToggleButton) viewButtons.getChildren().get(index)).fire();
    }

    private void takeNext(Scene scene, Deque<Shot> shots) {
        if (shots.isEmpty()) {
            Platform.exit();
            return;
        }
        Shot shot = shots.remove();
        shot.prepare().run();
        PauseTransition wait = new PauseTransition(Duration.millis(900));
        wait.setOnFinished(event -> {
            Path file = Path.of("docs", shot.name() + ".png");
            try {
                Screenshots.save(scene, file);
                System.out.println("Saved " + file);
            } catch (IOException e) {
                System.err.println("Could not save " + file + ": " + e.getMessage());
            }
            takeNext(scene, shots);
        });
        wait.play();
    }

    public static void main(String[] args) {
        // ImageIO is only used to write PNG files, so keep AWT from starting its own window system
        System.setProperty("java.awt.headless", "true");
        launch(args);
    }
}
