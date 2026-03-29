package com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql;


import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.persistence.resources.SQLDBOperations;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLSelector;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.Optional;

public class MSSQLOperations implements SQLDBOperations {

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
                .append(topResultOnly ? "TOP 1 " : "")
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

        return query.toString();
    }
}
