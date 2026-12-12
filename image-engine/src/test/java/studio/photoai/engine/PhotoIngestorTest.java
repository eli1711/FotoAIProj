package studio.photoai.engine;

import static org.junit.jupiter.api.Assertions.*;
import static studio.photoai.engine.IngestionFailure.Code.INVALID_PROFILE;
import java.awt.color.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
import javax.imageio.IIOImage;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadataNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PhotoIngestorTest {
    @TempDir Path temporary;
    @Test void createsOrientedThumbnailsAndPartialExifWithoutTouchingOriginals() throws Exception {
        var jpeg = IngestionCorpus.generate(temporary).getFirst();
        byte[] pixels = Files.readAllBytes(jpeg.path());
        for (int orientation = 1; orientation <= 8; orientation++) {
            Path input = temporary.resolve("exif-" + orientation + ".jpg");
            Files.write(input, withExif(pixels, orientation));
            byte[] before = Files.readAllBytes(input);
            var result = new PhotoIngestor().ingest(input, input.getFileName().toString());
            assertEquals(orientation, result.metadata().orientation());
            assertEquals("TestCam", result.metadata().cameraMake());
            assertNull(result.metadata().lens());
            assertNull(result.metadata().capturedOffset());
            assertEquals("2026-12-11T10:30:45", result.metadata().capturedAt());
            assertEquals(200, result.metadata().iso());
            var thumbnail = ImageIO.read(new ByteArrayInputStream(result.thumbnail()));
            assertEquals(orientation >= 5 ? 23 : 37, thumbnail.getWidth());
            assertEquals(orientation >= 5 ? 37 : 23, thumbnail.getHeight());
            assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(before)), result.contentHash());
            assertArrayEquals(before, Files.readAllBytes(input));
        }
    }
    @Test void orientationMatchesIndependentExpectedCornerMappingIncludingMirrors() {
        var source = new BufferedImage(3,2,BufferedImage.TYPE_INT_ARGB);
        for (int y=0;y<2;y++) for (int x=0;x<3;x++) source.setRGB(x,y,0xff000000 | (y*3+x+1));
        int[][] expected = {{1,2,3,4,5,6},{3,2,1,6,5,4},{6,5,4,3,2,1},{4,5,6,1,2,3},
            {1,4,2,5,3,6},{4,1,5,2,6,3},{6,3,5,2,4,1},{3,6,2,5,1,4}};
        for (int orientation=1;orientation<=8;orientation++) {
            var output = PhotoIngestor.orient(source,orientation);
            int i=0;
            for (int y=0;y<output.getHeight();y++) for (int x=0;x<output.getWidth();x++) {
                assertEquals(expected[orientation-1][i++],output.getRGB(x,y) & 255,"orientation="+orientation);
            }
        }
    }
    @Test void convertsEmbeddedLinearRgbToSrgbAndPreservesAlpha() throws Exception {
        Path file = temporary.resolve("linear.png");
        var image = new BufferedImage(2,2,BufferedImage.TYPE_4BYTE_ABGR);
        for (int y=0;y<2;y++) for (int x=0;x<2;x++) image.setRGB(x,y,0x64808080);
        ImageIO.write(image,"PNG",file.toFile());
        byte[] bytes = withPngProfile(Files.readAllBytes(file),ICC_Profile.getInstance(ColorSpace.CS_LINEAR_RGB).getData());
        Files.write(file,bytes);
        var result = new PhotoIngestor().ingest(file,"linear.png");
        assertFalse(result.warnings().contains("ASSUMED_SRGB"));
        var thumb = ImageIO.read(new ByteArrayInputStream(result.thumbnail()));
        int pixel=thumb.getRGB(0,0);
        assertEquals(100,pixel >>> 24);
        assertEquals(188,(pixel >>> 16) & 255,2);
        assertArrayEquals(bytes,Files.readAllBytes(file));
    }
    @Test void rejectsMalformedProfilesInsteadOfSilentlyAssumingSrgb() throws Exception {
        var samples = IngestionCorpus.generate(temporary);
        var png = samples.stream().filter(s->s.format().equals("PNG")).findFirst().orElseThrow();
        Files.write(png.path(),withPngProfile(Files.readAllBytes(png.path()),new byte[128]));
        assertEquals(INVALID_PROFILE,assertThrows(IngestionFailure.class,
            ()->new PhotoIngestor().ingest(png.path(),"profile.png")).code());
        var jpeg = samples.getFirst();
        byte[] badProfile = new byte[142];
        System.arraycopy("ICC_PROFILE\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII),0,badProfile,0,12);
        badProfile[12]=1;badProfile[13]=1;
        Files.write(jpeg.path(),jpegSegment(Files.readAllBytes(jpeg.path()),0xe2,badProfile));
        assertEquals(INVALID_PROFILE,assertThrows(IngestionFailure.class,
            ()->new PhotoIngestor().ingest(jpeg.path(),"profile.jpg")).code());
    }
    @Test void respectsEmbeddedProfilesInJpegAndTiff() throws Exception {
        var image = new BufferedImage(4,4,BufferedImage.TYPE_3BYTE_BGR);
        for(int y=0;y<4;y++) for(int x=0;x<4;x++) image.setRGB(x,y,0xff808080);
        byte[] profile = ICC_Profile.getInstance(ColorSpace.CS_LINEAR_RGB).getData();
        Path jpeg = temporary.resolve("profile.jpg");
        IngestionCorpus.write(jpeg,image,"JPEG","baseline");
        var payload = new ByteArrayOutputStream();payload.write("ICC_PROFILE\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        payload.write(new byte[]{1,1});payload.write(profile);
        Files.write(jpeg,jpegSegment(Files.readAllBytes(jpeg),0xe2,payload.toByteArray()));
        Path tiff = temporary.resolve("profile.tiff");
        var writers=ImageIO.getImageWritersByFormatName("TIFF");
        var writer=writers.next();
        while(!writer.getClass().getName().startsWith("com.sun.imageio.plugins.")) {
            writer.dispose();writer=writers.next();
        }
        try(var output=ImageIO.createImageOutputStream(tiff.toFile())) {
            writer.setOutput(output);
            var params=writer.getDefaultWriteParam();
            var metadata=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(image),params);
            String nativeName=metadata.getNativeMetadataFormatName();
            var tree=(IIOMetadataNode)metadata.getAsTree(nativeName);
            var field=new IIOMetadataNode("TIFFField");field.setAttribute("number","34675");
            var undefined=new IIOMetadataNode("TIFFUndefined");
            var values=new StringJoiner(",");for(byte value:profile)values.add(Integer.toString(value & 255));
            undefined.setAttribute("value",values.toString());field.appendChild(undefined);
            tree.getFirstChild().appendChild(field);metadata.setFromTree(nativeName,tree);
            writer.write(null,new IIOImage(image,null,metadata),params);
        } finally { writer.dispose(); }
        for(Path input:List.of(jpeg,tiff)) {
            var result=new PhotoIngestor().ingest(input,input.getFileName().toString());
            assertFalse(result.warnings().contains("ASSUMED_SRGB"));
            int rgb=ImageIO.read(new ByteArrayInputStream(result.thumbnail())).getRGB(0,0);
            assertEquals(188,(rgb >>> 16) & 255,3,input.getFileName().toString());
        }
    }
    @Test void generatesBoundedThumbnailsForSixteenBitImagesAndMissingMetadata() throws Exception {
        var samples = IngestionCorpus.generate(temporary);
        for (var sample : samples) {
            var result = new PhotoIngestor().ingest(sample.path(),sample.path().getFileName().toString());
            assertEquals(sample.bits(),result.bitDepth());
            assertNull(result.metadata().lens());
            assertNull(result.metadata().capturedAt());
            assertNotNull(ImageIO.read(new ByteArrayInputStream(result.thumbnail())));
        }
        Path large = temporary.resolve("large.png");
        ImageIO.write(new BufferedImage(1024,768,BufferedImage.TYPE_INT_RGB),"PNG",large.toFile());
        var thumbnail = ImageIO.read(new ByteArrayInputStream(new PhotoIngestor().ingest(large,"large.png").thumbnail()));
        assertEquals(512,thumbnail.getWidth());assertEquals(384,thumbnail.getHeight());
    }
    private static byte[] withExif(byte[] jpeg,int orientation) throws IOException {
        // IFD0: orientation, make and Exif pointer; sub-IFD: DateTimeOriginal and ISO.
        var tiff=ByteBuffer.allocate(102).order(ByteOrder.LITTLE_ENDIAN);
        tiff.put((byte)'I').put((byte)'I').putShort((short)42).putInt(8).putShort((short)3);
        entry(tiff,0x112,3,1,orientation);
        entry(tiff,0x10f,2,8,50);
        entry(tiff,0x8769,4,1,58);
        tiff.putInt(0);tiff.position(50);tiff.put("TestCam\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        tiff.putShort((short)2);entry(tiff,0x9003,2,20,88);entry(tiff,0x8827,3,1,200);tiff.putInt(0);
        // date extends to byte 108, so concatenate rather than overflow the IFD buffer.
        var payload=new ByteArrayOutputStream();payload.write("Exif\0\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        payload.write(Arrays.copyOf(tiff.array(),88));payload.write("2026:12:11 10:30:45\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        return jpegSegment(jpeg,0xe1,payload.toByteArray());
    }
    private static void entry(ByteBuffer bytes,int tag,int type,int count,int value) {
        bytes.putShort((short)tag).putShort((short)type).putInt(count).putInt(value);
    }
    private static byte[] jpegSegment(byte[] jpeg,int marker,byte[] payload) throws IOException {
        var output=new ByteArrayOutputStream();output.write(jpeg,0,2);
        var stream=new DataOutputStream(output);stream.writeByte(255);stream.writeByte(marker);stream.writeShort(payload.length+2);
        stream.write(payload);stream.write(jpeg,2,jpeg.length-2);return output.toByteArray();
    }
    private static byte[] withPngProfile(byte[] png,byte[] profile) throws IOException {
        var compressed=new ByteArrayOutputStream();
        try(var deflate=new DeflaterOutputStream(compressed)){deflate.write(profile);}
        var payload=new ByteArrayOutputStream();payload.write(new byte[]{'i','c','c',0,0});payload.write(compressed.toByteArray());
        var output=new ByteArrayOutputStream();output.write(png,0,33);
        var stream=new DataOutputStream(output);stream.writeInt(payload.size());
        byte[] type=new byte[]{'i','C','C','P'};stream.write(type);stream.write(payload.toByteArray());
        var crc=new CRC32();crc.update(type);crc.update(payload.toByteArray());stream.writeInt((int)crc.getValue());
        output.write(png,33,png.length-33);return output.toByteArray();
    }
}
