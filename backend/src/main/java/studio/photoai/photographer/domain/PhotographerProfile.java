package studio.photoai.photographer.domain;

import java.time.Instant;
import java.util.UUID;

public record PhotographerProfile(UUID id, String displayName, String businessName, Instant createdAt, Instant updatedAt) {}

