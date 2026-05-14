package com.kuryentech.server;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.Json;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.ext.web.handler.CorsHandler;

public class MainVerticle extends AbstractVerticle {

    private UserRepository userRepo;
    private JwtHelper jwtHelper;

    @Override
    public void start() {
        userRepo = new UserRepository();
        jwtHelper = new JwtHelper();

        Router router = Router.router(vertx);

        // CORS
        router.route().handler(
                CorsHandler.create()
                        .addOrigin("*")
                        .allowedMethod(HttpMethod.GET)
                        .allowedMethod(HttpMethod.POST)
                        .allowedMethod(HttpMethod.PUT)
                        .allowedMethod(HttpMethod.DELETE)
                        .allowedMethod(HttpMethod.OPTIONS)
                        .allowedHeader("Content-Type")
                        .allowedHeader("Authorization"));

        router.route().handler(BodyHandler.create());

        // ── Signup ─────────────────────────────────────────
        router.post("/signup").handler(ctx -> {
            User newUser = Json.decodeValue(ctx.body().buffer(), User.class);
            if (userRepo.findByEmail(newUser.getEmail()) != null) {
                ctx.response().setStatusCode(409).end("Email already registered");
                return;
            }
            userRepo.save(newUser);
            String token = jwtHelper.generateToken(newUser.getEmail());
            ctx.response()
                    .putHeader("Content-Type", "application/json")
                    .end(newUser.toJsonResponse(token));
        });

        // ── Login ───────────────────────────────────────────
        router.post("/login").handler(ctx -> {
            User loginRequest = Json.decodeValue(ctx.body().buffer(), User.class);
            User found = userRepo.findByEmail(loginRequest.getEmail());
            if (found == null || !found.getPassword().equals(loginRequest.getPassword())) {
                ctx.response().setStatusCode(401).end("Invalid email or password");
                return;
            }
            String token = jwtHelper.generateToken(found.getEmail());
            ctx.response()
                    .putHeader("Content-Type", "application/json")
                    .end(found.toJsonResponse(token));
        });

        // ── Admin panel (public) ───────────────────────────
        AdminHandler adminHandler = new AdminHandler(userRepo);
        router.get("/admin").handler(adminHandler);
        router.get("/admin/users").handler(adminHandler);

        // ── Start server ─────────────────────────────────────
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        vertx.createHttpServer()
                .requestHandler(router)
                .listen(port, "0.0.0.0", http -> {
                    if (http.succeeded()) {
                        System.out.println("✅ Kuryentech server started on port " + port);
                    } else {
                        http.cause().printStackTrace();
                    }
                });
    }

    public static void main(String[] args) {
        Vertx.vertx().deployVerticle(new MainVerticle());
    }
}