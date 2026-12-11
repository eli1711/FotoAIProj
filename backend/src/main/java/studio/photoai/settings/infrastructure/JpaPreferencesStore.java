package studio.photoai.settings.infrastructure;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import studio.photoai.settings.domain.*;

@Repository
public class JpaPreferencesStore implements PreferencesStore {
    private final EntityManager em;
    public JpaPreferencesStore(EntityManager em) { this.em=em; }
    public UserPreferences get(UUID owner) {
        var rows=em.createQuery("select s from SettingsEntity s where s.owner=:owner",SettingsEntity.class)
            .setParameter("owner",owner).getResultList();
        return rows.isEmpty()?UserPreferences.defaults():new UserPreferences(rows.getFirst().theme,rows.getFirst().performanceProfile);
    }
    public UserPreferences save(UUID owner, UserPreferences preferences) {
        em.createNativeQuery("""
            insert into app.user_settings(owner_id,theme,performance_profile)
            values (:owner,:theme,:profile) on conflict(owner_id) do update
            set theme=excluded.theme,performance_profile=excluded.performance_profile,updated_at=now()
            """).setParameter("owner",owner).setParameter("theme",preferences.theme().name())
            .setParameter("profile",preferences.performanceProfile().name()).executeUpdate();
        em.createNativeQuery("insert into app.audit_logs(owner_id,action) values (:owner,'settings.updated')")
            .setParameter("owner",owner).executeUpdate();
        return preferences;
    }
}

