package studio.photoai.worker.catalog;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;

public final class PrivateDirectories {
    private PrivateDirectories() {}
    public static Path create(Path directory) throws IOException {
        Path absolute = directory.toAbsolutePath().normalize();
        rejectLinks(absolute);
        Files.createDirectories(absolute);
        rejectLinks(absolute);
        var posix = Files.getFileAttributeView(absolute, PosixFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (posix != null) posix.setPermissions(PosixFilePermissions.fromString("rwx------"));
        else {
            var acl = Files.getFileAttributeView(absolute, AclFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
            if (acl == null) throw new IOException("PRIVATE_STORAGE_UNAVAILABLE");
            var entry = AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(acl.getOwner())
                .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                .setFlags(AclEntryFlag.DIRECTORY_INHERIT, AclEntryFlag.FILE_INHERIT).build();
            acl.setAcl(List.of(entry));
        }
        return absolute;
    }
    public static void rejectLinks(Path path) throws IOException {
        Path current = path.toAbsolutePath().getRoot();
        for (Path component : path.toAbsolutePath()) {
            current = current.resolve(component);
            if (!Files.exists(current, LinkOption.NOFOLLOW_LINKS)) continue;
            var attributes = Files.readAttributes(current, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (attributes.isSymbolicLink() || attributes.isOther()) throw new IOException("UNSAFE_STORAGE_PATH");
        }
    }
}
