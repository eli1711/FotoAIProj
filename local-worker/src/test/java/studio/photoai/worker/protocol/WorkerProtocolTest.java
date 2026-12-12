package studio.photoai.worker.protocol;

import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import studio.photoai.worker.WorkerLauncher;

class WorkerProtocolTest {
    @TempDir Path directory;
    private List<String> launchedCommand;
    private Process launch(String mode) throws IOException {
        var builder=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Dphotoai.catalogRoot="+directory.toAbsolutePath(),"-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
            WorkerLauncher.class.getName(),mode);
        launchedCommand=List.copyOf(builder.command());return builder.start();
    }
    private static Map<String,Object> handshake(UUID owner,String secret) {
        return Map.of("protocolVersion",1,"requestId",UUID.randomUUID(),"type","handshake","ownerId",owner,"nonce",UUID.randomUUID(),"secret",secret);
    }
    @Test void pairsOnlyThePrivateSessionAndRejectsUnknownOperations() throws Exception {
        Process child=launch("--ipc");var input=new BufferedInputStream(child.getInputStream());var output=child.getOutputStream();
        String secret="a".repeat(64);UUID owner=UUID.randomUUID();
        try {
            Frames.write(output,handshake(owner,secret));JsonNode paired=Frames.read(input);assertTrue(paired.path("ok").asBoolean());
            String instance=paired.path("instanceId").asText();
            var request=new LinkedHashMap<String,Object>();
            request.put("protocolVersion",1);request.put("requestId",UUID.randomUUID());request.put("type","capabilities");request.put("ownerId",owner);
            request.put("instanceId",instance);request.put("secret",secret);request.put("payload",Map.of());
            assertFalse(String.join(" ",launchedCommand).contains(secret));
            Frames.write(output,request);assertTrue(Frames.read(input).path("ok").asBoolean());
            request.put("secret","b".repeat(64));Frames.write(output,request);assertEquals("DENIED",Frames.read(input).path("error").asText());
            request.put("secret",secret);request.put("instanceId",UUID.randomUUID());Frames.write(output,request);assertEquals("DENIED",Frames.read(input).path("error").asText());
            request.put("instanceId",instance);request.put("type","shell");Frames.write(output,request);assertEquals("UNSUPPORTED_COMMAND",Frames.read(input).path("error").asText());
            request.put("type","close");Frames.write(output,request);assertTrue(Frames.read(input).path("ok").asBoolean());
            output.close();assertTrue(child.waitFor(10,java.util.concurrent.TimeUnit.SECONDS));
            assertFalse(new String(child.getErrorStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).contains(secret));
            assertFalse(Arrays.toString(child.info().arguments().orElse(new String[0])).contains(secret));
        } finally{child.destroyForcibly();}
    }
    @Test void deniesMissingHandshakeAndBoundsFramesBeforeParsing() throws Exception {
        Process child=launch("--ipc");var input=new BufferedInputStream(child.getInputStream());var output=child.getOutputStream();
        try {
            var missing=new LinkedHashMap<String,Object>(handshake(UUID.randomUUID(),"a".repeat(64)));missing.put("type","capabilities");
            Frames.write(output,missing);assertEquals("HANDSHAKE_REQUIRED",Frames.read(input).path("error").asText());
            output.write(new byte[Frames.MAX_BYTES+1]);output.write('\n');output.flush();output.close();
            assertTrue(child.waitFor(10,java.util.concurrent.TimeUnit.SECONDS));assertNotEquals(0,child.exitValue());
            String errors=new String(child.getErrorStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(errors.contains("WORKER_STOPPED"));assertFalse(errors.contains(directory.toString()));
        } finally{child.destroyForcibly();}
    }
    @Test void keepsVersionDiagnosticsCompatible() throws Exception {
        Process child=launch("--version");assertTrue(child.waitFor(10,java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(0,child.exitValue());assertTrue(new String(child.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).contains("PhotoAI local-worker"));
    }
    @Test void expiresTheSessionWithoutRunningAnOperation() throws Exception {
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        var clock=new java.time.Clock(){
            public java.time.ZoneId getZone(){return java.time.ZoneOffset.UTC;}
            public java.time.Clock withZone(java.time.ZoneId zone){return this;}
            public java.time.Instant instant(){return java.time.Instant.EPOCH.plusSeconds(calls.getAndIncrement()==0?0:9*3600);}
        };
        var input=new ByteArrayOutputStream();UUID owner=UUID.randomUUID();String secret="a".repeat(64);
        Frames.write(input,handshake(owner,secret));
        Frames.write(input,Map.of("protocolVersion",1,"requestId",UUID.randomUUID(),"type","capabilities","ownerId",owner,
            "instanceId",UUID.randomUUID(),"secret",secret,"payload",Map.of()));
        var output=new ByteArrayOutputStream();var closed=new java.util.concurrent.atomic.AtomicBoolean();
        new WorkerProtocol(account->new WorkerProtocol.Session(){
            public Object execute(String type,JsonNode payload){fail("expired session executed");return null;}
            public void close(){closed.set(true);}
        },clock).run(new ByteArrayInputStream(input.toByteArray()),output);
        var replies=new ByteArrayInputStream(output.toByteArray());assertTrue(Frames.read(replies).path("ok").asBoolean());
        assertEquals("SESSION_EXPIRED",Frames.read(replies).path("error").asText());assertTrue(closed.get());
    }
}
