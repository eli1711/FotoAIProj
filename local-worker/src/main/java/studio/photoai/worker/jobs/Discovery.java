package studio.photoai.worker.jobs;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BooleanSupplier;
import studio.photoai.worker.catalog.*;
import studio.photoai.worker.files.SourceGrants;

/** At most one directory entry and one SQL row are resident; the directory queue is durable. */
public final class Discovery {
    private final LocalCatalog catalog;private final SourceGrants grants;private final int maximum;
    public Discovery(LocalCatalog catalog,SourceGrants grants){this(catalog,grants,100000);}
    public Discovery(LocalCatalog catalog,SourceGrants grants,int maximum){this.catalog=catalog;this.grants=grants;this.maximum=maximum;}
    public void enumerate(UUID importId,List<UUID> roots,BooleanSupplier cancelled) throws Exception {
        if(roots.isEmpty()||roots.size()>256)throw new IOException("INVALID_SELECTION");
        try {
            for(UUID id:roots) {
                check(cancelled);var grant=grants.require(id);AssetLinks.registerRoot(catalog,grant);
                count(importId);
                if(grant.directory())catalog.write("insert into import_directories(import_id,root_id,path,depth) values(?,?,?,0) on conflict do nothing",importId,id,grant.path().toString());
                else add(importId,id,grant.path(),"DISCOVERED",null);
            }
            while(true) {
                check(cancelled);
                var directories=catalog.read("select id,root_id,path,depth from import_directories where import_id=? and status='PENDING' order by id limit 1",importId);
                if(directories.isEmpty())break;
                var directory=directories.getFirst();UUID root=UUID.fromString((String)directory.get("root_id"));
                Path path=Path.of((String)directory.get("path"));int depth=((Number)directory.get("depth")).intValue();
                try(var entries=grants.list(root,path)) {
                    while(entries.hasNext()) {
                        check(cancelled);var entry=entries.next();count(importId);Path child=path.resolve(entry.name());
                        if(entry.directory() && depth<64)catalog.write("insert into import_directories(import_id,root_id,path,depth) values(?,?,?,?) on conflict do nothing",importId,root,child.toString(),depth+1);
                        else if(entry.regular())add(importId,root,child,"DISCOVERED",null);
                        else add(importId,root,child,"FAILED",entry.directory()?"DEPTH_LIMIT":"UNSAFE_SOURCE");
                    }
                } catch(UncheckedIOException failure){throw failure.getCause();
                } catch(IOException unavailable) {
                    if("IMPORT_LIMIT".equals(unavailable.getMessage()) || "CANCELLED".equals(unavailable.getMessage()))throw unavailable;
                    add(importId,root,path,"FAILED","SOURCE_UNAVAILABLE");
                }
                catalog.write("update import_directories set status='COMPLETE' where id=?",directory.get("id"));
            }
            catalog.write("update imports set enumeration_done=1,status='RUNNING' where id=?",importId);
        } catch(IOException failure) {
            if("IMPORT_LIMIT".equals(failure.getMessage()))catalog.write("update imports set enumeration_done=1,status='RUNNING',error_code='IMPORT_LIMIT' where id=?",importId);
            else throw failure;
        }
    }
    private void count(UUID id) throws Exception {
        int updated=catalog.write("update imports set discovered_entries=discovered_entries+1 where id=? and discovered_entries<?",id,maximum);
        if(updated!=1)throw new IOException("IMPORT_LIMIT");
    }
    private void add(UUID importId,UUID root,Path source,String status,String error) throws Exception {
        catalog.write("insert into import_items(id,import_id,sequence,root_id,source_path,original_name,status,error_code) select ?,?,coalesce(max(sequence),0)+1,?,?,?,?,? from import_items where import_id=?",
            UUID.randomUUID(),importId,root,source.toString(),source.getFileName().toString(),status,error,importId);
    }
    private static void check(BooleanSupplier cancelled) throws IOException {
        if(cancelled.getAsBoolean() || Thread.currentThread().isInterrupted())throw new IOException("CANCELLED");
    }
}
