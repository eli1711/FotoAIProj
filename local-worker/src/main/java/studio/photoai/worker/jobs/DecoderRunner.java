package studio.photoai.worker.jobs;

import java.io.*;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import studio.photoai.engine.PhotoIngestor;
import studio.photoai.worker.WorkerLauncher;
import studio.photoai.worker.protocol.Frames;

public final class DecoderRunner implements AutoCloseable {
    private final Duration timeout;private final int heapMiB;private final String mainClass;
    private final AtomicReference<Process> active=new AtomicReference<>();
    public DecoderRunner(){this(Duration.ofSeconds(60),768,WorkerLauncher.class.getName());}
    DecoderRunner(Duration timeout,int heapMiB,String mainClass){this.timeout=timeout;this.heapMiB=heapMiB;this.mainClass=mainClass;}
    public synchronized PhotoIngestor.Result decode(Path snapshot,String originalName,BooleanSupplier cancelled) throws Exception {
        if(cancelled.getAsBoolean())throw new IOException("CANCELLED");
        var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Xmx"+heapMiB+"m","-XX:+ExitOnOutOfMemoryError","-cp",
            System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),mainClass,"--decode")
            .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        active.set(process);long deadline=System.nanoTime()+timeout.toNanos();
        var result=new FutureTask<PhotoIngestor.Result>(()->read(process));
        try {
            Frames.write(process.getOutputStream(),Map.of("snapshot",snapshot.toString(),"originalName",originalName));
            Thread.ofVirtual().name("decoder-result").start(result);
            while(true) {
                if(cancelled.getAsBoolean() || Thread.currentThread().isInterrupted())throw new IOException("CANCELLED");
                long remaining=deadline-System.nanoTime();if(remaining<=0)throw new IOException("DECODE_TIMEOUT");
                try {
                    var decoded=result.get(Math.min(TimeUnit.NANOSECONDS.toMillis(remaining)+1,50),TimeUnit.MILLISECONDS);
                    if(!process.waitFor(Math.max(1,TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime())),TimeUnit.MILLISECONDS))throw new IOException("DECODE_TIMEOUT");
                    if(process.exitValue()!=0)throw new IOException(process.exitValue()==3?"DECODE_OOM":"DECODE_FAILED");
                    return decoded;
                } catch(TimeoutException waiting){/* keep cancellation responsive */
                } catch(ExecutionException failure){
                    if(cancelled.getAsBoolean() || Thread.currentThread().isInterrupted())throw new IOException("CANCELLED");
                    process.waitFor(500,TimeUnit.MILLISECONDS);
                    if(!process.isAlive() && process.exitValue()==3)throw new IOException("DECODE_OOM");
                    if(!process.isAlive() && process.exitValue()==5)throw new IOException("DECODE_TIMEOUT");
                    if(failure.getCause() instanceof IOException io)throw io;
                    throw new IOException("DECODE_FAILED");
                }
            }
        } finally {
            stop(process);active.compareAndSet(process,null);result.cancel(true);
            process.getOutputStream().close();process.getInputStream().close();
        }
    }
    private PhotoIngestor.Result read(Process process) throws Exception {
        var input=new BufferedInputStream(process.getInputStream());var reply=Frames.read(input);
        if(reply==null)throw new IOException("DECODE_FAILED");
        if(!reply.path("ok").asBoolean()) {
            String error=reply.path("error").asText();
            throw new IOException(error.matches("[A-Z_]{3,64}")?error:"DECODE_FAILED");
        }
        var metadata=Frames.JSON.treeToValue(reply.get("result"),PhotoIngestor.Result.class);
        var binary=new DataInputStream(input);int length=binary.readInt();
        if(length<8 || length>2*1024*1024)throw new IOException("DECODE_FAILED");
        byte[] thumbnail=binary.readNBytes(length);if(thumbnail.length!=length)throw new IOException("DECODE_FAILED");
        return new PhotoIngestor.Result(metadata.contentHash(),metadata.byteSize(),metadata.format(),metadata.width(),metadata.height(),
            metadata.bitDepth(),metadata.metadata(),metadata.warnings(),thumbnail);
    }
    long activePid(){var child=active.get();return child==null?-1:child.pid();}
    public void cancel(){var child=active.get();if(child!=null)stop(child);}
    private static void stop(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);if(process.isAlive())process.destroyForcibly();
        try{process.waitFor(5,TimeUnit.SECONDS);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
    }
    @Override public void close(){cancel();}
}
