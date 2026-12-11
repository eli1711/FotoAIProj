package studio.photoai.projects.infrastructure;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;
import studio.photoai.projects.domain.*;
import studio.photoai.shared.domain.*;

@Repository
public class JdbcWorkspaceStore implements WorkspaceStore {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    public JdbcWorkspaceStore(JdbcTemplate jdbc,ObjectMapper json) {this.jdbc=jdbc;this.json=json;}
    private String encode(Object value) {
        try{return json.writeValueAsString(value);}catch(Exception ex){throw new IllegalArgumentException("Invalid JSON fields");}
    }
    private <T> T decode(String value,Class<T> type) {
        try{return json.readValue(value,type);}catch(Exception ex){throw new IllegalStateException("Invalid stored configuration");}
    }
    private Map<String,Object> details(String value) {
        try{return json.readValue(value,new TypeReference<Map<String,Object>>(){});}catch(Exception ex){throw new IllegalStateException("Invalid stored details");}
    }
    private final RowMapper<Project> mapper=(r,n)->new Project(r.getObject("id",UUID.class),r.getObject("owner_id",UUID.class),
        r.getString("name"),r.getString("description"),r.getObject("event_date",java.time.LocalDate.class),r.getString("category"),
        r.getObject("source_ref",UUID.class),decode(r.getString("export_settings"),Project.ExportOptions.class),
        r.getString("status"),r.getLong("revision"),r.getTimestamp("created_at").toInstant(),r.getTimestamp("updated_at").toInstant());
    public Project create(UUID owner,Project.Draft draft) {
        var result=jdbc.query("""
            insert into app.projects(owner_id,name,description,event_date,category,source_ref,export_settings)
            values (?,?,?,?,?,?,?::jsonb) returning *
            """,mapper,owner,draft.name(),draft.description(),draft.eventDate(),draft.category(),draft.sourceRef(),encode(draft.exportSettings())).getFirst();
        event(owner,result.id(),"project.created",Map.of("name",result.name()),true);
        return result;
    }
    public Project get(UUID owner,UUID id) {
        var rows=jdbc.query("select * from app.projects where id=? and owner_id=? and deleted_at is null",mapper,id,owner);
        if(rows.isEmpty()) throw ApplicationFailure.notFound(); return rows.getFirst();
    }
    public CursorPage<Project> list(UUID owner,String status,int limit,String cursor) {
        if(limit<1 || limit>100 || (status!=null && !Set.of("ACTIVE","ARCHIVED","ALL").contains(status)))
            throw new IllegalArgumentException("Invalid pagination");
        String where=""; var args=new ArrayList<Object>(); args.add(owner);
        if(status!=null && !"ALL".equals(status)) {where+=" and status=?";args.add(status);}
        if(cursor!=null && !cursor.isBlank()) {
            try {
                String[] parts=new String(Base64.getUrlDecoder().decode(cursor),StandardCharsets.UTF_8).split("\\|");
                Instant at=Instant.parse(parts[0]);UUID id=UUID.fromString(parts[1]);
                where+=" and (created_at<? or (created_at=? and id<?))";
                args.add(Timestamp.from(at));args.add(Timestamp.from(at));args.add(id);
            }catch(Exception ex){throw new IllegalArgumentException("Invalid cursor");}
        }
        args.add(limit+1);
        var rows=jdbc.query("select * from app.projects where owner_id=? and deleted_at is null"+where+" order by created_at desc,id desc limit ?",mapper,args.toArray());
        boolean more=rows.size()>limit; var result=List.copyOf(rows.subList(0,Math.min(limit,rows.size())));
        String next=more?Base64.getUrlEncoder().withoutPadding().encodeToString((result.getLast().createdAt()+"|"+result.getLast().id()).getBytes(StandardCharsets.UTF_8)):null;
        return new CursorPage<>(result,next);
    }
    private Project current(UUID owner,UUID id,long revision) {
        var p=get(owner,id); if(p.revision()!=revision) throw ApplicationFailure.stale(); return p;
    }
    public Project update(UUID owner,UUID id,long revision,Project.Draft draft) {
        current(owner,id,revision);
        var rows=jdbc.query("""
            update app.projects set name=?,description=?,event_date=?,category=?,source_ref=?,export_settings=?::jsonb,
            revision=revision+1,updated_at=now() where id=? and owner_id=? and revision=? and deleted_at is null returning *
            """,mapper,draft.name(),draft.description(),draft.eventDate(),draft.category(),draft.sourceRef(),encode(draft.exportSettings()),id,owner,revision);
        if(rows.isEmpty()) throw ApplicationFailure.stale();
        event(owner,id,"project.updated",Map.of("name",draft.name()),false);return rows.getFirst();
    }
    public Project archive(UUID owner,UUID id,long revision,boolean archived) {
        current(owner,id,revision);
        var rows=jdbc.query("update app.projects set status=?,revision=revision+1,updated_at=now() where id=? and owner_id=? and revision=? and deleted_at is null returning *",
            mapper,archived?"ARCHIVED":"ACTIVE",id,owner,revision);
        if(rows.isEmpty()) throw ApplicationFailure.stale();
        event(owner,id,archived?"project.archived":"project.reactivated",Map.of(),true);return rows.getFirst();
    }
    public Project duplicate(UUID owner,UUID id,long revision,String name) {
        var p=current(owner,id,revision);
        var copy=create(owner,new Project.Draft(name,p.description(),p.eventDate(),p.category(),p.sourceRef(),p.exportSettings()));
        event(owner,copy.id(),"project.duplicated",Map.of("sourceProjectId",id.toString()),false);
        return copy;
    }
    public void delete(UUID owner,UUID id,long revision) {
        current(owner,id,revision);
        if(jdbc.update("update app.projects set deleted_at=now(),revision=revision+1,updated_at=now() where id=? and owner_id=? and revision=? and deleted_at is null",id,owner,revision)!=1)
            throw ApplicationFailure.stale();
        event(owner,id,"project.deleted",Map.of(),true);
    }
    public Map<String,Object> dashboard(UUID owner) {
        var result=new LinkedHashMap<String,Object>();
        result.put("projects",jdbc.queryForObject("select count(*) from app.projects where owner_id=? and deleted_at is null",Long.class,owner));
        result.put("activeProjects",jdbc.queryForObject("select count(*) from app.projects where owner_id=? and deleted_at is null and status='ACTIVE'",Long.class,owner));
        result.put("archivedProjects",jdbc.queryForObject("select count(*) from app.projects where owner_id=? and deleted_at is null and status='ARCHIVED'",Long.class,owner));
        result.put("photos",null);result.put("averageProcessingSeconds",null);result.put("externalAiUsage",null);result.put("favoritePresets",null);
        result.put("recentProjects",list(owner,"ALL",5,null).items());
        result.put("activities",activities(owner,12));
        result.put("unreadNotifications",jdbc.queryForObject("select count(*) from app.notifications where owner_id=? and not is_read",Long.class,owner));
        result.put("updatedAt",Instant.now());
        return result;
    }
    private void event(UUID owner,UUID project,String action,Map<String,Object> values,boolean notify) {
        String payload=encode(values);
        jdbc.update("insert into app.audit_logs(owner_id,project_id,action,details) values (?,?,?,?::jsonb)",owner,project,action,payload);
        if(notify) jdbc.update("insert into app.notifications(owner_id,project_id,type,details) values (?,?,?,?::jsonb)",owner,project,action,payload);
    }
    public List<Activity> activities(UUID owner,int limit) {
        if(limit<1 || limit>100)throw new IllegalArgumentException("Invalid limit");
        return jdbc.query("select * from app.audit_logs where owner_id=? order by created_at desc,id desc limit ?",
            (r,n)->new Activity(r.getObject("id",UUID.class),r.getString("action"),r.getObject("project_id",UUID.class),details(r.getString("details")),r.getTimestamp("created_at").toInstant()),owner,limit);
    }
    private final RowMapper<Notification> notificationMapper=(r,n)->new Notification(r.getObject("id",UUID.class),r.getString("type"),
        r.getObject("project_id",UUID.class),details(r.getString("details")),r.getBoolean("is_read"),r.getTimestamp("created_at").toInstant());
    public List<Notification> notifications(UUID owner,int limit) {
        if(limit<1 || limit>100)throw new IllegalArgumentException("Invalid limit");
        return jdbc.query("select * from app.notifications where owner_id=? order by created_at desc,id desc limit ?",notificationMapper,owner,limit);
    }
    public Notification markRead(UUID owner,UUID id,boolean read) {
        var rows=jdbc.query("update app.notifications set is_read=? where id=? and owner_id=? returning *",notificationMapper,read,id,owner);
        if(rows.isEmpty())throw ApplicationFailure.notFound();return rows.getFirst();
    }
}

