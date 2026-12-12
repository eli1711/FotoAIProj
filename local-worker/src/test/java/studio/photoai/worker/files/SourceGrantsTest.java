package studio.photoai.worker.files;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@EnabledOnOs({OS.WINDOWS,OS.MAC})
class SourceGrantsTest {
    @TempDir Path base;
    @Test void authorizesOnlyTheSelectedFileAndRevokesReads() throws Exception {
        base=base.toRealPath();Path selected=Files.writeString(base.resolve("chosen.jpg"),"selected");
        Path neighbor=Files.writeString(base.resolve("neighbor.jpg"),"private");
        var grants=new SourceGrants();var grant=grants.register(selected.toString());
        try(var opened=grants.open(grant.id(),selected.toString())) {
            assertEquals("selected",new String(opened.input().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            assertThrows(IOException.class,()->grants.open(grant.id(),neighbor.toString()));
            grants.revoke(grant.id());assertThrows(IOException.class,opened::check);
        }
        assertThrows(IOException.class,()->grants.open(grant.id(),selected.toString()));
    }
    @Test void deniesTraversalAndReplacedRoots() throws Exception {
        base=base.toRealPath();Path root=Files.createDirectory(base.resolve("photos"));
        Files.writeString(root.resolve("image.jpg"),"original");
        var grants=new SourceGrants();var grant=grants.register(root.toString());
        assertThrows(IOException.class,()->grants.open(grant.id(),root.resolve("../private.jpg").toString()));
        Files.move(root,base.resolve("old-volume"));Files.createDirectory(root);
        Path replacement=Files.writeString(root.resolve("image.jpg"),"other-volume");
        assertThrows(IOException.class,()->grants.open(grant.id(),replacement.toString()));
    }
    @Test void rejectsUnsafeWindowsNamesBeforeReading() throws Exception {
        var grants=new SourceGrants();
        for(String path:new String[]{"\\\\server\\share\\image.jpg","\\\\?\\C:\\private\\image.jpg","C:\\private\\image.jpg:stream","relative.jpg"}) {
            assertThrows(IOException.class,()->grants.register(path));
        }
    }
    @Test void refusesARealLinkOrJunctionEscapingTheSelection() throws Exception {
        base=base.toRealPath();Path root=Files.createDirectory(base.resolve("photos"));
        Path outside=Files.createDirectory(base.resolve("private"));
        Files.writeString(outside.resolve("secret.jpg"),"must-not-read");
        Path link=root.resolve("escape");
        if(com.sun.jna.Platform.isWindows()) {
            var process=new ProcessBuilder("cmd.exe","/c","mklink","/J",link.toString(),outside.toString()).redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();assertEquals(0,process.waitFor(),"junction fixture creation");
        } else Files.createSymbolicLink(link,outside);
        try {
            var grants=new SourceGrants();var grant=grants.register(root.toString());
            assertThrows(IOException.class,()->grants.open(grant.id(),link.resolve("secret.jpg").toString()));
            assertThrows(IOException.class,()->grants.register(link.toString()));
            assertEquals("must-not-read",Files.readString(outside.resolve("secret.jpg")));
        } finally { Files.delete(link); }
    }
}
