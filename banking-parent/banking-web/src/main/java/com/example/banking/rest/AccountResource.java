package com.example.banking.rest;

import com.example.banking.dto.AccountRequest;
import com.example.banking.dto.AccountResponse;
import com.example.banking.dto.AccountUpdateRequest;
import com.example.banking.model.Account;
import com.example.banking.service.AccountService;

import javax.ejb.EJB;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.stream.Collectors;

@Path("/accounts")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AccountResource {
    @EJB
    private AccountService accountService;

    @POST
    public Response create(AccountRequest request) {
        Account account = accountService.create(request.getUserId(), request.getInitialBalance(), request.getCurrency());
        return Response.status(Response.Status.CREATED).entity(toResponse(account)).build();
    }

    @GET
    @Path("/{id}")
    public AccountResponse find(@PathParam("id") Long id) {
        return toResponse(accountService.find(id));
    }

    @GET
    public List<AccountResponse> list(@QueryParam("userId") Long userId) {
        if (userId == null) {
            throw new javax.ws.rs.BadRequestException("Query param userId is required");
        }
        return accountService.listByUser(userId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PUT
    @Path("/{id}")
    public AccountResponse update(@PathParam("id") Long id, AccountUpdateRequest request) {
        return toResponse(accountService.update(id, request.getCurrency()));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        accountService.delete(id);
        return Response.noContent().build();
    }

    private AccountResponse toResponse(Account account) {
        AccountResponse response = new AccountResponse();
        response.setId(account.getId());
        response.setUserId(account.getUser().getId());
        response.setBalance(account.getBalance());
        response.setCurrency(account.getCurrency());
        response.setCreatedAt(account.getCreatedAt());
        return response;
    }
}
