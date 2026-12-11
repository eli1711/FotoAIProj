package studio.photoai.photographer.infrastructure;

import java.util.UUID;
import java.time.Instant;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import studio.photoai.photographer.domain.*;

@Repository
public class JpaPhotographerStore implements PhotographerStore {
    private final EntityManager em;
    public JpaPhotographerStore(EntityManager em) { this.em = em; }
    public PhotographerProfile getOrCreate(UUID owner) {
        em.createNativeQuery("""
            insert into app.photographer_profiles(id,display_name,business_name)
            values (:owner, '', '') on conflict (id) do nothing
            """).setParameter("owner", owner).executeUpdate();
        var row = em.createQuery("select p from PhotographerEntity p where p.id=:owner", PhotographerEntity.class)
            .setParameter("owner", owner).getSingleResult();
        return view(row);
    }
    public PhotographerProfile update(UUID owner, String name, String business) {
        getOrCreate(owner);
        var row = em.find(PhotographerEntity.class, owner);
        row.displayName = name.trim(); row.businessName = business.trim(); row.updatedAt = Instant.now();
        em.createNativeQuery("insert into app.audit_logs(owner_id,action) values (:owner, 'profile.updated')")
            .setParameter("owner", owner).executeUpdate();
        em.flush();
        return view(row);
    }
    private PhotographerProfile view(PhotographerEntity p) {
        return new PhotographerProfile(p.id,p.displayName,p.businessName,p.createdAt,p.updatedAt);
    }
}

