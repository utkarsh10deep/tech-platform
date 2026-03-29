package com.flexiwms.platform.infrastructure.persistence.resources.cosmosDB;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConstantsTest {

    @Test
    void maxMessages_isOneMillion() {
        assertEquals(1_000_000, Constants.MAX_NO_OF_MESSAGES);
    }
}
