package com.flexiwms.platform.infrastructure.persistence.resources;


import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLSelector;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

public interface SQLDBOperations {

    String select(final ReadInformation readInfo,
                  final ResourceDefinition definition,
                  final boolean topResultOnly);

    default String insert(final ResourceDefinition definition,
                          final Map<String, Object> queryParams) {
        final var sqlDefinition = (SQLDefinition) definition;
        final var tableName = sqlDefinition.getTableName();
        final StringBuilder query = new StringBuilder("INSERT INTO ").append(tableName).append(" (");
        final var placeholders = new StringBuilder();

        for (Iterator<String> iter = queryParams.keySet().iterator(); iter.hasNext(); ) {
            String key = iter.next();
            query.append(key);
            placeholders.append(":").append(key);
            if (iter.hasNext()) {
                query.append(", ");
                placeholders.append(", ");
            }
        }

        query.append(") VALUES (").append(placeholders).append(");");
        return query.toString();
    }

    default String update(final ResourceDefinition definition,
                          final Map<String, Object> queryParams) {
        final var sqlDefinition = (SQLDefinition) definition;
        final var tableName = sqlDefinition.getTableName();
        final StringBuilder query = new StringBuilder("UPDATE ").append(tableName).append(" SET ");

        for (final var iterator = queryParams.keySet().iterator(); iterator.hasNext(); ) {
            final var key = iterator.next();
            query.append(key).append(" = :").append(key);
            if (iterator.hasNext()) {
                query.append(", ");
            }
        }

        Optional
                .ofNullable(sqlDefinition.getWhereClause())
                .map(SQLSelector::new)
                .map(SQLSelector::getDecoded)
                .map(clause -> " WHERE " + clause)
                .ifPresent(clause -> query.append(" ").append(clause));

        return query.toString();
    }
}
