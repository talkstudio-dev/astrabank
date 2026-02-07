package com.example.banking.rest;

import com.example.banking.dto.AuthRequest;
import com.example.banking.dto.AuthResponse;
import com.example.banking.model.User;
import com.example.banking.security.JwtService;
import com.example.banking.service.UserService;

import javax.ejb.EJB;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.NotAuthorizedException;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.Collections;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @EJB
    private UserService userService;

    @Inject
    private JwtService jwtService;

    @POST
    @Path("/login")
    public Response login(AuthRequest request) {
        if (request.getEmail() == null || request.getPassword() == null) {
            throw new javax.ws.rs.BadRequestException("Email and password are required");
        }
        User user = userService.findByEmail(request.getEmail());
        if (user == null || !userService.verifyPassword(user, request.getPassword())) {
            throw new NotAuthorizedException("Invalid credentials");
        }

        String token = jwtService.issueToken(
                String.valueOf(user.getId()),
                user.getEmail(),
                Collections.singletonList("banking-user")
        );

        AuthResponse response = new AuthResponse();
        response.setAccessToken(token);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtService.getTtlSeconds());
        return Response.ok(response).build();
    }
}
