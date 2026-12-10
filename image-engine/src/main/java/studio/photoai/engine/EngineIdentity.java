package studio.photoai.engine;

/** Protocol identity only; image operators are introduced in phase 3. */
public record EngineIdentity(String name, int recipeSchemaVersion) {
    public static EngineIdentity current() { return new EngineIdentity("photoai-java", 1); }
}

