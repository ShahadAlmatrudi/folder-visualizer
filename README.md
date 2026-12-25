<div align="center">

# Folder Visualizer

See what is taking up space in a folder.

<img src="https://github.com/ShahadAlmatrudi/folder-visualizer/actions/workflows/tests.yml/badge.svg?branch=main" alt="Tests">
<img src="https://img.shields.io/badge/Java-17%2B-3E4A2F" alt="Java 17 or newer">
<img src="https://img.shields.io/badge/JavaFX-55633F" alt="JavaFX">

</div>

![Treemap view of the sample folder](docs/treemap.png)

## What it does

- Shows a folder in three ways: a treemap, sorted bars and an expandable tree
- Opens any subfolder with a click, with a path at the top to go back
- Breaks the space down by kind of file and lists the largest files
- Scans in the background with a live count, and can be cancelled
- Accepts a folder dropped onto the window
- Includes a made-up sample folder to try it with

It reads names and sizes only. It never opens, changes or deletes your files.

## Two more views

| Bars, to compare sizes | Tree, to see where things are |
| --- | --- |
| ![Bars view](docs/bars.png) | ![Tree view](docs/tree.png) |

## Run it

You need Java 17 or newer.

```bash
./mvnw javafx:run
```

Run the tests with `./mvnw test`.

## How it is built

- **Composite:** `FileItem` and `FolderItem` share the `FSItem` base class, so a folder's size is the sum of its children at any depth.
- **Strategy:** each view implements `VisualizationStrategy`. A new view needs one new class and one line in `FolderVisualizerApp`.
- **Treemap:** `TreemapLayout` uses the squarified algorithm (Bruls, Huizing and van Wijk), which keeps tiles close to square and easier to compare.
- **Scanning:** `FolderScanner` runs in a JavaFX `Task`, skips symbolic links to avoid loops, and counts items it had no permission to read.

Made with Java, JavaFX, Maven and JUnit. It began as university coursework.
