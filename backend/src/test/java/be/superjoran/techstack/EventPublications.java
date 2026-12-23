package be.superjoran.techstack;

import javax.sql.DataSource;

import org.springframework.jdbc.core.simple.JdbcClient;

public final class EventPublications {

    private final JdbcClient jdbc;

    public EventPublications(DataSource dataSource) {
        this.jdbc = JdbcClient.create(dataSource);
    }

    public long pendingMentioning(Object value) {
        return jdbc.sql("SELECT count(*) FROM public.event_publication WHERE serialized_event LIKE :value")
                .param("value", "%" + value + "%")
                .query(Long.class)
                .single();
    }
}
