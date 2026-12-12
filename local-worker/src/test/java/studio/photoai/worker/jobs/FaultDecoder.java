package studio.photoai.worker.jobs;

import java.io.*;
import java.nio.file.Path;
import studio.photoai.engine.PhotoIngestor;
import studio.photoai.worker.protocol.Frames;

/** Test-only process entry point. Never selected by the production runner or IPC. */
public final class FaultDecoder {
    public static void main(String[] args) throws Exception {
        var frame=Frames.read(new BufferedInputStream(System.in));String name=frame.path("originalName").asText();
        if(name.equals("sleep")){Thread.sleep(10000);return;}
        if(name.equals("oom")){System.out.write(new byte[128*1024*1024]);return;}
        DecodeChild.writeResult(System.out,new PhotoIngestor().ingest(Path.of(frame.path("snapshot").asText()),name));
    }
}
