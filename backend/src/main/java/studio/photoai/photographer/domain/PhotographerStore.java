package studio.photoai.photographer.domain;

import java.util.UUID;

public interface PhotographerStore {
    PhotographerProfile getOrCreate(UUID owner);
    PhotographerProfile update(UUID owner, String displayName, String businessName);
}

