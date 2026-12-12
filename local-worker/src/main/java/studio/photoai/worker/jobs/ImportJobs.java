package studio.photoai.worker.jobs;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import studio.photoai.worker.catalog.*;
import studio.photoai.worker.files.*;
import studio.photoai.worker.protocol.WorkerProtocol;

public final class ImportJobs implements AutoCloseable {
    private final LocalCatalog catalog;private final SourceGrants grants;private final IngestionRecords records;
    private final DecoderRunner decoder;
    private final ThreadPoolExecutor queue=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(16),
        task->Thread.ofPlatform().daemon().name("photo-import").unstarted(task));
    private final ConcurrentHashMap<UUID,AtomicBoolean> cancellations=new ConcurrentHashMap<>();
    private volatile UUID activeImport;
    public ImportJobs(LocalCatalog catalog,SourceGrants grants,ThumbnailCache cache){this(catalog,grants,cache,new DecoderRunner());}
    ImportJobs(LocalCatalog catalog,SourceGrants grants,ThumbnailCache cache,DecoderRunner decoder){
        this.catalog=catalog;this.grants=grants;this.records=new IngestionRecords(catalog,cache);this.decoder=decoder;
    }
    public synchronized UUID start(UUID project,List<UUID> roots) throws Exception {
        if(roots.isEmpty() || roots.size()>256)throw new IOException("INVALID_SELECTION");
        if(queue.isShutdown() || queue.getQueue().remainingCapacity()==0)throw new IOException("IMPORT_QUEUE_FULL");
        for(UUID root:roots)grants.require(root);
        UUID id=UUID.randomUUID();var cancelled=new AtomicBoolean();cancellations.put(id,cancelled);
        catalog.write("insert into imports(id,project_id,status) values(?,?,'ENUMERATING')",id,project);
        try{queue.execute(()->run(id,List.copyOf(roots),cancelled));}
        catch(RejectedExecutionException full){cancellations.remove(id);catalog.write("update imports set status='INTERRUPTED',error_code='IMPORT_QUEUE_FULL' where id=?",id);throw new IOException("IMPORT_QUEUE_FULL");}
        return id;
    }
    private void run(UUID id,List<UUID> roots,AtomicBoolean cancelled) {
        activeImport=id;
        try {
            if(cancelled.get())throw new IOException("CANCELLED");
            new Discovery(catalog,grants).enumerate(id,roots,cancelled::get);
            while(!cancelled.get()) {
                var rows=catalog.read("select id,root_id,source_path,original_name from import_items where import_id=? and status='DISCOVERED' order by sequence limit 1",id);
                if(rows.isEmpty())break;
                var item=rows.getFirst();UUID itemId=UUID.fromString((String)item.get("id"));
                if(catalog.write("update import_items set status='READING' where id=? and status='DISCOVERED'",itemId)!=1)continue;
                try {
                    UUID root=UUID.fromString((String)item.get("root_id"));Path source=Path.of((String)item.get("source_path"));
                    var grant=grants.require(root);
                    try(var snapshot=SourceSnapshot.create(grants,root,source.toString(),catalog.directory().resolve("snapshots"),256L*1024*1024)) {
                        if(cancelled.get())throw new IOException("CANCELLED");
                        var decoded=decoder.decode(snapshot.path(),(String)item.get("original_name"),cancelled::get);
                        if(cancelled.get())throw new IOException("CANCELLED");
                        records.commit(itemId,grant,source,snapshot,decoded);
                    }
                } catch(Exception failure) {
                    catalog.write("update import_items set status=?,error_code=? where id=? and status='READING'",
                        cancelled.get()?"CANCELLED":"FAILED",WorkerProtocol.safeCode(failure),itemId);
                }
            }
            catalog.write("update imports set status=? where id=?",cancelled.get()?"CANCELLED":"COMPLETE",id);
        } catch(Exception failure) {
            try {
                catalog.atomic(()->{
                    catalog.write("update imports set status=?,error_code=? where id=?",cancelled.get()?"CANCELLED":"INTERRUPTED",WorkerProtocol.safeCode(failure),id);
                    catalog.write("update import_items set status=? where import_id=? and status in ('DISCOVERED','READING')",cancelled.get()?"CANCELLED":"INTERRUPTED",id);
                    return null;
                });
            } catch(Exception ignored){/* close interrupts work; never emit private diagnostics */}
        } finally{activeImport=null;cancellations.remove(id);}
    }
    public void cancel(UUID id) throws Exception {
        var token=cancellations.get(id);if(token!=null)token.set(true);
        catalog.atomic(()->{
            catalog.write("update imports set status='CANCELLED' where id=? and status in ('ENUMERATING','RUNNING','CANCELLING')",id);
            catalog.write("update import_items set status='CANCELLED',error_code='CANCELLED' where import_id=? and status in ('DISCOVERED','READING')",id);
            return null;
        });
        if(id.equals(activeImport))decoder.cancel();
    }
    public void revoke(UUID root) throws Exception {
        grants.revoke(root);catalog.write("update roots set revoked=1 where id=?",root);
        catalog.write("update import_items set status='CANCELLED',error_code='GRANT_REVOKED' where root_id=? and status in ('DISCOVERED','READING')",root);
    }
    @Override public void close() throws Exception {
        for(var entry:cancellations.entrySet())cancel(entry.getKey());
        queue.shutdownNow();decoder.close();
        if(!queue.awaitTermination(5,TimeUnit.SECONDS))throw new IOException("WORKER_CLOSE_TIMEOUT");
    }
}
