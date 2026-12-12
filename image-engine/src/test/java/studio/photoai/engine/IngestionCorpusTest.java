package studio.photoai.engine;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class IngestionCorpusTest {
    @Test void generatesTheInitialMatrixWithIndependentJdkWriters() throws Exception {
        var samples = IngestionCorpus.generate(Path.of("target", "ingestion-corpus"));
        assertEquals(22, samples.size());
        for (var sample : samples) {
            try (var stream = ImageIO.createImageInputStream(sample.path().toFile())) {
                var readers = ImageIO.getImageReaders(stream);
                assertTrue(readers.hasNext(), sample.path().toString());
                var reader = readers.next();
                try {
                    reader.setInput(stream);
                    assertEquals(1, reader.getNumImages(true));
                    var image = reader.read(0);
                    assertEquals(37, image.getWidth());
                    assertEquals(23, image.getHeight());
                    assertEquals(sample.bands(), image.getRaster().getNumBands());
                    for (int bits : image.getSampleModel().getSampleSize()) assertEquals(sample.bits(), bits);
                } finally { reader.dispose(); }
            }
        }
        assertTrue(Files.size(Path.of("target", "ingestion-corpus", "manifest.csv")) > 0);
    }
}
