package studio.photoai.settings.application;

import java.util.UUID;
import org.springframework.stereotype.Service;
import studio.photoai.settings.domain.*;
import studio.photoai.shared.domain.OwnedWork;
import studio.photoai.photographer.domain.PhotographerStore;

@Service
public class PreferencesService {
    private final PreferencesStore store;
    private final PhotographerStore photographers;
    private final OwnedWork transactions;
    public PreferencesService(PreferencesStore store, PhotographerStore photographers, OwnedWork transactions) {
        this.store=store;this.photographers=photographers;this.transactions=transactions;
    }
    public UserPreferences get(UUID owner) { return transactions.run(owner,() -> store.get(owner)); }
    public UserPreferences save(UUID owner,UserPreferences value) {
        return transactions.run(owner,() -> { photographers.getOrCreate(owner); return store.save(owner,value); });
    }
}

