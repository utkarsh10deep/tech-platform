package com.flexiwms.platform.api.errorhandling;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class CustomReasonPhraseExceptionMapper implements ExceptionMapper<CustomReasonPhraseException> {

    @Override
    public Response toResponse(CustomReasonPhraseException ex) {
        return Response.status(new CustomReasonPhraseExceptionStatusType(Status.BAD_REQUEST))
                .entity("Custom Reason Phrase exception occurred : " + ex.getMessage())
                .build();
    }
}
