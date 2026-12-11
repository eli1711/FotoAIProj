package studio.photoai.photographer.application;

import java.util.UUID;
import org.springframework.stereotype.Service;
import studio.photoai.photographer.domain.*;
import studio.photoai.shared.domain.OwnedWork;

@Service
public class PhotographerService {
    private final PhotographerStore store;
    private final OwnedWork transactions;
    public PhotographerService(PhotographerStore store, OwnedWork transactions) {
        this.store=store; this.transactions=transactions;
    }
    public PhotographerProfile me(UUID owner) { return transactions.run(owner, () -> store.getOrCreate(owner)); }
    public PhotographerProfile update(UUID owner, String name, String business) {
        return transactions.run(owner, () -> store.update(owner,name,business));
    }
}

