package studio.photoai.engine;

import java.io.IOException;

/** Safe, stable code: never includes an input path or decoder exception text. */
public final class IngestionFailure extends IOException {
    public enum Code { UNSUPPORTED_FORMAT, UNSUPPORTED_VARIANT, EXTENSION_MISMATCH, CORRUPT_IMAGE,
        LIMIT_EXCEEDED, INVALID_PROFILE }
    private final Code code;
    public IngestionFailure(Code code) { super(code.name()); this.code = code; }
    public Code code() { return code; }
}
