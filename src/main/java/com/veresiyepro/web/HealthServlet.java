package com.veresiyepro.web;

import com.veresiyepro.db.Database;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** FR-11: deploy doğrulaması ve izleme için sağlık kontrolü. */
@WebServlet("/health")
public class HealthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean dbUp = Database.isHealthy(app().dataSource());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", dbUp ? "UP" : "DOWN");
        body.put("database", dbUp ? "UP" : "DOWN");
        body.put("version", app().version());
        body.put("time", OffsetDateTime.now().toString());
        Json.write(resp, dbUp ? 200 : 503, body);
    }
}
