package studio.photoai.worker.files;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Per-process grants. Persisted roots are not an authorization to reopen a source. */
public final class SourceGrants {
    public record Entry(String name,boolean directory,boolean regular) {}
    public final class Listing implements Iterator<Entry>,AutoCloseable {
        private final UUID grant;private final NativeSource source;private final NativeSource.Names names;
        private Listing(UUID grant,NativeSource source,NativeSource.Names names){this.grant=grant;this.source=source;this.names=names;}
        public boolean hasNext(){try{require(grant);return names.hasNext();}catch(IOException revoked){throw new UncheckedIOException(revoked);}}
        public Entry next(){if(!hasNext())throw new NoSuchElementException();return names.next();}
        public void close() throws IOException{try{names.close();}finally{source.close();}}
    }
    public record Grant(UUID id,Path path,boolean directory,String identity) {}
    public static final class Opened implements AutoCloseable {
        private final NativeSource source;
        private final Grant grant;
        private final SourceGrants grants;
        private Opened(NativeSource source,Grant grant,SourceGrants grants){this.source=source;this.grant=grant;this.grants=grants;}
        public long size(){return source.size();}
        public String fingerprint(){return source.fingerprint();}
        public InputStream input() throws IOException {check();return source.input();}
        public void check() throws IOException {grants.require(grant.id());source.verifyUnchanged();}
        @Override public void close(){source.close();}
    }
    private final Map<UUID,Grant> active=new HashMap<>();
    public synchronized Grant register(String selected) throws IOException {
        Path path=validatePath(selected);
        boolean directory=Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS);
        try(var source=new NativeSource(path,directory)) {
            var grant=new Grant(UUID.randomUUID(),path,directory,source.identity(path));
            active.put(grant.id(),grant);return grant;
        }
    }
    public synchronized Grant require(UUID id) throws IOException {
        var grant=active.get(id);if(grant==null)throw new IOException("GRANT_REVOKED");return grant;
    }
    public synchronized void revoke(UUID id){active.remove(id);}
    public synchronized void revokeAll(){active.clear();}
    public Listing list(UUID id,Path directory) throws IOException {
        Grant grant=require(id);Path path=validatePath(directory.toString());
        if(!grant.directory() || !path.startsWith(grant.path()))throw new IOException("OUTSIDE_GRANT");
        var source=new NativeSource(path,true);
        try {
            if(!grant.identity().equals(source.identity(grant.path())))throw new IOException("SOURCE_CHANGED");
            require(id);return new Listing(id,source,source.names());
        } catch(IOException | RuntimeException failure){source.close();throw failure;}
    }
    public Opened open(UUID id,String selectedDescendant) throws IOException {
        Grant grant=require(id);Path path=validatePath(selectedDescendant);
        if(grant.directory() ? !path.startsWith(grant.path()) : !path.equals(grant.path()))throw new IOException("OUTSIDE_GRANT");
        NativeSource source=new NativeSource(path,false);
        try {
            if(!grant.identity().equals(source.identity(grant.path())))throw new IOException("SOURCE_CHANGED");
            require(id);return new Opened(source,grant,this);
        } catch(IOException | RuntimeException failure){source.close();throw failure;}
    }
    private static Path validatePath(String selected) throws IOException {
        if(selected==null || selected.length()>32760 || selected.indexOf('\0')>=0)throw new IOException("UNSAFE_SOURCE");
        final Path path;
        try{path=Path.of(selected);}catch(InvalidPathException invalid){throw new IOException("UNSAFE_SOURCE");}
        if(!path.isAbsolute() || !path.equals(path.normalize()) || selected.startsWith("\\\\") || selected.startsWith("//"))throw new IOException("UNSAFE_SOURCE");
        for(Path part:path) {
            String name=part.toString();
            if(name.equals(".") || name.equals("..") || name.indexOf(':')>=0)throw new IOException("UNSAFE_SOURCE");
            if(com.sun.jna.Platform.isWindows() && (name.endsWith(".") || name.endsWith(" ")
                || name.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?")))throw new IOException("UNSAFE_SOURCE");
        }
        return path;
    }
}
