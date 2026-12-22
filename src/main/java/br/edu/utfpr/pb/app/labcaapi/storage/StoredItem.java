package br.edu.utfpr.pb.app.labcaapi.storage;

import java.time.ZonedDateTime;

/**
 * Item de listagem do bucket. {@code lastModified} pode ser nulo.
 */
public record StoredItem(String key, ZonedDateTime lastModified) {
}
