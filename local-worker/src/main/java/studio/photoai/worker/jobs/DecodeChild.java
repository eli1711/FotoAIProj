package studio.photoai.worker.jobs;

import java.io.*;
import java.nio.file.Path;
import java.util.Map;
import studio.photoai.engine.*;
import studio.photoai.worker.protocol.*;
import static studio.photoai.worker.protocol.WorkerProtocol.*;

public final class DecodeChild {
    private DecodeChild(){}
    public static int run() {
        Thread.ofPlatform().daemon().name("decoder-deadline").start(()->{
            try{Thread.sleep(60000);Runtime.getRuntime().halt(5);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}
        });
        try {
            var input=new BufferedInputStream(System.in);var job=Frames.read(input);
            if(job==null)throw new IOException("INVALID_REQUEST");fields(job,"snapshot","originalName");
            Thread.ofPlatform().daemon().name("decoder-parent").start(()->{
                try{if(input.read()==-1)Runtime.getRuntime().halt(4);}catch(IOException disconnected){Runtime.getRuntime().halt(4);}
            });
            var result=new PhotoIngestor().ingest(Path.of(text(job,"snapshot")),text(job,"originalName"));
            writeResult(System.out,result);return 0;
        } catch(Exception failure) {
            String code=failure instanceof IngestionFailure image?image.code().name():safeCode(failure);
            try{Frames.write(System.out,Map.of("ok",false,"error",code));}catch(IOException ignored){}
            return 2;
        }
    }
    static void writeResult(OutputStream output,PhotoIngestor.Result result) throws IOException {
        var metadata=Frames.JSON.valueToTree(result);((com.fasterxml.jackson.databind.node.ObjectNode)metadata).remove("thumbnail");
        Frames.write(output,Map.of("ok",true,"result",metadata));
        var binary=new DataOutputStream(output);binary.writeInt(result.thumbnail().length);binary.write(result.thumbnail());binary.flush();
    }
}
