package studio.photoai.worker.jobs;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import studio.photoai.worker.catalog.LocalCatalog;
import studio.photoai.worker.catalog.ImportQueries;
import studio.photoai.worker.files.SourceGrants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.*;
import org.junit.jupiter.api.io.TempDir;

@EnabledOnOs({OS.WINDOWS,OS.MAC})
class DiscoveryTest {
    @TempDir Path base;
    @Test void persistsAThousandEntriesWithoutCollectingThemInMemory() throws Exception {
        base=base.toRealPath();Path folder=Files.createDirectory(base.resolve("photos"));
        for(int i=0;i<1000;i++)Files.writeString(folder.resolve(i+".jpg"),"fixture");
        var grants=new SourceGrants();var grant=grants.register(folder.toString());
        try(var catalog=new LocalCatalog(base.resolve("catalogs"),UUID.randomUUID())) {
            UUID id=UUID.randomUUID();catalog.write("insert into imports(id,project_id,status) values(?,?,'ENUMERATING')",id,UUID.randomUUID());
            new Discovery(catalog,grants).enumerate(id,List.of(grant.id()),()->false);
            assertEquals(1000,((Number)catalog.read("select count(*) n from import_items where import_id=?",id).getFirst().get("n")).intValue());
            assertEquals(1,((Number)catalog.read("select enumeration_done from imports").getFirst().get("enumeration_done")).intValue());
            assertEquals(30,catalog.read("select id from import_items order by sequence limit 30").size());
            long cursor=0;int count=0;
            do {
                var page=ImportQueries.page(catalog,id,cursor,30);count+=((List<?>)page.get("items")).size();
                if(page.get("nextCursor")==null)break;cursor=((Number)page.get("nextCursor")).longValue();
            }while(true);
            assertEquals(1000,count);
            assertThrows(java.io.IOException.class,()->ImportQueries.page(catalog,id,0,101));
        }
    }
    @Test void makesDiscoveryPartialAndStopsAtQuota() throws Exception {
        base=base.toRealPath();Path folder=Files.createDirectory(base.resolve("photos"));
        for(int i=0;i<20;i++)Files.writeString(folder.resolve(i+".jpg"),"fixture");
        var grants=new SourceGrants();var grant=grants.register(folder.toString());
        try(var catalog=new LocalCatalog(base.resolve("catalogs"),UUID.randomUUID())) {
            UUID id=UUID.randomUUID();catalog.write("insert into imports(id,project_id,status) values(?,?,'ENUMERATING')",id,UUID.randomUUID());
            var checks=new java.util.concurrent.atomic.AtomicInteger();
            new Discovery(catalog,grants,10).enumerate(id,List.of(grant.id()),()->{
                if(checks.incrementAndGet()>3)try{assertEquals(0,((Number)catalog.read("select enumeration_done from imports").getFirst().get("enumeration_done")).intValue());}
                catch(Exception failure){throw new RuntimeException(failure);}return false;
            });
            assertEquals("IMPORT_LIMIT",catalog.read("select error_code from imports").getFirst().get("error_code"));
            assertEquals(10,((Number)catalog.read("select discovered_entries from imports").getFirst().get("discovered_entries")).intValue());
        }
    }
    @Test @EnabledOnOs(OS.WINDOWS) void reportsDeniedDirectoryWithoutOpeningItsContents() throws Exception {
        base=base.toRealPath();Path folder=Files.createDirectory(base.resolve("denied"));
        Files.writeString(folder.resolve("private.jpg"),"fixture");
        var view=Files.getFileAttributeView(folder,java.nio.file.attribute.AclFileAttributeView.class);
        var before=view.getAcl();var deny=java.nio.file.attribute.AclEntry.newBuilder()
            .setType(java.nio.file.attribute.AclEntryType.DENY).setPrincipal(view.getOwner())
            .setPermissions(java.nio.file.attribute.AclEntryPermission.READ_DATA).build();
        var entries=new ArrayList<java.nio.file.attribute.AclEntry>();entries.add(deny);entries.addAll(before);
        var grants=new SourceGrants();var grant=grants.register(folder.toString());
        try(var catalog=new LocalCatalog(base.resolve("catalogs"),UUID.randomUUID())) {
            view.setAcl(entries);
            UUID id=UUID.randomUUID();catalog.write("insert into imports(id,project_id,status) values(?,?,'ENUMERATING')",id,UUID.randomUUID());
            new Discovery(catalog,grants).enumerate(id,List.of(grant.id()),()->false);
            var failures=catalog.read("select original_name,error_code from import_items where import_id=?",id);
            assertEquals(1,failures.size());assertEquals("SOURCE_UNAVAILABLE",failures.getFirst().get("error_code"));
            assertEquals("denied",failures.getFirst().get("original_name"));
        }finally{view.setAcl(before);}
    }
}
