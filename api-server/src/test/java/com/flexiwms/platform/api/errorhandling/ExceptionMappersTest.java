package com.flexiwms.platform.api.errorhandling;

import com.flexiwms.platform.api.AppConstants;
import org.junit.jupiter.api.Test;

import javax.ws.rs.NotFoundException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionMappersTest {

    @Test
    void appExceptionMapper_returnsJsonWithStatus() {
        AppExceptionMapper mapper = new AppExceptionMapper();
        AppException ex = new AppException(409, 1, "conflict", null, null);
        Response r = mapper.toResponse(ex);
        assertEquals(409, r.getStatus());
        assertTrue(r.getMediaType().toString().contains("json"));
        assertTrue(r.getEntity() instanceof ErrorMessage);
        ErrorMessage em = (ErrorMessage) r.getEntity();
        assertEquals(409, em.getStatus());
        assertEquals("conflict", em.getMessage());
    }

    @Test
    void notFoundExceptionMapper_usesUnderlyingResponseStatus() {
        Response nf = Response.status(404).entity("gone").build();
        NotFoundException ex = new NotFoundException(nf);
        NotFoundExceptionMapper mapper = new NotFoundExceptionMapper();
        Response r = mapper.toResponse(ex);
        assertEquals(404, r.getStatus());
        assertTrue(r.getEntity() instanceof ErrorMessage);
    }

    @Test
    void genericExceptionMapper_webApplicationException_preservesStatus() {
        GenericExceptionMapper mapper = new GenericExceptionMapper();
        Response orig = Response.status(422).build();
        WebApplicationException ex = new WebApplicationException(orig);
        Response r = mapper.toResponse(ex);
        assertEquals(422, r.getStatus());
        ErrorMessage em = (ErrorMessage) r.getEntity();
        assertEquals(422, em.getStatus());
        assertEquals(AppConstants.GENERIC_APP_ERROR_CODE, em.getCode());
    }

    @Test
    void genericExceptionMapper_plainThrowable_isInternalServerError() {
        GenericExceptionMapper mapper = new GenericExceptionMapper();
        Response r = mapper.toResponse(new IllegalStateException("boom"));
        assertEquals(500, r.getStatus());
        ErrorMessage em = (ErrorMessage) r.getEntity();
        assertEquals("boom", em.getMessage());
        assertNotNull(em.getDeveloperMessage());
        assertTrue(em.getDeveloperMessage().contains("IllegalStateException"));
        assertEquals(AppConstants.FLEXIWMS_API_URI, em.getLink());
    }

    @Test
    void customReasonPhraseExceptionMapper_returnsBadRequestWithPhrase() {
        CustomReasonPhraseExceptionMapper mapper = new CustomReasonPhraseExceptionMapper();
        Response r = mapper.toResponse(new CustomReasonPhraseException(99, "bad"));
        assertEquals(400, r.getStatus());
        assertEquals(
                "Custom Reason Phrase exception occurred : bad",
                r.getEntity().toString());
    }
}
