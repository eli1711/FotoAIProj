package studio.photoai.shared.infrastructure;

import java.util.UUID;
import java.util.function.Supplier;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class OwnedTransactions implements studio.photoai.shared.domain.OwnedWork {
    private final TransactionTemplate transaction;
    private final EntityManager entityManager;
    public OwnedTransactions(PlatformTransactionManager manager, EntityManager entityManager) {
        this.transaction = new TransactionTemplate(manager);
        this.entityManager = entityManager;
    }
    public <T> T run(UUID owner, Supplier<T> work) {
        return transaction.execute(status -> {
            entityManager.createNativeQuery("select set_config('app.owner_id', :owner, true)")
                .setParameter("owner", owner.toString()).getSingleResult();
            return work.get();
        });
    }
}

