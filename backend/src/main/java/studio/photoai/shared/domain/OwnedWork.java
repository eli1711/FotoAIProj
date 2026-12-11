package studio.photoai.shared.domain;

import java.util.UUID;
import java.util.function.Supplier;

public interface OwnedWork {
    <T> T run(UUID owner, Supplier<T> work);
}
