package studio.photoai.worker.files;

import com.sun.jna.*;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.BasicFileAttributes;

/** Read-only handles, opened one component at a time; no caller-controlled native flags. */
final class NativeSource implements AutoCloseable {
    interface Win32 extends StdCallLibrary {
        Pointer CreateFileW(WString name,int access,int share,Pointer security,int disposition,int flags,Pointer template);
        boolean GetFileInformationByHandle(Pointer handle,Pointer information);
        int GetFinalPathNameByHandleW(Pointer handle,char[] path,int size,int flags);
        boolean ReadFile(Pointer handle,byte[] bytes,int size,IntByReference count,Pointer overlapped);
        boolean CloseHandle(Pointer handle);
    }
    interface Darwin extends Library {
        int open(String path,int flags);
        int openat(int parent,String name,int flags);
        NativeLong read(int fd,byte[] output,NativeLong count);
        int close(int fd);
        int dup(int fd);
        Pointer fdopendir(int fd);
        int closedir(Pointer directory);
    }
    private record WinHandle(Pointer value,Path path,String identity) {}
    private record MacHandle(int value,Path path,String identity) {}
    private final List<WinHandle> windows = new ArrayList<>();
    private final List<MacHandle> mac = new ArrayList<>();
    private final Map<Path,String> identities = new HashMap<>();
    private final boolean directory;
    private String fingerprint;
    private long size;

    NativeSource(Path path,boolean directory) throws IOException {
        this.directory=directory;
        try {
            if(Platform.isWindows())openWindows(path,directory);
            else if(Platform.isMac())openMac(path,directory);
            else throw new IOException("UNSUPPORTED_FILE_PLATFORM");
        } catch(IOException | RuntimeException failure) { close();throw failure; }
    }
    String identity(Path path){return identities.get(path);}
    String fingerprint(){return fingerprint;}
    long size(){return size;}
    private static Win32 win(){return Native.load("kernel32",Win32.class);}
    private static Darwin darwin(){return Native.load("c",Darwin.class);}
    private void openWindows(Path path,boolean directory) throws IOException {
        var api=win();
        var components=new ArrayList<Path>();Path current=path.getRoot();components.add(current);
        for(Path part:path){current=current.resolve(part);components.add(current);}
        for(int i=0;i<components.size();i++) {
            Path component=components.get(i);boolean dir=i<components.size()-1 || directory;
            int flags=0x00200000 | (dir ? 0x02000000 : 0); // OPEN_REPARSE_POINT | BACKUP_SEMANTICS
            Pointer handle=api.CreateFileW(new WString(component.toString()),dir ? 0x80 : 0x80000000,
                1,null,3,flags,null); // read sharing only: pin names and disallow concurrent writes/deletes
            if(handle==null || Pointer.nativeValue(handle)==-1)throw new IOException("SOURCE_UNAVAILABLE");
            windows.add(new WinHandle(handle,component,""));
            try(var info=new Memory(52)) {
                if(!api.GetFileInformationByHandle(handle,info))throw new IOException("SOURCE_UNAVAILABLE");
                int attributes=info.getInt(0);
                if((attributes & 0x400)!=0 || (((attributes & 0x10)!=0)!=dir))throw new IOException("UNSAFE_SOURCE");
                char[] actual=new char[32768];int count=api.GetFinalPathNameByHandleW(handle,actual,actual.length,0);
                if(count<=0 || count>=actual.length)throw new IOException("UNSAFE_SOURCE");
                String resolved=new String(actual,0,count);
                if(resolved.startsWith("\\\\?\\"))resolved=resolved.substring(4);
                if(!Path.of(resolved).equals(component))throw new IOException("SOURCE_CHANGED");
                String identity=Integer.toUnsignedString(info.getInt(28))+":"+Integer.toUnsignedString(info.getInt(44))+":"+Integer.toUnsignedString(info.getInt(48));
                identities.put(component,identity);
                if(i==components.size()-1) {
                    size=(Integer.toUnsignedLong(info.getInt(32))<<32)|Integer.toUnsignedLong(info.getInt(36));
                    fingerprint=identity+":"+size+":"+info.getLong(20);
                }
            }
        }
    }
    private static Function macStat(){
        return NativeLibrary.getInstance("c").getFunction(Platform.isIntel() ? "fstat$INODE64" : "fstat");
    }
    private static String[] macInformation(int fd,boolean directory) throws IOException {
        // Darwin 64-bit struct stat: dev@0, mode@4, ino@8, mtime@48, size@96.
        try(var info=new Memory(256)) {
            if(macStat().invokeInt(new Object[]{fd,info})!=0)throw new IOException("SOURCE_UNAVAILABLE");
            int kind=Short.toUnsignedInt(info.getShort(4)) & 0170000;
            if(kind!=(directory ? 0040000 : 0100000))throw new IOException("UNSAFE_SOURCE");
            String identity=Integer.toUnsignedString(info.getInt(0))+":"+Long.toUnsignedString(info.getLong(8));
            long size=info.getLong(96);
            return new String[]{identity,identity+":"+size+":"+info.getLong(48)+":"+info.getLong(56),Long.toString(size)};
        }
    }
    private void openMac(Path path,boolean directory) throws IOException {
        if(Native.POINTER_SIZE!=8)throw new IOException("UNSUPPORTED_FILE_PLATFORM");
        var api=darwin();int flags=0x100 | 0x1000000; // O_NOFOLLOW | O_CLOEXEC
        int fd=api.open("/",flags|0x100000); // O_DIRECTORY
        if(fd<0)throw new IOException("SOURCE_UNAVAILABLE");
        Path current=path.getRoot();mac.add(new MacHandle(fd,current,""));
        String[] info=macInformation(fd,true);identities.put(current,info[0]);
        int index=0;
        for(Path part:path) {
            boolean dir=++index<path.getNameCount() || directory;
            int child=api.openat(fd,part.toString(),flags | (dir ? 0x100000 : 0));
            if(child<0)throw new IOException("SOURCE_UNAVAILABLE");
            current=current.resolve(part);mac.add(new MacHandle(child,current,""));
            info=macInformation(child,dir);identities.put(current,info[0]);fd=child;
        }
        fingerprint=info[1];size=Long.parseLong(info[2]);
    }
    InputStream input() throws IOException {
        if(directory)throw new IOException("NOT_A_FILE");
        return new InputStream() {
            @Override public int read() throws IOException {byte[] one=new byte[1];return read(one,0,1)<0 ? -1 : one[0]&255;}
            @Override public int read(byte[] bytes,int offset,int length) throws IOException {
                Objects.checkFromIndexSize(offset,length,bytes.length);if(length==0)return 0;
                byte[] buffer=new byte[Math.min(length,65536)];int count;
                if(Platform.isWindows()) {
                    var read=new IntByReference();
                    if(!win().ReadFile(windows.getLast().value(),buffer,buffer.length,read,null))throw new IOException("SOURCE_UNAVAILABLE");
                    count=read.getValue();
                } else {
                    long value=darwin().read(mac.getLast().value(),buffer,new NativeLong(buffer.length)).longValue();
                    if(value<0)throw new IOException("SOURCE_UNAVAILABLE");count=(int)value;
                }
                if(count==0)return -1;System.arraycopy(buffer,0,bytes,offset,count);return count;
            }
        };
    }
    interface Names extends Iterator<SourceGrants.Entry>,AutoCloseable {void close() throws IOException;}
    Names names() throws IOException {
        if(!directory)throw new IOException("NOT_A_DIRECTORY");
        if(Platform.isWindows()) {
            Path path=windows.getLast().path();var stream=Files.newDirectoryStream(path);var iterator=stream.iterator();
            return new Names(){
                public boolean hasNext(){return iterator.hasNext();}
                public SourceGrants.Entry next(){
                    Path entry=iterator.next();
                    try {
                        var attrs=Files.readAttributes(entry,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
                        return new SourceGrants.Entry(entry.getFileName().toString(),attrs.isDirectory()&&!attrs.isOther()&&!attrs.isSymbolicLink(),attrs.isRegularFile()&&!attrs.isOther()&&!attrs.isSymbolicLink());
                    } catch(IOException unavailable){return new SourceGrants.Entry(entry.getFileName().toString(),false,false);}
                }
                public void close() throws IOException{stream.close();}
            };
        }
        var api=darwin();int fd=api.dup(mac.getLast().value());if(fd<0)throw new IOException("SOURCE_UNAVAILABLE");
        Pointer stream=api.fdopendir(fd);if(stream==null){api.close(fd);throw new IOException("SOURCE_UNAVAILABLE");}
        Function readdir=NativeLibrary.getInstance("c").getFunction(Platform.isIntel()?"readdir$INODE64":"readdir");
        return new Names(){
            private SourceGrants.Entry next;private boolean ended;
            public boolean hasNext(){
                if(next!=null)return true;if(ended)return false;
                while(true) {
                    Pointer entry=(Pointer)readdir.invoke(Pointer.class,new Object[]{stream});
                    if(entry==null){ended=true;return false;}
                    int length=Short.toUnsignedInt(entry.getShort(18));
                    if(length<1 || length>1023)throw new UncheckedIOException(new IOException("UNSAFE_SOURCE"));
                    String name=new String(entry.getByteArray(21,length),StandardCharsets.UTF_8);
                    if(name.equals(".")||name.equals(".."))continue;
                    if(name.contains("/")||name.indexOf('\0')>=0)throw new UncheckedIOException(new IOException("UNSAFE_SOURCE"));
                    int kind=entry.getByte(20)&255;
                    next=new SourceGrants.Entry(name,kind==4,kind==8);return true;
                }
            }
            public SourceGrants.Entry next(){if(!hasNext())throw new NoSuchElementException();var value=next;next=null;return value;}
            public void close(){if(!ended){ended=true;}api.closedir(stream);}
        };
    }
    void verifyUnchanged() throws IOException {
        String now;
        if(Platform.isWindows()) {
            try(var info=new Memory(52)) {
                if(!win().GetFileInformationByHandle(windows.getLast().value(),info))throw new IOException("SOURCE_UNAVAILABLE");
                String identity=Integer.toUnsignedString(info.getInt(28))+":"+Integer.toUnsignedString(info.getInt(44))+":"+Integer.toUnsignedString(info.getInt(48));
                long bytes=(Integer.toUnsignedLong(info.getInt(32))<<32)|Integer.toUnsignedLong(info.getInt(36));
                now=identity+":"+bytes+":"+info.getLong(20);
            }
        } else now=macInformation(mac.getLast().value(),directory)[1];
        if(!fingerprint.equals(now))throw new IOException("SOURCE_CHANGED");
    }
    @Override public void close(){
        for(int i=windows.size()-1;i>=0;i--)win().CloseHandle(windows.get(i).value());windows.clear();
        for(int i=mac.size()-1;i>=0;i--)darwin().close(mac.get(i).value());mac.clear();
    }
}
