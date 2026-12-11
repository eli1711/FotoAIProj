package studio.photoai.shared.infrastructure;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class RuntimeRoleGuard implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public RuntimeRoleGuard(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override
    public void run(ApplicationArguments args) {
        Boolean safe = jdbc.queryForObject("""
            select not r.rolsuper and not r.rolbypassrls and not r.rolcreaterole and not r.rolcreatedb
              and not has_schema_privilege(current_user, 'app', 'CREATE')
              and not exists (
                  select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace
                  where n.nspname='app' and pg_has_role(current_user, c.relowner, 'MEMBER')
              )
            from pg_roles r where r.rolname=current_user
            """, Boolean.class);
        if (!Boolean.TRUE.equals(safe)) throw new IllegalStateException("Database runtime role must be unprivileged and must not own app tables");
    }
}

