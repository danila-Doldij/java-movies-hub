package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.practicum.moviehub.api.ErrorResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public abstract class BaseHttpHandler implements HttpHandler {
    protected final Gson gson = new Gson();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        handleRequest(exchange);
    }

    protected abstract void handleRequest(HttpExchange exchange) throws IOException;

    protected void sendJsonResponse(HttpExchange exchange, Object body, int statusCode) throws IOException {
        String json = gson.toJson(body);
        byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (var os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    protected void sendErrorResponse(HttpExchange exchange, String errorMessage, int statusCode,
                                     List<String> details) throws IOException {
        ErrorResponse error = new ErrorResponse(errorMessage, details);
        sendJsonResponse(exchange, error, statusCode);
    }

    protected void sendErrorResponse(HttpExchange exchange, String errorMessage, int statusCode) throws IOException {
        ErrorResponse error = new ErrorResponse(errorMessage);
        sendJsonResponse(exchange, error, statusCode);
    }
}
