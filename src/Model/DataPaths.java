package Model;

import java.io.File;
import java.nio.file.*;

/** Location of the data folder: "data" next to the JAR (or the project folder when run from an IDE). */
public final class DataPaths {
    private DataPaths() {}
    public static final String HISTORY_FILE = "History-DataBase_Tempalte - Game.csv";

    public static Path dataDir() {
        try {
            Path here = Paths.get(DataPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path base = Files.isDirectory(here) ? here.getParent() : here.getParent();   // bin/ or the JAR's folder
            if (base != null && Files.isDirectory(base.resolve("data"))) return base.resolve("data");
            if (base != null && base.getParent() != null && Files.isDirectory(base.getParent().resolve("data"))) return base.getParent().resolve("data");
            Path d = (base != null ? base : Paths.get(".")).resolve("data");
            Files.createDirectories(d); return d;
        } catch (Exception e) {
            File d = new File("data"); d.mkdirs(); return d.toPath();
        }
    }
}
