package studio.photoai.engine;

import java.awt.color.ICC_Profile;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.InflaterInputStream;
import static studio.photoai.engine.IngestionFailure.Code.INVALID_PROFILE;

/** Validates the actual embedded bytes even if an ImageIO plugin silently ignores a profile. */
final class EmbeddedProfile {
    private static final int MAX = 1024 * 1024;
    static ICC_Profile read(Path path, String format) throws IOException {
        try {
            byte[] bytes = switch (format) {
                case "JPEG" -> jpeg(path);
                case "PNG" -> png(path);
                case "TIFF" -> tiff(path);
                default -> null;
            };
            if (bytes == null) return null;
            if (bytes.length < 128 || bytes.length > MAX || ByteBuffer.wrap(bytes).getInt() != bytes.length
                || !new String(bytes, 36, 4, StandardCharsets.US_ASCII).equals("acsp")) throw new IngestionFailure(INVALID_PROFILE);
            return ICC_Profile.getInstance(bytes);
        } catch (IngestionFailure safe) { throw safe;
        } catch (IOException | RuntimeException invalid) { throw new IngestionFailure(INVALID_PROFILE); }
    }
    private static byte[] png(Path path) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            in.skipNBytes(8);
            byte[] profile = null;
            while (true) {
                long length = Integer.toUnsignedLong(in.readInt());
                String tag = new String(in.readNBytes(4), StandardCharsets.US_ASCII);
                if (tag.equals("IEND")) return profile;
                if (tag.equals("iCCP")) {
                    if (profile != null || length > MAX) throw new IngestionFailure(INVALID_PROFILE);
                    byte[] compressed = in.readNBytes((int)length);
                    int zero = 0;
                    while (zero < compressed.length && compressed[zero] != 0) zero++;
                    if (zero < 1 || zero > 79 || zero + 2 >= compressed.length || compressed[zero + 1] != 0) throw new IngestionFailure(INVALID_PROFILE);
                    try (var inflater = new InflaterInputStream(new ByteArrayInputStream(compressed, zero + 2, compressed.length - zero - 2))) {
                        profile = inflater.readNBytes(MAX + 1);
                        if (profile.length > MAX) throw new IngestionFailure(INVALID_PROFILE);
                    }
                } else { in.skipNBytes(length); }
                in.skipNBytes(4);
            }
        }
    }
    private static byte[] jpeg(Path path) throws IOException {
        byte[][] segments = new byte[256][];
        int expected = 0, found = 0, total = 0;
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            in.skipNBytes(2);
            while (true) {
                if (in.readUnsignedByte() != 255) throw new IngestionFailure(INVALID_PROFILE);
                int marker; do { marker = in.readUnsignedByte(); } while (marker == 255);
                if (marker == 0xda || marker == 0xd9) break;
                int length = in.readUnsignedShort() - 2;
                if (length < 0) throw new IngestionFailure(INVALID_PROFILE);
                byte[] data = in.readNBytes(length);
                if (data.length != length) throw new IngestionFailure(INVALID_PROFILE);
                if (marker == 0xe2 && length >= 12 && new String(data, 0, 12, StandardCharsets.US_ASCII).equals("ICC_PROFILE\0")) {
                    if (length < 14) throw new IngestionFailure(INVALID_PROFILE);
                    int sequence = data[12] & 255, count = data[13] & 255;
                    if (sequence < 1 || count < sequence || (expected != 0 && expected != count) || segments[sequence] != null) throw new IngestionFailure(INVALID_PROFILE);
                    expected = count; found++;
                    total += length - 14;
                    if (total > MAX) throw new IngestionFailure(INVALID_PROFILE);
                    segments[sequence] = Arrays.copyOfRange(data, 14, length);
                }
            }
        }
        if (expected == 0) return null;
        if (found != expected) throw new IngestionFailure(INVALID_PROFILE);
        var output = new ByteArrayOutputStream(total);
        for (int i = 1; i <= expected; i++) output.write(segments[i]);
        return output.toByteArray();
    }
    private static byte[] tiff(Path path) throws IOException {
        try (var in = new RandomAccessFile(path.toFile(), "r")) {
            boolean little = in.readUnsignedShort() == 0x4949;
            in.skipBytes(2);
            long offset = Integer.toUnsignedLong(integer(in, little));
            if (offset < 8 || offset > in.length() - 2) throw new IngestionFailure(INVALID_PROFILE);
            in.seek(offset);
            int entries = unsignedShort(in, little);
            if (offset + 2L + entries * 12L > in.length()) throw new IngestionFailure(INVALID_PROFILE);
            for (int i = 0; i < entries; i++) {
                int tag = unsignedShort(in, little), type = unsignedShort(in, little);
                long count = Integer.toUnsignedLong(integer(in, little));
                long value = Integer.toUnsignedLong(integer(in, little));
                if (tag == 34675) {
                    if (type != 7 || count < 128 || count > MAX || value + count > in.length()) throw new IngestionFailure(INVALID_PROFILE);
                    in.seek(value); byte[] bytes = new byte[(int)count]; in.readFully(bytes); return bytes;
                }
            }
            return null;
        }
    }
    private static int integer(RandomAccessFile in, boolean little) throws IOException {
        int value = in.readInt(); return little ? Integer.reverseBytes(value) : value;
    }
    private static int unsignedShort(RandomAccessFile in, boolean little) throws IOException {
        short value = in.readShort(); return Short.toUnsignedInt(little ? Short.reverseBytes(value) : value);
    }
}
