package studio.photoai.worker.catalog;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Single writer per account. SQL methods are internal adapters, never IPC operations. */
public final class LocalCatalog implements AutoCloseable {
    public static final int SCHEMA_VERSION = 2;
    private final Path directory;
    private final Connection database;
    private final FileChannel lockChannel;
    private final FileLock lock;
    private final UUID owner;
    @FunctionalInterface public interface Work<T> { T run() throws Exception; }

    public LocalCatalog(Path base, UUID owner) throws IOException, SQLException {
        this.owner = Objects.requireNonNull(owner);
        directory = PrivateDirectories.create(base.resolve(owner.toString()));
        Path lockFile = directory.resolve("catalog.lock");
        PrivateDirectories.rejectLinks(lockFile);
        lockChannel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
        FileLock acquired;
        try { acquired = lockChannel.tryLock(); }
        catch (OverlappingFileLockException busy) { lockChannel.close(); throw new IOException("CATALOG_BUSY"); }
        if (acquired == null) { lockChannel.close(); throw new IOException("CATALOG_BUSY"); }
        lock = acquired;
        Connection connection = null;
        try {
            Path catalogFile = directory.resolve("catalog.sqlite");
            PrivateDirectories.rejectLinks(catalogFile);
            connection = DriverManager.getConnection("jdbc:sqlite:" + catalogFile);
            database = connection;
            write("pragma foreign_keys=ON");
            write("pragma busy_timeout=5000");
            int version = ((Number)read("pragma user_version").getFirst().values().iterator().next()).intValue();
            if (version < 0 || version > SCHEMA_VERSION) throw new SQLException("INCOMPATIBLE_CATALOG_SCHEMA");
            write("pragma journal_mode=WAL");
            write("pragma synchronous=FULL");
            if (version == 0) initialize();
            else if(version==1)atomic(()->{
                write(DIRECTORIES);write("alter table imports add column discovered_entries integer not null default 0");
                write("alter table imports add column error_code text");write("pragma user_version=2");return null;
            });
            var identity = read("select owner_id from catalog_identity where singleton=1");
            if (identity.size() != 1 || !owner.toString().equals(identity.getFirst().get("owner_id"))) throw new SQLException("CATALOG_OWNER_MISMATCH");
            atomic(() -> {
                write("update roots set revoked=1");
                write("update import_items set status='INTERRUPTED' where status in ('DISCOVERED','READING')");
                write("update imports set status='INTERRUPTED' where status in ('ENUMERATING','RUNNING','CANCELLING')");
                return null;
            });
        } catch (Exception error) {
            if (connection != null) connection.close();
            lock.release(); lockChannel.close();
            if (error instanceof SQLException sql) throw sql;
            if (error instanceof IOException io) throw io;
            throw new SQLException("CATALOG_INIT_FAILED", error);
        }
    }
    private void initialize() throws Exception {
        atomic(() -> {
            for (String sql : SCHEMA) write(sql);
            write("insert into catalog_identity(singleton,owner_id,device_id) values(1,?,?)",owner.toString(),UUID.randomUUID().toString());
            write("pragma user_version=" + SCHEMA_VERSION);
            return null;
        });
    }
    public UUID owner() { return owner; }
    public Path directory() { return directory; }
    public synchronized <T> T atomic(Work<T> work) throws Exception {
        if (!database.getAutoCommit()) return work.run();
        database.setAutoCommit(false);
        try { T result=work.run();database.commit();return result; }
        catch(Exception error){database.rollback();throw error;}
        finally{database.setAutoCommit(true);}
    }
    public synchronized int write(String sql, Object... arguments) throws SQLException {
        try(var statement=database.prepareStatement(sql)) {
            bind(statement,arguments);
            boolean rows=statement.execute();
            return rows ? 0 : statement.getUpdateCount();
        }
    }
    public synchronized List<Map<String,Object>> read(String sql,Object...arguments) throws SQLException {
        try(var statement=database.prepareStatement(sql)) {
            bind(statement,arguments);
            try(var rows=statement.executeQuery()) {
                var result=new ArrayList<Map<String,Object>>();
                var metadata=rows.getMetaData();
                while(rows.next()) {
                    var row=new LinkedHashMap<String,Object>();
                    for(int column=1;column<=metadata.getColumnCount();column++) row.put(metadata.getColumnLabel(column),rows.getObject(column));
                    result.add(Collections.unmodifiableMap(row));
                }
                return List.copyOf(result);
            }
        }
    }
    private static void bind(PreparedStatement statement,Object[] values) throws SQLException {
        for(int i=0;i<values.length;i++)statement.setObject(i+1,values[i] instanceof UUID uuid ? uuid.toString() : values[i]);
    }
    @Override public synchronized void close() throws SQLException, IOException {
        try { database.close(); } finally { try { lock.release(); } finally { lockChannel.close(); } }
    }
    private static final String DIRECTORIES="create table import_directories(id integer primary key autoincrement,import_id text not null references imports(id),root_id text not null references roots(id),path text not null,depth integer not null,status text not null default 'PENDING' check(status in ('PENDING','COMPLETE')),unique(import_id,root_id,path))";
    private static final String[] SCHEMA = {
        "create table catalog_identity(singleton integer primary key check(singleton=1),owner_id text not null,device_id text not null)",
        "create table roots(id text primary key,path text not null,kind text not null check(kind in ('FILE','DIRECTORY')),volume_id text not null,fingerprint text not null,revoked integer not null default 0 check(revoked in (0,1)))",
        "create table assets(id text primary key,content_hash text not null unique check(length(content_hash)=64),byte_size integer not null check(byte_size>0),format text not null check(format in ('JPEG','PNG','TIFF')),width integer not null check(width>0),height integer not null check(height>0),bit_depth integer not null check(bit_depth in (8,16)),metadata_json text not null)",
        "create table asset_locations(id text primary key,asset_id text not null references assets(id),root_id text not null references roots(id),canonical_path text not null,fingerprint text not null,unique(asset_id,canonical_path))",
        "create table imports(id text primary key,project_id text not null,status text not null check(status in ('ENUMERATING','RUNNING','CANCELLING','COMPLETE','CANCELLED','INTERRUPTED')),enumeration_done integer not null default 0,remote_started integer not null default 0,remote_completed integer not null default 0,discovered_entries integer not null default 0,error_code text,created_at text not null default(strftime('%Y-%m-%dT%H:%M:%fZ','now')))",
        DIRECTORIES,
        "create table import_items(id text primary key,import_id text not null references imports(id),sequence integer not null,root_id text references roots(id),source_path text,original_name text not null,asset_id text references assets(id),status text not null check(status in ('DISCOVERED','READING','LOCAL_READY','SYNC_PENDING','CONFIRMED','DUPLICATE','FAILED','CANCELLED','INTERRUPTED')),error_code text,photo_id text,unique(import_id,sequence))",
        "create index import_items_pending on import_items(import_id,status,sequence)",
        "create table thumbnails(content_hash text primary key,path text not null,byte_size integer not null check(byte_size>0),generator_version integer not null,last_used text not null default(strftime('%Y-%m-%dT%H:%M:%fZ','now')))",
        "create table metadata_outbox(operation_id text primary key references import_items(id),import_id text not null references imports(id),payload_json text not null,status text not null check(status in ('PENDING','BLOCKED','CONFIRMED')),photo_id text,error_code text)",
        "create index metadata_outbox_pending on metadata_outbox(import_id,status)",
        "create table photo_bindings(project_id text not null,photo_id text not null,asset_id text not null references assets(id),primary key(project_id,photo_id,asset_id))"
    };
}
