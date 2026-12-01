package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MoviesCrudHandler extends BaseHttpHandler {
    private final MoviesStore store;

    public MoviesCrudHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getQuery();

        if (path.startsWith("/movies/") && path.length() > "/movies/".length()) {
            if ("GET".equalsIgnoreCase(method)) {
                handleGetById(exchange);
                return;
            } else if ("DELETE".equalsIgnoreCase(method)) {
                handleDelete(exchange);
                return;
            } else {
                sendErrorResponse(exchange, "Метод не поддерживается для этого пути", 405);
                return;
            }
        }

        if ("GET".equalsIgnoreCase(method) && query != null && query.startsWith("year=")) {
            handleFilterByYear(exchange);
            return;
        }

        if ("GET".equalsIgnoreCase(method)) {
            handleGet(exchange);
        } else if ("POST".equalsIgnoreCase(method)) {
            handlePost(exchange);
        } else {
            sendErrorResponse(exchange, "Метод не поддерживается", 405);
        }
    }

    private void handleGet(HttpExchange exchange) throws IOException {
        List<Movie> movies = store.getAllMovies();
        sendJsonResponse(exchange, movies, 200);
    }

    private void handlePost(HttpExchange exchange) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !"application/json".equals(contentType)) {
            sendErrorResponse(exchange, "Unsupported Media Type", 415);
            return;
        }

        byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
        String body = new String(bodyBytes, StandardCharsets.UTF_8);

        if (body == null || body.trim().isEmpty()) {
            sendErrorResponse(exchange, "Тело запроса не может быть пустым", 400);
            return;
        }

        Movie movie;
        try {
            movie = gson.fromJson(body, Movie.class);
        } catch (Exception e) {
            sendErrorResponse(exchange, "Некорректный JSON", 400);
            return;
        }

        List<String> errors = new ArrayList<>();

        if (movie.getTitle() == null || movie.getTitle().trim().isEmpty()) {
            errors.add("название не должно быть пустым");
        } else if (movie.getTitle().length() > 100) {
            errors.add("длина названия не должна превышать 100 символов");
        }

        int currentYear = LocalDate.now().getYear();
        if (movie.getYear() < 1888 || movie.getYear() > currentYear + 1) {
            errors.add(String.format("год должен быть между 1888 и %d", currentYear + 1));
        }

        if (!errors.isEmpty()) {
            sendErrorResponse(exchange, "Ошибка валидации", 422, errors);
            return;
        }

        Movie savedMovie = store.addMovie(movie.getTitle(), movie.getYear());
        sendJsonResponse(exchange, savedMovie, 201);
    }

    private void handleGetById(HttpExchange exchange) throws IOException {
        String idStr = extractIdFromPath(exchange.getRequestURI().getPath());
        if (idStr == null) {
            sendErrorResponse(exchange, "Некорректный ID", 400);
            return;
        }

        long id = Long.parseLong(idStr);
        Movie movie = store.getMovie(id);

        if (movie == null) {
            sendErrorResponse(exchange, "Фильм не найден", 404);
            return;
        }

        sendJsonResponse(exchange, movie, 200);
    }

    private String extractIdFromPath(String path) {
        if (!path.startsWith("/movies/")) {
            return null;
        }
        String idPart = path.substring("/movies/".length());

        if (idPart.isEmpty()) {
            return null;
        }

        try {
            Long.parseLong(idPart);
            return idPart;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        String idStr = extractIdFromPath(exchange.getRequestURI().getPath());

        if (idStr == null) {
            sendErrorResponse(exchange, "Некорректный ID", 400);
            return;
        }

        long id = Long.parseLong(idStr);
        boolean deleted = store.deleteMovie(id);

        if (!deleted) {
            sendErrorResponse(exchange, "Фильм не найден", 404);
            return;
        }

        exchange.getResponseHeaders().clear();
        exchange.sendResponseHeaders(204, -1);
    }

    private void handleFilterByYear(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();

        if (query == null || !query.startsWith("year=")) {
            sendErrorResponse(exchange, "Некорректный параметр запроса — 'year'", 400);
            return;
        }

        String yearStr = query.substring("year=".length());

        if (!yearStr.matches("\\d+")) {
            sendErrorResponse(exchange, "Значение параметра 'year' должно быть целым числом", 400);
            return;
        }

        try {
            int year = Integer.parseInt(yearStr);
            List<Movie> filteredMovies = store.getAllMovies().stream()
                    .filter(movie -> movie.getYear() == year)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
            sendJsonResponse(exchange, filteredMovies, 200);
        } catch (NumberFormatException e) {
            sendErrorResponse(exchange, "Некорректное значение параметра 'year'", 400);
        }
    }
}
