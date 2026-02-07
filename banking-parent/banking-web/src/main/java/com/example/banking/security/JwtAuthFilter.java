package com.example.banking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;

import javax.annotation.Priority;
import javax.inject.Inject;
import javax.ws.rs.NotAuthorizedException;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.ext.Provider;
import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    @Inject
    private JwtService jwtService;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        String method = requestContext.getMethod();
        if (isOpenEndpoint(path, method)) {
            return;
        }

        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new NotAuthorizedException("Bearer token required");
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        try {
            Jws<Claims> parsed = jwtService.parseToken(token);
            Claims claims = parsed.getBody();
            String subject = claims.getSubject();
            Set<String> roles = extractRoles(claims.get("roles"));
            SecurityContext originalContext = requestContext.getSecurityContext();
            requestContext.setSecurityContext(new SecurityContext() {
                @Override
                public Principal getUserPrincipal() {
                    return () -> subject;
                }

                @Override
                public boolean isUserInRole(String role) {
                    return roles.contains(role);
                }

                @Override
                public boolean isSecure() {
                    return originalContext != null && originalContext.isSecure();
                }

                @Override
                public String getAuthenticationScheme() {
                    return "Bearer";
                }
            });
        } catch (JwtException ex) {
            throw new NotAuthorizedException("Invalid token");
        }
    }

    private boolean isOpenEndpoint(String path, String method) {
        if ("auth/login".equals(path) || "auth/login/".equals(path)) {
            return true;
        }
        return ("users".equals(path) || "users/".equals(path)) && "POST".equalsIgnoreCase(method);
    }

    private Set<String> extractRoles(Object rolesClaim) {
        Set<String> roles = new HashSet<>();
        if (rolesClaim instanceof List) {
            for (Object role : (List<?>) rolesClaim) {
                if (role != null) {
                    roles.add(role.toString());
                }
            }
        } else if (rolesClaim != null) {
            roles.add(rolesClaim.toString());
        }
        return roles;
    }
}
