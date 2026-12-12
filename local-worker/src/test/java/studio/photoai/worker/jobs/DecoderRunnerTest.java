package studio.photoai.worker.jobs;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DecoderRunnerTest {
    @TempDir Path directory;
    private Path image() throws IOException {Path file=directory.resolve("input.png");ImageIO.write(new BufferedImage(8,5,BufferedImage.TYPE_INT_RGB),"PNG",file.toFile());return file;}
    @Test void decodesInAnIsolatedProcess() throws Exception {
        try(var runner=new DecoderRunner()) {
            var result=runner.decode(image(),"input.png",()->false);assertEquals(8,result.width());assertEquals(5,result.height());
            assertNotNull(ImageIO.read(new java.io.ByteArrayInputStream(result.thumbnail())));assertEquals(-1,runner.activePid());
        }
    }
    @Test void killsDeadlineAndOutOfMemoryProcessesAndAcceptsTheNextItem() throws Exception {
        Path file=image();
        try(var runner=new DecoderRunner(Duration.ofMillis(500),32,FaultDecoder.class.getName())) {
            assertEquals("DECODE_TIMEOUT",assertThrows(IOException.class,()->runner.decode(file,"sleep",()->false)).getMessage());
        }
        try(var runner=new DecoderRunner(Duration.ofSeconds(10),32,FaultDecoder.class.getName())) {
            assertEquals("DECODE_OOM",assertThrows(IOException.class,()->runner.decode(file,"oom",()->false)).getMessage());
            assertEquals(8,runner.decode(file,"input.png",()->false).width());
        }
    }
    @Test void cancellationStopsTheActiveChild() throws Exception {
        Path file=image();var cancelled=new java.util.concurrent.atomic.AtomicBoolean();
        try(var runner=new DecoderRunner(Duration.ofSeconds(10),32,FaultDecoder.class.getName());var executor=Executors.newSingleThreadExecutor()) {
            var task=executor.submit(()->runner.decode(file,"sleep",cancelled::get));
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);long pid;
            while((pid=runner.activePid())<0 && System.nanoTime()<until)Thread.sleep(10);
            assertTrue(pid>0);cancelled.set(true);
            assertEquals("CANCELLED",assertThrows(ExecutionException.class,()->task.get(5,TimeUnit.SECONDS)).getCause().getMessage());
            assertFalse(ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false));
        }
    }
}
