package com.kuryentech.server;

import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

public class AdminHandler implements Handler<RoutingContext> {

    private final UserRepository userRepo;

    private static final String ADMIN_HTML = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Kuryentech Admin</title>"
            +
            "<style>body{font-family:sans-serif;margin:2em;background:#fff;color:#212529}" +
            "h1{text-align:center;color:#8FD145}.stat{font-size:1.5em;text-align:center;margin:1em 0}" +
            "table{width:100%;border-collapse:collapse;margin-top:1em}" +
            "th,td{border-bottom:1px solid #ddd;padding:8px;text-align:left}" +
            "tr:nth-child(even){background:#f8f9fa}</style></head><body>" +
            "<h1>⚡ Kuryentech Admin</h1>" +
            "<div class='stat'>Total Registered Users: <span id='userCount'>…</span></div>" +
            "<table><thead><tr><th>Full Name</th><th>Email</th><th>Phone</th><th>Registered At</th></tr></thead>" +
            "<tbody id='userTable'></tbody></table>" +
            "<script>async function load(){const r=await fetch('/admin/users');" +
            "const data=await r.json();" +
            "document.getElementById('userCount').textContent=data.length;" +
            "const tbody=document.getElementById('userTable');tbody.innerHTML='';" +
            "data.forEach(u=>{const tr=document.createElement('tr');" +
            "tr.innerHTML='<td>'+u.fullName+'</td><td>'+u.email+'</td><td>'+ (u.phone||'') +'</td><td>'+u.registeredAt+'</td>';"
            +
            "tbody.appendChild(tr);});}" +
            "load();setInterval(load,10_000);</script></body></html>";

    public AdminHandler(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    @Override
    public void handle(RoutingContext ctx) {
        String path = ctx.request().path();
        if ("/admin".equals(path)) {
            ctx.response()
                    .putHeader("Content-Type", "text/html; charset=UTF-8")
                    .end(ADMIN_HTML);
        } else if ("/admin/users".equals(path)) {
            JsonArray arr = new JsonArray();
            for (User u : userRepo.getAll()) {
                arr.add(new JsonObject()
                        .put("fullName", u.getFullName())
                        .put("email", u.getEmail())
                        .put("phone", u.getPhone())
                        .put("registeredAt", u.getRegisteredAt()));
            }
            ctx.response()
                    .putHeader("Content-Type", "application/json")
                    .end(arr.encodePrettily());
        } else {
            ctx.next();
        }
    }
}