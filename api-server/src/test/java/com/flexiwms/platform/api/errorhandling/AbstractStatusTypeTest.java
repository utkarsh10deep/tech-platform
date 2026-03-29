package com.flexiwms.platform.api.errorhandling;

import org.junit.jupiter.api.Test;

import javax.ws.rs.core.Response;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbstractStatusTypeTest {

    @Test
    void customReasonPhraseExceptionStatusType_exposesFamilyAndCode() {
        CustomReasonPhraseExceptionStatusType st =
                new CustomReasonPhraseExceptionStatusType(Response.Status.BAD_REQUEST);
        assertEquals(Response.Status.Family.CLIENT_ERROR, st.getFamily());
        assertEquals(400, st.getStatusCode());
        assertEquals("Custom error message", st.getReasonPhrase());
    }

    @Test
    void abstractStatusType_canBeSubclassed() {
        AbstractStatusType st = new AbstractStatusType(Response.Status.NO_CONTENT, "empty") {};
        assertEquals(204, st.getStatusCode());
        assertEquals(Response.Status.Family.SUCCESSFUL, st.getFamily());
        assertEquals("empty", st.getReasonPhrase());
    }
}
