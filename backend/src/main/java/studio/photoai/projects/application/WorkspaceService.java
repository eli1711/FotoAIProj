package studio.photoai.projects.application;

import java.util.*;
import org.springframework.stereotype.Service;
import studio.photoai.projects.domain.*;
import studio.photoai.photographer.domain.PhotographerStore;
import studio.photoai.shared.domain.*;

@Service
public class WorkspaceService {
    private final WorkspaceStore store;
    private final OwnedWork work;
    private final PhotographerStore photographers;
    public WorkspaceService(WorkspaceStore store,OwnedWork work,PhotographerStore photographers) {
        this.store=store;this.work=work;this.photographers=photographers;
    }
    public Project create(UUID owner,Project.Draft draft) {return work.run(owner,()->{photographers.getOrCreate(owner);return store.create(owner,draft);});}
    public Project get(UUID owner,UUID id) {return work.run(owner,()->store.get(owner,id));}
    public CursorPage<Project> list(UUID owner,String status,int limit,String cursor) {return work.run(owner,()->store.list(owner,status,limit,cursor));}
    public Project update(UUID owner,UUID id,long revision,Project.Draft draft) {return work.run(owner,()->store.update(owner,id,revision,draft));}
    public Project archive(UUID owner,UUID id,long revision,boolean archived) {return work.run(owner,()->store.archive(owner,id,revision,archived));}
    public Project duplicate(UUID owner,UUID id,long revision,String name) {return work.run(owner,()->store.duplicate(owner,id,revision,name));}
    public void delete(UUID owner,UUID id,long revision) {work.run(owner,()->{store.delete(owner,id,revision);return null;});}
    public Map<String,Object> dashboard(UUID owner) {return work.run(owner,()->store.dashboard(owner));}
    public List<WorkspaceStore.Activity> activities(UUID owner,int limit) {return work.run(owner,()->store.activities(owner,limit));}
    public List<WorkspaceStore.Notification> notifications(UUID owner,int limit) {return work.run(owner,()->store.notifications(owner,limit));}
    public WorkspaceStore.Notification markRead(UUID owner,UUID id,boolean read) {return work.run(owner,()->store.markRead(owner,id,read));}
}

