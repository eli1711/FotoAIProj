package studio.photoai.photographer.infrastructure;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="photographer_profiles", schema="app")
class PhotographerEntity {
    @Id UUID id;
    @Column(name="display_name", nullable=false, length=160) String displayName;
    @Column(name="business_name", nullable=false, length=160) String businessName;
    @Column(name="created_at", nullable=false) Instant createdAt;
    @Column(name="updated_at", nullable=false) Instant updatedAt;
    protected PhotographerEntity() {}
}

