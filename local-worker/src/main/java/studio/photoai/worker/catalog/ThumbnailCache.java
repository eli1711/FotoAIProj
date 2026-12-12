package studio.photoai.worker.catalog;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

public final class ThumbnailCache {
    private final LocalCatalog catalog;
    private final Path directory;
    private final long maximum;
    public ThumbnailCache(LocalCatalog catalog) throws Exception {this(catalog,1024L*1024*1024);}
    public ThumbnailCache(LocalCatalog catalog,long maximum) throws Exception {
        if(maximum<1)throw new IllegalArgumentException("Invalid cache limit");
        this.catalog=catalog;this.maximum=maximum;
        directory=PrivateDirectories.create(catalog.directory().resolve("thumbnails"));
        reconcile();
    }
    public synchronized Path stage(byte[] bytes) throws Exception {
        if(bytes.length>maximum || bytes.length>2*1024*1024 || bytes.length<8
            || !Arrays.equals(Arrays.copyOf(bytes,8),new byte[]{(byte)137,80,78,71,13,10,26,10}))throw new IOException("CACHE_LIMIT");
        while(usage()+bytes.length>maximum) {
            var oldest=catalog.read("select content_hash,path from thumbnails order by last_used,content_hash limit 1");
            if(oldest.isEmpty())throw new IOException("CACHE_LIMIT");
            var row=oldest.getFirst();Path path=resolve((String)row.get("path"));
            catalog.write("delete from thumbnails where content_hash=?",row.get("content_hash"));
            Files.deleteIfExists(path);
        }
        Path partial=Files.createTempFile(directory,"thumb-",".part");
        Path target=directory.resolve(UUID.randomUUID()+".png");
        try {
            Files.write(partial,bytes,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
            try(var file=FileChannel.open(partial,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)){file.force(true);}
            Files.move(partial,target);return target;
        } finally{Files.deleteIfExists(partial);}
    }
    public synchronized void confirm(String contentHash,Path staged) throws Exception {
        Path path=resolve(staged.getFileName().toString());
        if(!staged.equals(path))throw new IOException("UNSAFE_CACHE_PATH");
        var previous=catalog.read("select path from thumbnails where content_hash=?",contentHash);
        catalog.write("insert into thumbnails(content_hash,path,byte_size,generator_version) values(?,?,?,1) on conflict(content_hash) do update set path=excluded.path,byte_size=excluded.byte_size,generator_version=1,last_used=strftime('%Y-%m-%dT%H:%M:%fZ','now')",
            contentHash,path.getFileName().toString(),Files.size(path));
        if(!previous.isEmpty()) {
            Path old=resolve((String)previous.getFirst().get("path"));
            if(!old.equals(path))Files.deleteIfExists(old);
        }
    }
    public synchronized byte[] read(String contentHash) throws Exception {
        var rows=catalog.read("select path from thumbnails where content_hash=?",contentHash);
        if(rows.isEmpty())throw new IOException("THUMBNAIL_UNAVAILABLE");
        Path path=resolve((String)rows.getFirst().get("path"));
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS) || Files.size(path)>2*1024*1024)throw new IOException("THUMBNAIL_UNAVAILABLE");
        catalog.write("update thumbnails set last_used=strftime('%Y-%m-%dT%H:%M:%fZ','now') where content_hash=?",contentHash);
        return Files.readAllBytes(path);
    }
    public synchronized void discard(Path staged) throws IOException {
        Path path=resolve(staged.getFileName().toString());if(!path.equals(staged))throw new IOException("UNSAFE_CACHE_PATH");
        Files.deleteIfExists(path);
    }
    private long usage() throws Exception {
        return ((Number)catalog.read("select coalesce(sum(byte_size),0) bytes from thumbnails").getFirst().get("bytes")).longValue();
    }
    private Path resolve(String filename) throws IOException {
        if(!filename.matches("[0-9a-f-]{36}\\.png"))throw new IOException("UNSAFE_CACHE_PATH");
        Path path=directory.resolve(filename);PrivateDirectories.rejectLinks(path);return path;
    }
    private void reconcile() throws Exception {
        var referenced=new HashSet<String>();
        for(var row:catalog.read("select path from thumbnails"))referenced.add((String)row.get("path"));
        try(var files=Files.list(directory)) {
            for(var iterator=files.iterator();iterator.hasNext();) {
                Path path=iterator.next();String name=path.getFileName().toString();
                if((name.startsWith("thumb-") && name.endsWith(".part"))
                    || (name.matches("[0-9a-f-]{36}\\.png") && !referenced.contains(name))) {
                    PrivateDirectories.rejectLinks(path);Files.delete(path);
                }
            }
        }
    }
}
