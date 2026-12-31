package View;

import static org.junit.Assert.assertEquals;

import Model.Animal;
import Model.Certificate;
import Model.Difficulty;
import Model.HistoryRecord;
import Model.Player;
import java.awt.image.BufferedImage;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link CertificateImage} (bonus: winner certificate): the size of the picture and the
 * winner's color. No window is opened and no file is written. Test IDs CI-01 and CI-02, one assert each. Developer: Samah.
 */
public class CertificateImageTest {
    private static BufferedImage certificate(Animal a) {
        HistoryRecord game = new HistoryRecord(7, Difficulty.EASY, "31/12/2026;18:05:09", new String[]{"Samah", "Habib", "", ""}, "00:12:30");
        return CertificateImage.draw(new Certificate(new Player("Samah", a), game), a);
    }

    /** CI-01: the certificate picture has its full size. */
    @Test
    public void size() {
        BufferedImage img = certificate(Animal.CAT);
        assertEquals("1600x1100", img.getWidth() + "x" + img.getHeight());
    }

    /** CI-02: the border of the certificate has the winner's color. */
    @Test
    public void borderHasTheWinnersColor() {
        assertEquals(Theme.board(Animal.FROG).getRGB(), certificate(Animal.FROG).getRGB(CertificateImage.WIDTH / 2, 80));
    }
}
