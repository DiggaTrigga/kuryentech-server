package com.kuryentech.server;

import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;

public class AuthHandler implements Handler<RoutingContext> {
    private final JwtHelper jwtHelper;

    public AuthHandler(JwtHelper jwtHelper) {
        this.jwtHelper = jwtHelper;
    }

    @Override
    public void handle(RoutingContext ctx) {
        String authHeader = ctx.request().getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            ctx.response().setStatusCode(401).end("Missing or invalid token");
            return;
        }
        String token = authHeader.substring(7);
        try {
            String email = jwtHelper.extractEmail(token);
            ctx.put("userEmail", email);
            ctx.next();
        } catch (Exception e) {
            ctx.response().setStatusCode(401).end("Invalid token");
        }
    }
}