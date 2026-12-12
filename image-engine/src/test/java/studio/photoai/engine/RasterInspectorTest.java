package studio.photoai.engine;

import static org.junit.jupiter.api.Assertions.*;
import static studio.photoai.engine.IngestionFailure.Code.*;
import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.awt.image.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.FileImageOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RasterInspectorTest {
    @TempDir Path temporary;
    @Test void acceptsEveryInitialVariantWithoutChangingOriginalBytes() throws Exception {
        var inspector = new RasterInspector();
        for (var sample : IngestionCorpus.generate(temporary)) {
            byte[] before = Files.readAllBytes(sample.path());
            var decoded = inspector.decode(sample.path(), sample.path().getFileName().toString());
            assertEquals(sample.format(), decoded.format());
            assertEquals(sample.bits(), decoded.bitDepth());
            assertEquals(37, decoded.image().getWidth());
            assertArrayEquals(before, Files.readAllBytes(sample.path()));
            decoded.image().flush();
        }
    }
    @Test void rejectsTruncationMislabelledFilesAndLimitsIndependently() throws Exception {
        var samples = IngestionCorpus.generate(temporary);
        var inspector = new RasterInspector();
        for (String format : List.of("JPEG", "PNG", "TIFF")) {
            var sample = samples.stream().filter(s -> s.format().equals(format)).findFirst().orElseThrow();
            byte[] bytes = Files.readAllBytes(sample.path());
            Path truncated = temporary.resolve("truncated." + format.toLowerCase(Locale.ROOT));
            Files.write(truncated, Arrays.copyOf(bytes, bytes.length / 2));
            assertThrows(IngestionFailure.class, () -> inspector.decode(truncated, truncated.getFileName().toString()));
            assertEquals(EXTENSION_MISMATCH, assertThrows(IngestionFailure.class,
                () -> inspector.decode(sample.path(), "fake.raw")).code());
            assertEquals(LIMIT_EXCEEDED, assertThrows(IngestionFailure.class,
                () -> new RasterInspector(new RasterInspector.Limits(1, 10000, 1000)).decode(sample.path(), sample.path().getFileName().toString())).code());
            assertEquals(LIMIT_EXCEEDED, assertThrows(IngestionFailure.class,
                () -> new RasterInspector(new RasterInspector.Limits(100000, 10, 1000)).decode(sample.path(), sample.path().getFileName().toString())).code());
        }
        var good = samples.getFirst();
        assertNotNull(inspector.decode(good.path(), good.path().getFileName().toString()).image());
    }
    @Test void rejectsPngCrcDamageAndUnadvertisedFormats() throws Exception {
        var png = IngestionCorpus.generate(temporary).stream().filter(s -> s.format().equals("PNG")).findFirst().orElseThrow();
        byte[] bytes = Files.readAllBytes(png.path()); bytes[bytes.length - 1] ^= 1;
        Files.write(png.path(), bytes);
        assertEquals(CORRUPT_IMAGE, assertThrows(IngestionFailure.class,
            () -> new RasterInspector().decode(png.path(), "photo.png")).code());
        for (String name : List.of("photo.raw", "photo.webp")) {
            Path file = temporary.resolve(name); Files.writeString(file, "RIFF1234WEBPunsupported");
            assertEquals(UNSUPPORTED_FORMAT, assertThrows(IngestionFailure.class,
                () -> new RasterInspector().decode(file, name)).code());
        }
    }
    @Test void rejectsMultipageTiffAndFourComponentJpeg() throws Exception {
        Path multi = temporary.resolve("multi.tiff");
        var writer = ImageIO.getImageWritersByFormatName("TIFF").next();
        try (var output = new FileImageOutputStream(multi.toFile())) {
            writer.setOutput(output); writer.prepareWriteSequence(null);
            for (int i = 0; i < 2; i++) writer.writeToSequence(new IIOImage(IngestionCorpus.pattern(8, false, false), null, null), writer.getDefaultWriteParam());
            writer.endWriteSequence();
        } finally { writer.dispose(); }
        assertEquals(UNSUPPORTED_VARIANT, assertThrows(IngestionFailure.class,
            () -> new RasterInspector().decode(multi, "multi.tiff")).code());
        var jpeg = IngestionCorpus.generate(temporary).getFirst();
        byte[] bytes = Files.readAllBytes(jpeg.path());
        for (int i = 0; i < bytes.length - 10; i++) if ((bytes[i] & 255) == 255 && (bytes[i+1] & 255) == 0xc0) {
            bytes[i + 9] = 4; break;
        }
        Files.write(jpeg.path(), bytes);
        assertEquals(UNSUPPORTED_VARIANT, assertThrows(IngestionFailure.class,
            () -> new RasterInspector().decode(jpeg.path(), "cmyk.jpg")).code());
    }
    @Test void rejectsFloatingPointTiffAndTiffCompressionOutsideTheMatrix() throws Exception {
        var model = new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), false, false,
            Transparency.OPAQUE, DataBuffer.TYPE_FLOAT);
        var layout = new PixelInterleavedSampleModel(DataBuffer.TYPE_FLOAT, 37, 23, 3, 37 * 3, new int[]{0,1,2});
        var raster = Raster.createWritableRaster(layout, new DataBufferFloat(37 * 23 * 3), null);
        Path floating = temporary.resolve("float.tiff");
        IngestionCorpus.write(floating, new BufferedImage(model, raster, false, null), "TIFF", "None");
        assertEquals(UNSUPPORTED_VARIANT, assertThrows(IngestionFailure.class,
            () -> new RasterInspector().decode(floating, "float.tiff")).code());
        Path packbits = temporary.resolve("packbits.tiff");
        IngestionCorpus.write(packbits, IngestionCorpus.pattern(8, false, false), "TIFF", "PackBits");
        assertEquals(UNSUPPORTED_VARIANT, assertThrows(IngestionFailure.class,
            () -> new RasterInspector().decode(packbits, "packbits.tiff")).code());
    }
}
