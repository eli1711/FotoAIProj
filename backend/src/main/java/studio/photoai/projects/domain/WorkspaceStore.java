package studio.photoai.projects.domain;

import java.util.*;
import java.time.Instant;
import studio.photoai.shared.domain.CursorPage;

public interface WorkspaceStore {
    Project create(UUID owner,Project.Draft draft);
    Project get(UUID owner,UUID id);
    CursorPage<Project> list(UUID owner,String status,int limit,String cursor);
    Project update(UUID owner,UUID id,long revision,Project.Draft draft);
    Project archive(UUID owner,UUID id,long revision,boolean archived);
    Project duplicate(UUID owner,UUID id,long revision,String name);
    void delete(UUID owner,UUID id,long revision);
    Map<String,Object> dashboard(UUID owner);
    List<Activity> activities(UUID owner,int limit);
    List<Notification> notifications(UUID owner,int limit);
    Notification markRead(UUID owner,UUID id,boolean read);
    record Activity(UUID id,String action,UUID projectId,Map<String,Object> details,Instant createdAt) {}
    record Notification(UUID id,String type,UUID projectId,Map<String,Object> details,boolean read,Instant createdAt) {}
}

