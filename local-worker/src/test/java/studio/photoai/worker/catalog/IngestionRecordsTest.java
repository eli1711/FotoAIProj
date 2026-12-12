package studio.photoai.worker.catalog;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import studio.photoai.engine.PhotoIngestor;
import studio.photoai.worker.files.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@EnabledOnOs({OS.WINDOWS,OS.MAC})
class IngestionRecordsTest {
    @TempDir Path temporary;
    @Test void commitsMetadataAndOutboxTogetherAndRecoversAfterRestart() throws Exception {
        temporary=temporary.toRealPath();Path input=temporary.resolve("photo.png");
        ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"PNG",input.toFile());
        UUID owner=UUID.randomUUID(),importId=UUID.randomUUID(),itemId=UUID.randomUUID();
        var grants=new SourceGrants();var grant=grants.register(input.toString());
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),owner);
            var snapshot=SourceSnapshot.create(grants,grant.id(),input.toString(),catalog.directory().resolve("snapshots"),1024)) {
            AssetLinks.registerRoot(catalog,grant);
            catalog.write("insert into imports(id,project_id,status) values(?,?,'RUNNING')",importId,UUID.randomUUID());
            catalog.write("insert into import_items(id,import_id,sequence,root_id,source_path,original_name,status) values(?,?,1,?,?,'photo.png','READING')",itemId,importId,grant.id(),input.toString());
            var result=new PhotoIngestor().ingest(snapshot.path(),"photo.png");
            var cache=new ThumbnailCache(catalog);var records=new IngestionRecords(catalog,cache);
            records.commit(itemId,grant,input,snapshot,result);
            assertEquals("SYNC_PENDING",catalog.read("select status from import_items").getFirst().get("status"));
            assertEquals(1,catalog.read("select * from metadata_outbox").size());
            assertNotNull(ImageIO.read(new java.io.ByteArrayInputStream(cache.read(result.contentHash()))));
            assertThrows(IOException.class,()->records.commit(itemId,grant,input,snapshot,result));
            assertEquals(1,catalog.read("select * from assets").size());
            String payload=(String)catalog.read("select payload_json from metadata_outbox").getFirst().get("payload_json");
            assertFalse(payload.contains(input.toString()));assertFalse(payload.contains("thumbnail"));
        }
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),owner)) {
            assertEquals(1,catalog.read("select * from metadata_outbox where status='PENDING'").size());
            assertEquals("SYNC_PENDING",catalog.read("select status from import_items").getFirst().get("status"));
        }
    }
    @Test void rollsBackFailedCommitAndCleansPartialAndOrphanThumbnails() throws Exception {
        temporary=temporary.toRealPath();Path input=temporary.resolve("photo.png");
        ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"PNG",input.toFile());
        var grants=new SourceGrants();var grant=grants.register(input.toString());
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),UUID.randomUUID());
            var snapshot=SourceSnapshot.create(grants,grant.id(),input.toString(),catalog.directory().resolve("snapshots"),1024)) {
            var result=new PhotoIngestor().ingest(snapshot.path(),"photo.png");var cache=new ThumbnailCache(catalog);
            var records=new IngestionRecords(catalog,cache);
            assertThrows(IOException.class,()->records.commit(UUID.randomUUID(),grant,input,snapshot,result));
            assertTrue(catalog.read("select * from assets").isEmpty());assertTrue(catalog.read("select * from metadata_outbox").isEmpty());
            Path thumbnails=catalog.directory().resolve("thumbnails");
            Path partial=Files.writeString(thumbnails.resolve("thumb-unfinished.part"),"partial");
            Path orphan=Files.writeString(thumbnails.resolve(UUID.randomUUID()+".png"),"orphan");
            new ThumbnailCache(catalog);assertFalse(Files.exists(partial));assertFalse(Files.exists(orphan));
            assertThrows(IOException.class,()->new ThumbnailCache(catalog,8).stage(result.thumbnail()));
        }
    }
    @Test void evictionPreservesOutboxAndAssetIdentity() throws Exception {
        temporary=temporary.toRealPath();Path input=temporary.resolve("photo.png");
        ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"PNG",input.toFile());
        byte[] thumbnail=new PhotoIngestor().ingest(input,"photo.png").thumbnail();
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),UUID.randomUUID())) {
            var cache=new ThumbnailCache(catalog,thumbnail.length+1);
            Path first=cache.stage(thumbnail);cache.confirm("a".repeat(64),first);
            catalog.write("insert into assets(id,content_hash,byte_size,format,width,height,bit_depth,metadata_json) values(?,? ,1,'PNG',1,1,8,'{}')",UUID.randomUUID(),"a".repeat(64));
            Path second=cache.stage(thumbnail);cache.confirm("b".repeat(64),second);
            assertFalse(Files.exists(first));assertEquals(1,catalog.read("select * from assets").size());
            assertEquals(1,catalog.read("select * from thumbnails").size());
        }
    }
    @Test void ignoresDuplicateLocationsByDefaultAndDoesNotLeakReplacedThumbnails() throws Exception {
        temporary=temporary.toRealPath();Path first=temporary.resolve("first.png"),copy=temporary.resolve("copy.png");
        ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"PNG",first.toFile());Files.copy(first,copy);
        var grants=new SourceGrants();
        try(var catalog=new LocalCatalog(temporary.resolve("catalogs"),UUID.randomUUID())) {
            UUID importId=UUID.randomUUID();catalog.write("insert into imports(id,project_id,status) values(?,?,'RUNNING')",importId,UUID.randomUUID());
            var cache=new ThumbnailCache(catalog);var records=new IngestionRecords(catalog,cache);
            int sequence=0;
            for(Path input:List.of(first,copy)) {
                var grant=grants.register(input.toString());AssetLinks.registerRoot(catalog,grant);
                UUID item=UUID.randomUUID();
                catalog.write("insert into import_items(id,import_id,sequence,root_id,source_path,original_name,status) values(?,?,?,?,?,?,'READING')",item,importId,++sequence,grant.id(),input.toString(),input.getFileName().toString());
                try(var snapshot=SourceSnapshot.create(grants,grant.id(),input.toString(),catalog.directory().resolve("snapshots"),1024)) {
                    records.commit(item,grant,input,snapshot,new PhotoIngestor().ingest(snapshot.path(),input.getFileName().toString()));
                }
            }
            assertEquals(1,catalog.read("select * from assets").size());
            assertEquals(1,catalog.read("select * from asset_locations").size());
            assertEquals(1,catalog.read("select * from import_items where status='DUPLICATE'").size());
            assertEquals(2,catalog.read("select * from metadata_outbox").size());
            try(var files=Files.list(catalog.directory().resolve("thumbnails"))){assertEquals(1,files.count());}
        }
    }
}
