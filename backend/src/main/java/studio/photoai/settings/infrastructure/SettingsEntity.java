package studio.photoai.settings.infrastructure;

import java.util.UUID;
import jakarta.persistence.*;
import studio.photoai.settings.domain.UserPreferences.*;

@Entity
@Table(name="user_settings",schema="app")
class SettingsEntity {
    @Id @Column(name="owner_id") UUID owner;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) Theme theme;
    @Enumerated(EnumType.STRING) @Column(name="performance_profile",nullable=false,length=24) PerformanceProfile performanceProfile;
    protected SettingsEntity() {}
}

