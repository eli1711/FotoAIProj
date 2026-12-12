package studio.photoai.engine;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import java.awt.*;
import java.awt.color.*;
import java.awt.image.*;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import static studio.photoai.engine.IngestionFailure.Code.*;

public final class PhotoIngestor {
    public record Exif(Integer orientation, String cameraMake, String cameraModel, String lens,
                       Integer iso, Double aperture, Double shutterSeconds, Double focalLength,
                       String capturedAt, String capturedOffset) {}
    public record Result(String contentHash, long byteSize, String format, int width, int height,
                         int bitDepth, Exif metadata, List<String> warnings, byte[] thumbnail) {}

    /** snapshot must be private, stable and already authorized by the worker. */
    public Result ingest(Path snapshot, String originalName) throws IOException {
        var decoded = new RasterInspector().decode(snapshot, originalName);
        var image = decoded.image();
        try {
            ICC_Profile profile = decoded.profile();
            if (profile != null && profile.getNumComponents() != image.getColorModel().getNumColorComponents()) throw new IngestionFailure(INVALID_PROFILE);
            var warnings = new ArrayList<String>();
            Exif exif = exif(snapshot, warnings);
            if (profile == null) warnings.add("ASSUMED_SRGB");
            // PNG readers need not apply iCCP. Preserve its sample interpretation for rendering.
            if (profile != null && decoded.format().equals("PNG")) {
                var model = new ComponentColorModel(new ICC_ColorSpace(profile), image.getColorModel().hasAlpha(),
                    image.isAlphaPremultiplied(), image.getTransparency(), image.getRaster().getTransferType());
                image = new BufferedImage(model, image.getRaster(), image.isAlphaPremultiplied(), null);
            }
            int orientation = exif.orientation() == null ? 1 : exif.orientation();
            byte[] thumbnail = thumbnail(image, orientation, profile == null);
            return new Result(hash(snapshot), Files.size(snapshot), decoded.format(), image.getWidth(), image.getHeight(),
                decoded.bitDepth(), exif, List.copyOf(warnings), thumbnail);
        } catch (IngestionFailure safe) { throw safe;
        } catch (RuntimeException invalid) { throw new IngestionFailure(INVALID_PROFILE);
        } finally { image.flush(); }
    }
    private static Exif exif(Path path, List<String> warnings) {
        Metadata metadata;
        try { metadata = ImageMetadataReader.readMetadata(path.toFile()); }
        catch (Exception invalid) { warnings.add("EXIF_UNREADABLE"); return new Exif(null,null,null,null,null,null,null,null,null,null); }
        var base = metadata.getFirstDirectoryOfType(ExifIFD0Directory.class);
        var sub = metadata.getFirstDirectoryOfType(ExifSubIFDDirectory.class);
        if (metadata.getDirectories().iterator().hasNext()) {
            for (var directory : metadata.getDirectories()) if (directory.hasErrors()) { warnings.add("METADATA_PARTIAL"); break; }
        }
        Integer orientation = integer(base, 0x0112);
        if (orientation != null && (orientation < 1 || orientation > 8)) { orientation = null; warnings.add("INVALID_ORIENTATION"); }
        String date = text(sub, 0x9003), offset = text(sub, 0x9011);
        if (date != null) {
            try { date = LocalDateTime.parse(date, DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)).toString(); }
            catch (DateTimeException invalid) { date = null; warnings.add("INVALID_CAPTURE_DATE"); }
        }
        if (offset != null) {
            try { offset = ZoneOffset.of(offset).toString(); }
            catch (DateTimeException invalid) { offset = null; warnings.add("INVALID_CAPTURE_OFFSET"); }
        }
        return new Exif(orientation, text(base, 0x010f), text(base, 0x0110), text(sub, 0xa434),
            integer(sub, 0x8827), positive(sub, 0x829d), positive(sub, 0x829a), positive(sub, 0x920a), date, offset);
    }
    private static String text(Directory directory, int tag) {
        if (directory == null) return null;
        String value = directory.getString(tag);
        if (value == null || value.isBlank()) return null;
        value = value.replaceAll("[\\p{Cntrl}]", "").strip();
        return value.isEmpty() ? null : value.substring(0, Math.min(255, value.length()));
    }
    private static Integer integer(Directory directory, int tag) {
        if (directory == null) return null;
        Integer value = directory.getInteger(tag); return value != null && value > 0 ? value : null;
    }
    private static Double positive(Directory directory, int tag) {
        if (directory == null) return null;
        Double value = directory.getDoubleObject(tag); return value != null && Double.isFinite(value) && value > 0 ? value : null;
    }
    static byte[] thumbnail(BufferedImage original, int orientation, boolean assumeSrgb) throws IOException {
        double scale = Math.min(1, 512d / Math.max(original.getWidth(), original.getHeight()));
        int width = Math.max(1, (int)Math.round(original.getWidth() * scale));
        int height = Math.max(1, (int)Math.round(original.getHeight() * scale));
        var sourceModel = original.getColorModel();
        var scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        int colors = sourceModel.getNumColorComponents();
        // Sample in source space and convert explicitly. Java2D may bypass custom ICC conversion.
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            double sx = Math.max(0, (x + .5) * original.getWidth() / width - .5);
            double sy = Math.max(0, (y + .5) * original.getHeight() / height - .5);
            int x0 = (int)sx, y0 = (int)sy;
            int x1 = Math.min(original.getWidth() - 1, x0 + 1), y1 = Math.min(original.getHeight() - 1, y0 + 1);
            double fx = sx - x0, fy = sy - y0;
            float[] a = normalized(original, x0, y0), b = normalized(original, x1, y0);
            float[] c = normalized(original, x0, y1), d = normalized(original, x1, y1);
            float[] mixed = new float[a.length];
            for (int component = 0; component < mixed.length; component++) {
                mixed[component] = (float)((a[component] * (1-fx) + b[component] * fx) * (1-fy)
                    + (c[component] * (1-fx) + d[component] * fx) * fy);
            }
            float[] rgb = assumeSrgb ? (colors == 1 ? new float[]{mixed[0],mixed[0],mixed[0]} : mixed)
                : sourceModel.getColorSpace().toRGB(mixed);
            int alpha = sourceModel.hasAlpha() ? channel(mixed[colors]) : 255;
            scaled.setRGB(x,y,(alpha << 24) | (channel(rgb[0]) << 16) | (channel(rgb[1]) << 8) | channel(rgb[2]));
        }
        var oriented = orient(scaled, orientation);
        try (var output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(oriented, "PNG", output)) throw new IngestionFailure(CORRUPT_IMAGE);
            return output.toByteArray();
        } finally { scaled.flush(); oriented.flush(); }
    }
    private static float[] normalized(BufferedImage image, int x, int y) {
        return image.getColorModel().getNormalizedComponents(image.getRaster().getDataElements(x,y,null), null, 0);
    }
    private static int channel(float value) { return Math.max(0,Math.min(255,Math.round(value * 255))); }
    static BufferedImage orient(BufferedImage source, int orientation) {
        int width = source.getWidth(), height = source.getHeight();
        boolean swap = orientation >= 5 && orientation <= 8;
        var output = new BufferedImage(swap ? height : width, swap ? width : height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int dx = x, dy = y;
            switch (orientation) {
                case 2 -> dx = width - 1 - x;
                case 3 -> { dx = width - 1 - x; dy = height - 1 - y; }
                case 4 -> dy = height - 1 - y;
                case 5 -> { dx = y; dy = x; }
                case 6 -> { dx = height - 1 - y; dy = x; }
                case 7 -> { dx = height - 1 - y; dy = width - 1 - x; }
                case 8 -> { dx = y; dy = width - 1 - x; }
                default -> { }
            }
            output.setRGB(dx, dy, source.getRGB(x, y));
        }
        return output;
    }
    private static String hash(Path path) throws IOException {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = new DigestInputStream(Files.newInputStream(path), digest)) { input.transferTo(OutputStream.nullOutputStream()); }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
