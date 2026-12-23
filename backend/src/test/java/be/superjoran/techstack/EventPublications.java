package be.superjoran.techstack;

import javax.sql.DataSource;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Test helper around the Spring Modulith event publication registry ({@code public.event_publication}). With
 * {@code completion-mode: delete} a publication disappears once its listener has completed, so "no pending
 * publication mentions X" means every delivery of the events about X has been handled.
 */
public final class EventPublications {

    private final JdbcClient jdbc;

    public EventPublications(DataSource dataSource) {
        this.jdbc = JdbcClient.create(dataSource);
    }

    /**
     * @return the number of publications not yet completed whose serialized event contains {@code value}
     */
    public long pendingMentioning(Object value) {
        return jdbc.sql("SELECT count(*) FROM public.event_publication WHERE serialized_event LIKE :value")
                .param("value", "%" + value + "%")
                .query(Long.class)
                .single();
    }
}
