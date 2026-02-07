package com.example.banking.rest;

import com.example.banking.dto.UserRequest;
import com.example.banking.dto.UserResponse;
import com.example.banking.model.User;
import com.example.banking.service.UserService;

import javax.ejb.EJB;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.stream.Collectors;

@Path("/users")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    @EJB
    private UserService userService;

    @POST
    public Response create(UserRequest request) {
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new javax.ws.rs.BadRequestException("Password is required");
        }
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        User created = userService.create(user, request.getPassword());
        return Response.status(Response.Status.CREATED).entity(toResponse(created)).build();
    }

    @GET
    @Path("/{id}")
    public UserResponse find(@PathParam("id") Long id) {
        return toResponse(userService.find(id));
    }

    @GET
    public List<UserResponse> list() {
        return userService.list().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PUT
    @Path("/{id}")
    public UserResponse update(@PathParam("id") Long id, UserRequest request) {
        User updated = new User();
        updated.setName(request.getName());
        updated.setEmail(request.getEmail());
        return toResponse(userService.update(id, updated, request.getPassword()));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        userService.delete(id);
        return Response.noContent().build();
    }

    private UserResponse toResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }
}
