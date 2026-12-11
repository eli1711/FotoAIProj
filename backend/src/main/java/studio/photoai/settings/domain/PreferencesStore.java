package studio.photoai.settings.domain;

import java.util.UUID;
public interface PreferencesStore {
    UserPreferences get(UUID owner);
    UserPreferences save(UUID owner, UserPreferences preferences);
}

