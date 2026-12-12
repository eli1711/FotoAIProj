package studio.photoai.worker;

import studio.photoai.engine.EngineIdentity;
import studio.photoai.worker.protocol.WorkerProtocol;
import java.io.*;
import java.nio.file.Path;

public final class WorkerLauncher {
    private WorkerLauncher() {}
    public static void main(String[] args) {
        if (args.length != 1 || (!"--version".equals(args[0]) && !"--ipc".equals(args[0]) && !"--decode".equals(args[0]))) {
            System.err.println("Supported commands: --version, --ipc, --decode.");
            System.exit(2);
        }
        if("--decode".equals(args[0])){System.exit(studio.photoai.worker.jobs.DecodeChild.run());return;}
        if("--ipc".equals(args[0])) {
            try {
                Path root=catalogRoot();
                new WorkerProtocol(owner->new LocalWorker(root,owner)).run(new BufferedInputStream(System.in),System.out);
            } catch(Exception failure){System.err.println("WORKER_STOPPED");System.exit(1);}
            return;
        }
        var engine = EngineIdentity.current();
        System.out.println("PhotoAI local-worker 0.1.0; engine=" + engine.name() + "; recipeSchema=" + engine.recipeSchemaVersion());
    }
    private static Path catalogRoot() {
        String override=System.getProperty("photoai.catalogRoot");
        if(override!=null)return Path.of(override);
        if(System.getProperty("os.name").startsWith("Windows")) {
            String appData=System.getenv("LOCALAPPDATA");
            if(appData==null)throw new IllegalStateException("PRIVATE_STORAGE_UNAVAILABLE");
            return Path.of(appData,"PhotoAIStudio","catalogs");
        }
        return Path.of(System.getProperty("user.home"),"Library","Application Support","PhotoAIStudio","catalogs");
    }
}

