package studio.photoai.worker.catalog;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalCatalogTest {
    @TempDir Path base;
    @Test void persistsTransactionsAndSeparatesAccounts() throws Exception {
        UUID a=UUID.randomUUID(),b=UUID.randomUUID();
        try(var catalog=new LocalCatalog(base,a)) {
            assertEquals(a,catalog.owner());
            catalog.write("insert into imports(id,project_id,status) values(?,?,'RUNNING')","a-import",UUID.randomUUID());
            assertThrows(Exception.class,()->catalog.atomic(()->{
                catalog.write("insert into imports(id,project_id,status) values(?,?,'RUNNING')","rolled-back",UUID.randomUUID());
                throw new IOException("interrupted");
            }));
            assertEquals(1,catalog.read("select * from imports").size());
            assertThrows(IOException.class,()->new LocalCatalog(base,a));
        }
        try(var catalog=new LocalCatalog(base,a)) {
            assertEquals("INTERRUPTED",catalog.read("select status from imports").getFirst().get("status"));
        }
        try(var catalog=new LocalCatalog(base,b)) {
            assertTrue(catalog.read("select * from imports").isEmpty());
        }
    }
    @Test void refusesFutureSchemasWithoutRecreatingData() throws Exception {
        UUID account=UUID.randomUUID();
        Path path;
        try(var catalog=new LocalCatalog(base,account)) {
            path=catalog.directory().resolve("catalog.sqlite");
            catalog.write("pragma user_version=99");
        }
        assertThrows(SQLException.class,()->new LocalCatalog(base,account));
        try(var connection=DriverManager.getConnection("jdbc:sqlite:"+path);var statement=connection.createStatement();var rows=statement.executeQuery("pragma user_version")) {
            assertTrue(rows.next());assertEquals(99,rows.getInt(1));
        }
    }
    @Test void refusesACatalogCopiedFromAnotherAccount() throws Exception {
        UUID a=UUID.randomUUID(),b=UUID.randomUUID();Path first;
        try(var catalog=new LocalCatalog(base,a)){first=catalog.directory().resolve("catalog.sqlite");}
        Path other=PrivateDirectories.create(base.resolve(b.toString())).resolve("catalog.sqlite");
        Files.copy(first,other);
        assertThrows(SQLException.class,()->new LocalCatalog(base,b));
    }
}
