package Model;

import java.io.File;
import java.nio.file.*;

/** Location of the data folder: "data" next to the JAR (or the project folder when run from an IDE). */
public final class DataPaths {
    private DataPaths() {}
    public static final String HISTORY_FILE = "History-DataBase_Tempalte - Game.csv";

    /**
     * Finds the folder that holds the history file and the other saved data, creating it if needed.
     *
     * @return the existing "data" folder next to the JAR or one level up, otherwise a new one next to the JAR
     */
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
