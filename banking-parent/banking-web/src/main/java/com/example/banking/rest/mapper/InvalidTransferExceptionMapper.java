package com.example.banking.rest.mapper;

import com.example.banking.dto.ErrorResponse;
import com.example.banking.exception.InvalidTransferException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class InvalidTransferExceptionMapper implements ExceptionMapper<InvalidTransferException> {
    @Override
    public Response toResponse(InvalidTransferException exception) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(exception.getMessage()))
                .build();
    }
}
