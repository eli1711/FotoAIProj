package studio.photoai.worker.files;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import studio.photoai.worker.catalog.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@EnabledOnOs({OS.WINDOWS,OS.MAC})
class SourceSnapshotTest {
    @TempDir Path temporary;
    @Test void copiesThroughAuthorizedHandleAndVerifiesContentBeforeLinking() throws Exception {
        temporary=temporary.toRealPath();Path first=Files.writeString(temporary.resolve("first.jpg"),"same-original");
        Path second=Files.writeString(temporary.resolve("copy.jpg"),"same-original");
        var grants=new SourceGrants();var a=grants.register(first.toString());var b=grants.register(second.toString());
        Path snapshotPath;
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),UUID.randomUUID());
            var snapshot=SourceSnapshot.create(grants,a.id(),first.toString(),catalog.directory().resolve("snapshots"),1024)) {
            snapshotPath=snapshot.path();
            assertEquals("same-original",Files.readString(snapshot.path()));
            assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(first))),snapshot.contentHash());
            UUID asset=UUID.randomUUID();
            catalog.write("insert into assets(id,content_hash,byte_size,format,width,height,bit_depth,metadata_json) values(?,?,?,'JPEG',1,1,8,'{}')",asset,snapshot.contentHash(),Files.size(first));
            AssetLinks.link(catalog,asset,a,first,snapshot);
            try(var copy=SourceSnapshot.create(grants,b.id(),second.toString(),catalog.directory().resolve("snapshots"),1024)) {
                AssetLinks.link(catalog,asset,b,second,copy);
            }
            assertEquals(2,catalog.read("select * from asset_locations").size());
            Path different=Files.writeString(temporary.resolve("different.jpg"),"different-content");
            var differentGrant=grants.register(different.toString());
            try(var copy=SourceSnapshot.create(grants,differentGrant.id(),different.toString(),catalog.directory().resolve("snapshots"),1024)) {
                assertThrows(IOException.class,()->AssetLinks.link(catalog,asset,differentGrant,different,copy));
            }
            assertEquals(2,catalog.read("select * from asset_locations").size());
            assertEquals("same-original",Files.readString(first));
            grants.revoke(a.id());assertThrows(IOException.class,snapshot::verify);
        }
        assertFalse(Files.exists(snapshotPath));
    }
    @Test void enforcesSizeAndReadOnlyIdentity() throws Exception {
        temporary=temporary.toRealPath();Path input=Files.writeString(temporary.resolve("input.jpg"),"original");
        var grants=new SourceGrants();var grant=grants.register(input.toString());
        assertThrows(IOException.class,()->SourceSnapshot.create(grants,grant.id(),input.toString(),temporary.resolve("snapshots"),2));
        try(var snapshot=SourceSnapshot.create(grants,grant.id(),input.toString(),temporary.resolve("snapshots"),1024)) {
            if(com.sun.jna.Platform.isWindows()) {
                assertThrows(IOException.class,()->Files.writeString(input,"changed"));
                snapshot.verify();
            } else {
                Files.writeString(input,"changed-and-longer");assertThrows(IOException.class,snapshot::verify);
            }
        }
    }
}
