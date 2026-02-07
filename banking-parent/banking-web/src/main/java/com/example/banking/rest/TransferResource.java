package com.example.banking.rest;

import com.example.banking.dto.TransferRequest;
import com.example.banking.dto.TransferResponse;
import com.example.banking.model.Transfer;
import com.example.banking.service.TransferService;

import javax.ejb.EJB;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.stream.Collectors;

@Path("/transfers")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class TransferResource {

    @EJB
    private TransferService transferService;

    @POST
    public Response create(TransferRequest request) {
        Transfer transfer = transferService.transfer(
                request.getFromAccountId(),
                request.getToAccountId(),
                request.getAmount()
        );
        return Response.status(Response.Status.CREATED).entity(toResponse(transfer)).build();
    }

    @GET
    @Path("/{id}")
    public TransferResponse find(@PathParam("id") Long id) {
        return toResponse(transferService.find(id));
    }

    @GET
    public List<TransferResponse> list(@QueryParam("accountId") Long accountId) {
        if (accountId == null) {
            throw new javax.ws.rs.BadRequestException("Query param accountId is required");
        }
        return transferService.listByAccount(accountId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    private TransferResponse toResponse(Transfer transfer) {
        TransferResponse response = new TransferResponse();
        response.setId(transfer.getId());
        response.setFromAccountId(transfer.getFromAccount().getId());
        response.setToAccountId(transfer.getToAccount().getId());
        response.setAmount(transfer.getAmount());
        response.setStatus(transfer.getStatus().name());
        response.setCreatedAt(transfer.getCreatedAt());
        return response;
    }
}
