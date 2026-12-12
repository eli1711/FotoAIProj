package studio.photoai.worker.files;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import studio.photoai.worker.catalog.PrivateDirectories;

/** Holds the original read handle until processing and local commit have finished. */
public final class SourceSnapshot implements AutoCloseable {
    private final SourceGrants.Opened original;
    private final Path path;
    private final String hash;
    private final String fingerprint;
    private SourceSnapshot(SourceGrants.Opened original,Path path,String hash) {
        this.original=original;this.path=path;this.hash=hash;this.fingerprint=original.fingerprint();
    }
    public static SourceSnapshot create(SourceGrants grants,UUID grant,String source,Path privateDirectory,long maximum) throws IOException {
        if(maximum<1)throw new IllegalArgumentException("Invalid limit");
        SourceGrants.Opened opened=grants.open(grant,source);
        Path snapshot=null;
        try {
            if(opened.size()<1 || opened.size()>maximum)throw new IOException("LIMIT_EXCEEDED");
            Path directory=PrivateDirectories.create(privateDirectory);
            snapshot=Files.createTempFile(directory,"source-",".snapshot");
            var digest=MessageDigest.getInstance("SHA-256");
            long total=0;
            try(var input=opened.input();var output=Files.newOutputStream(snapshot,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)) {
                byte[] buffer=new byte[65536];int count;
                while((count=input.read(buffer))!=-1) {
                    opened.check();
                    if(Thread.currentThread().isInterrupted())throw new IOException("CANCELLED");
                    total+=count;if(total>maximum)throw new IOException("LIMIT_EXCEEDED");
                    digest.update(buffer,0,count);output.write(buffer,0,count);
                }
            }
            opened.check();
            if(total!=opened.size())throw new IOException("SOURCE_CHANGED");
            try(var file=FileChannel.open(snapshot,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)){file.force(true);}
            return new SourceSnapshot(opened,snapshot,HexFormat.of().formatHex(digest.digest()));
        } catch(IOException | RuntimeException | NoSuchAlgorithmException error) {
            opened.close();if(snapshot!=null)Files.deleteIfExists(snapshot);
            if(error instanceof IOException io)throw io;
            throw new IOException("SNAPSHOT_FAILED");
        }
    }
    public Path path(){return path;}
    public String contentHash(){return hash;}
    public String fingerprint(){return fingerprint;}
    public void verify() throws IOException {original.check();}
    @Override public void close() throws IOException {try{original.close();}finally{Files.deleteIfExists(path);}}
}
