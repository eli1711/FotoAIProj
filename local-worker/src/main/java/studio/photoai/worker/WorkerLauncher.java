package studio.photoai.worker;

import studio.photoai.engine.EngineIdentity;

public final class WorkerLauncher {
    private WorkerLauncher() {}
    public static void main(String[] args) {
        if (args.length != 1 || !"--version".equals(args[0])) {
            System.err.println("Phase 1 bootstrap. Supported command: --version. No file or network operations are enabled.");
            System.exit(2);
        }
        var engine = EngineIdentity.current();
        System.out.println("PhotoAI local-worker 0.1.0; engine=" + engine.name() + "; recipeSchema=" + engine.recipeSchemaVersion());
    }
}

