package studio.photoai.engine;

import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.awt.image.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.ImageOutputStream;

/** Original synthetic patterns, CC0-1.0; no photographs or external test data. */
final class IngestionCorpus {
    record Sample(Path path, String format, int bits, int bands, String compression) {}
    static List<Sample> generate(Path directory) throws IOException {
        Files.createDirectories(directory);
        var samples = new ArrayList<Sample>();
        for (boolean gray : new boolean[]{false, true}) {
            for (boolean progressive : new boolean[]{false, true}) {
                add(samples, directory, "JPEG", 8, gray, false, progressive ? "progressive" : "baseline");
            }
            for (int bits : new int[]{8, 16}) {
                add(samples, directory, "PNG", bits, gray, false, "Deflate");
                if (!gray) add(samples, directory, "PNG", bits, false, true, "Deflate");
                for (String compression : new String[]{"None", "LZW", "Deflate"}) {
                    add(samples, directory, "TIFF", bits, gray, false, compression);
                }
            }
        }
        var manifest = new StringBuilder("name,format,bits,bands,compression\n");
        for (var sample : samples) manifest.append(sample.path().getFileName()).append(',')
            .append(sample.format()).append(',').append(sample.bits()).append(',')
            .append(sample.bands()).append(',').append(sample.compression()).append('\n');
        Files.writeString(directory.resolve("manifest.csv"), manifest);
        return List.copyOf(samples);
    }
    private static void add(List<Sample> samples, Path directory, String format, int bits,
                            boolean gray, boolean alpha, String compression) throws IOException {
        var image = pattern(bits, gray, alpha);
        String name = format.toLowerCase(Locale.ROOT) + "-" + (gray ? "gray" : alpha ? "rgba" : "rgb")
            + "-" + bits + "-" + compression.toLowerCase(Locale.ROOT) + "." + format.toLowerCase(Locale.ROOT);
        Path output = directory.resolve(name);
        write(output, image, format, compression);
        samples.add(new Sample(output, format, bits, image.getRaster().getNumBands(), compression));
    }
    static BufferedImage pattern(int bits, boolean gray, boolean alpha) {
        int type = bits == 16 ? DataBuffer.TYPE_USHORT : DataBuffer.TYPE_BYTE;
        var space = ColorSpace.getInstance(gray ? ColorSpace.CS_GRAY : ColorSpace.CS_sRGB);
        var model = new ComponentColorModel(space, alpha, false,
            alpha ? Transparency.TRANSLUCENT : Transparency.OPAQUE, type);
        var raster = Raster.createInterleavedRaster(type, 37, 23, model.getNumComponents(), null);
        int maximum = bits == 16 ? 65535 : 255;
        for (int y = 0; y < 23; y++) for (int x = 0; x < 37; x++) {
            for (int band = 0; band < model.getNumComponents(); band++) {
                raster.setSample(x, y, band, (x * 1013L + y * 233L + band * 7919L) % (maximum + 1));
            }
        }
        return new BufferedImage(model, raster, false, null);
    }
    static void write(Path output, BufferedImage image, String format, String compression) throws IOException {
        var writers = ImageIO.getImageWritersByFormatName(format);
        ImageWriter writer = null;
        while (writers.hasNext()) {
            var candidate = writers.next();
            if (candidate.getClass().getName().startsWith("com.sun.imageio.plugins.")) { writer = candidate; break; }
            candidate.dispose();
        }
        if (writer == null) throw new IOException("JDK fixture writer unavailable: " + format);
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(output.toFile())) {
            writer.setOutput(stream);
            var params = writer.getDefaultWriteParam();
            if (format.equals("TIFF") && !compression.equals("None")) {
                params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                params.setCompressionType(compression);
            } else if (format.equals("TIFF")) {
                params.setCompressionMode(ImageWriteParam.MODE_DISABLED);
            } else if (format.equals("JPEG")) {
                params.setProgressiveMode(compression.equals("progressive")
                    ? ImageWriteParam.MODE_DEFAULT : ImageWriteParam.MODE_DISABLED);
            }
            writer.write(null, new IIOImage(image, null, null), params);
        } finally { writer.dispose(); }
    }
}
