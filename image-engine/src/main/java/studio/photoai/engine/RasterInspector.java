package studio.photoai.engine;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.FileImageInputStream;
import org.w3c.dom.Node;
import static studio.photoai.engine.IngestionFailure.Code.*;

/** Bounded raster validation. The caller runs decoding in an isolated, timed process. */
public final class RasterInspector {
    public record Limits(long maxBytes, long maxPixels, int maxDimension) {
        public Limits {
            if (maxBytes < 1 || maxPixels < 1 || maxDimension < 1) throw new IllegalArgumentException("Invalid limits");
        }
        public static Limits initial() { return new Limits(256L * 1024 * 1024, 64_000_000, 32768); }
    }
    public record Decoded(String format, int bitDepth, BufferedImage image, ICC_Profile profile) {}
    private final Limits limits;
    public RasterInspector() { this(Limits.initial()); }
    public RasterInspector(Limits limits) { this.limits = limits; }

    public Decoded decode(Path snapshot, String originalName) throws IOException {
        long size = Files.size(snapshot);
        if (size > limits.maxBytes()) throw new IngestionFailure(LIMIT_EXCEEDED);
        if (size < 8) throw new IngestionFailure(CORRUPT_IMAGE);
        String format = signature(snapshot);
        String name = originalName.toLowerCase(Locale.ROOT);
        boolean matches = switch (format) {
            case "JPEG" -> name.endsWith(".jpg") || name.endsWith(".jpeg");
            case "PNG" -> name.endsWith(".png");
            case "TIFF" -> name.endsWith(".tif") || name.endsWith(".tiff");
            default -> false;
        };
        if (!matches) throw new IngestionFailure(EXTENSION_MISMATCH);
        try {
            if (format.equals("JPEG")) checkJpeg(snapshot);
            if (format.equals("PNG")) checkPng(snapshot);
            ICC_Profile profile = EmbeddedProfile.read(snapshot, format);
            try (var input = new FileImageInputStream(snapshot.toFile())) {
                var candidates = ImageIO.getImageReaders(input);
                if (!candidates.hasNext()) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                var reader = candidates.next();
                try {
                    reader.setInput(input, false, false);
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    checkDimensions(width, height);
                    if (reader.getNumImages(true) != 1) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    if (format.equals("TIFF")) checkTiff(reader.getImageMetadata(0));
                    var raw = reader.getRawImageType(0);
                    if (raw == null) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    int bits = raw.getSampleModel().getSampleSize(0);
                    int color = raw.getColorModel().getColorSpace().getType();
                    if ((bits != 8 && bits != 16) || (format.equals("JPEG") && bits != 8)
                            || (color != ColorSpace.TYPE_RGB && color != ColorSpace.TYPE_GRAY)) {
                        throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    }
                    for (int sampleBits : raw.getSampleModel().getSampleSize()) {
                        if (sampleBits != bits) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    }
                    var warnings = new ArrayList<String>();
                    reader.addIIOReadWarningListener((source, warning) -> warnings.add(warning));
                    BufferedImage image = reader.read(0);
                    if (image == null || image.getWidth() != width || image.getHeight() != height || !warnings.isEmpty()) {
                        if (image != null) image.flush();
                        throw new IngestionFailure(CORRUPT_IMAGE);
                    }
                    return new Decoded(format, bits, image, profile);
                } finally { reader.dispose(); }
            }
        } catch (IngestionFailure safe) { throw safe;
        } catch (IOException | RuntimeException unsafe) { throw new IngestionFailure(CORRUPT_IMAGE); }
    }

    private void checkDimensions(int width, int height) throws IngestionFailure {
        if (width < 1 || height < 1) throw new IngestionFailure(CORRUPT_IMAGE);
        if (width > limits.maxDimension() || height > limits.maxDimension()
                || (long) width * height > limits.maxPixels()) throw new IngestionFailure(LIMIT_EXCEEDED);
    }
    private static String signature(Path input) throws IOException {
        try (var stream = Files.newInputStream(input)) {
            byte[] header = stream.readNBytes(8);
            if ((header[0] & 255) == 255 && (header[1] & 255) == 216) return "JPEG";
            if (Arrays.equals(header, new byte[]{(byte)137,80,78,71,13,10,26,10})) return "PNG";
            if ((header[0] == 'I' && header[1] == 'I' && header[2] == 42 && header[3] == 0)
                || (header[0] == 'M' && header[1] == 'M' && header[2] == 0 && header[3] == 42)) return "TIFF";
            throw new IngestionFailure(UNSUPPORTED_FORMAT);
        }
    }
    private void checkJpeg(Path path) throws IOException {
        try (var in = new RandomAccessFile(path.toFile(), "r")) {
            in.seek(in.length() - 2);
            if (in.readUnsignedShort() != 0xffd9) throw new IngestionFailure(CORRUPT_IMAGE);
            in.seek(2);
            boolean frame = false;
            while (in.getFilePointer() < in.length() - 2) {
                if (in.readUnsignedByte() != 255) throw new IngestionFailure(CORRUPT_IMAGE);
                int marker;
                do { marker = in.readUnsignedByte(); } while (marker == 255);
                if (marker == 0xda) break;
                int length = in.readUnsignedShort();
                long next = in.getFilePointer() + length - 2;
                if (length < 2 || next > in.length()) throw new IngestionFailure(CORRUPT_IMAGE);
                if (marker >= 0xc0 && marker <= 0xcf && marker != 0xc4 && marker != 0xc8 && marker != 0xcc) {
                    if (marker != 0xc0 && marker != 0xc2) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    if (length < 8) throw new IngestionFailure(CORRUPT_IMAGE);
                    int precision = in.readUnsignedByte(), height = in.readUnsignedShort(), width = in.readUnsignedShort();
                    int components = in.readUnsignedByte();
                    if (precision != 8 || (components != 1 && components != 3)) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    checkDimensions(width, height);
                    frame = true;
                }
                in.seek(next);
            }
            if (!frame) throw new IngestionFailure(CORRUPT_IMAGE);
        }
    }
    private void checkPng(Path path) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            in.skipNBytes(8);
            boolean header = false, data = false, end = false;
            byte[] buffer = new byte[8192];
            while (!end) {
                long length = Integer.toUnsignedLong(in.readInt());
                if (length > limits.maxBytes() || length > Files.size(path)) throw new IngestionFailure(CORRUPT_IMAGE);
                byte[] type = in.readNBytes(4);
                if (type.length != 4) throw new IngestionFailure(CORRUPT_IMAGE);
                String tag = new String(type, StandardCharsets.US_ASCII);
                if (!header && !tag.equals("IHDR")) throw new IngestionFailure(CORRUPT_IMAGE);
                var crc = new CRC32(); crc.update(type);
                if (tag.equals("IHDR")) {
                    if (header || length != 13) throw new IngestionFailure(CORRUPT_IMAGE);
                    byte[] fields = in.readNBytes(13);
                    if (fields.length != 13) throw new IngestionFailure(CORRUPT_IMAGE);
                    crc.update(fields);
                    var bytes = new DataInputStream(new ByteArrayInputStream(fields));
                    checkDimensions(bytes.readInt(), bytes.readInt());
                    int bits = bytes.readUnsignedByte(), color = bytes.readUnsignedByte();
                    if ((bits != 8 && bits != 16) || !Set.of(0,2,4,6).contains(color)) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    if (bytes.readUnsignedByte() != 0 || bytes.readUnsignedByte() != 0 || bytes.readUnsignedByte() > 1) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    header = true;
                } else {
                    if (tag.equals("acTL")) throw new IngestionFailure(UNSUPPORTED_VARIANT);
                    if (tag.equals("IDAT")) data = true;
                    if (tag.equals("IEND")) { if (length != 0 || !data) throw new IngestionFailure(CORRUPT_IMAGE); end = true; }
                    long remaining = length;
                    while (remaining > 0) {
                        int count = in.read(buffer, 0, (int)Math.min(buffer.length, remaining));
                        if (count < 0) throw new IngestionFailure(CORRUPT_IMAGE);
                        crc.update(buffer, 0, count); remaining -= count;
                    }
                }
                if (Integer.toUnsignedLong(in.readInt()) != crc.getValue()) throw new IngestionFailure(CORRUPT_IMAGE);
            }
            if (in.read() != -1) throw new IngestionFailure(CORRUPT_IMAGE);
        }
    }
    private static void checkTiff(IIOMetadata metadata) throws IngestionFailure {
        String nativeName = metadata.getNativeMetadataFormatName();
        if (nativeName == null) throw new IngestionFailure(UNSUPPORTED_VARIANT);
        Node tree = metadata.getAsTree(nativeName);
        int compression = tiffValue(tree, "259", 1), sample = tiffValue(tree, "339", 1), photo = tiffValue(tree, "262", -1);
        if (!Set.of(1,5,8,32946).contains(compression) || sample != 1 || !Set.of(0,1,2).contains(photo)) {
            throw new IngestionFailure(UNSUPPORTED_VARIANT);
        }
    }
    private static int tiffValue(Node node, String tag, int fallback) {
        if (node.getNodeName().equals("TIFFField") && node.getAttributes().getNamedItem("number") != null
                && node.getAttributes().getNamedItem("number").getNodeValue().equals(tag)) {
            return firstValue(node, fallback);
        }
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            int value = tiffValue(child, tag, Integer.MIN_VALUE);
            if (value != Integer.MIN_VALUE) return value;
        }
        return fallback;
    }
    private static int firstValue(Node node, int fallback) {
        if (node.getAttributes() != null && node.getAttributes().getNamedItem("value") != null) {
            try { return Integer.parseInt(node.getAttributes().getNamedItem("value").getNodeValue()); }
            catch (NumberFormatException ignored) { return fallback; }
        }
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            int value = firstValue(child, Integer.MIN_VALUE);
            if (value != Integer.MIN_VALUE) return value;
        }
        return fallback;
    }
}
