package com.flexiwms.platform.api.errorhandling;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AppExceptionAndErrorModelsTest {

    @Test
    void appException_fullConstructor_exposesFields() {
        AppException ex = new AppException(400, 42, "msg", "dev", "https://doc");
        assertEquals(400, ex.getStatus());
        assertEquals(42, ex.getCode());
        assertEquals("msg", ex.getMessage());
        assertEquals("dev", ex.getDeveloperMessage());
        assertEquals("https://doc", ex.getLink());
    }

    @Test
    void appException_defaultConstructor_allowsMutation() {
        AppException ex = new AppException();
        ex.setStatus(503);
        ex.setCode(9);
        ex.setDeveloperMessage("d");
        ex.setLink("l");
        assertEquals(503, ex.getStatus());
        assertEquals(9, ex.getCode());
        assertEquals("d", ex.getDeveloperMessage());
        assertEquals("l", ex.getLink());
    }

    @Test
    void errorResponse_builder_setsCodeAndMessage() {
        ErrorResponse r = ErrorResponse.builder().code(10).message("oops").build();
        assertEquals("ErrorResponse[code=10, message='oops']", r.toString());
    }

    @Test
    void errorMessage_fromAppException_mapsFields() {
        AppException ex = new AppException(418, 7, "tea", "brew", "link");
        ErrorMessage em = new ErrorMessage(ex);
        assertEquals(418, em.getStatus());
        assertEquals(7, em.getCode());
        assertEquals("tea", em.getMessage());
        assertEquals("brew", em.getDeveloperMessage());
        assertEquals("link", em.getLink());
    }

    @Test
    void errorMessage_fromNotFoundException_setsStatusAndLink() {
        javax.ws.rs.NotFoundException nfe = new javax.ws.rs.NotFoundException("missing");
        ErrorMessage em = new ErrorMessage(nfe);
        assertEquals(404, em.getStatus());
        assertEquals("missing", em.getMessage());
        assertEquals(
                "https://jersey.java.net/apidocs/2.8/jersey/javax/ws/rs/NotFoundException.html",
                em.getLink());
    }

    @Test
    void errorMessage_defaultConstructor_hasNullMessage() {
        ErrorMessage em = new ErrorMessage();
        assertNull(em.getMessage());
    }
}
