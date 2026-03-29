package com.flexiwms.platform.infrastructure.persistence.resources.sql.mariadb;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.persistence.resources.SQLDBOperations;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLSelector;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.Optional;

public class MariaDBOperations implements SQLDBOperations {

    @Override
    public String select(final ReadInformation readInfo,
                         final ResourceDefinition definition,
                         final boolean topResultOnly) {

        final var sqlDefinition = (SQLDefinition) definition;
        final var tableName = sqlDefinition.getTableName();

        if (tableName == null) {
            throw new NonTransientException("tableName is required");
        }

        final var query = new StringBuilder("SELECT ")
                .append("* FROM ")
                .append(tableName);

        Optional
                .ofNullable(sqlDefinition.getWhereClause())
                .map(SQLSelector::new)
                .map(SQLSelector::getDecoded)
                .ifPresent(clause -> query.append(" WHERE ").append(clause));

        Optional
                .ofNullable(sqlDefinition.getOrderByColumn())
                .ifPresent(column -> query.append(" ORDER BY ")
                        .append(column)
                        .append(sqlDefinition.isOrderByDescending() ? " DESC " : ""));

        query.append(topResultOnly ? " LIMIT 1" : "");

        return query.toString();
    }
}
