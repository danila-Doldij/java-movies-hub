package ru.practicum.moviehub.http;

import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;
import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {
    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .GET()
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(200, resp.statusCode(), "GET /movies должен вернуть 200");

            String contentType = resp.headers().firstValue("Content-Type").orElse("");
            assertEquals("application/json; charset=UTF-8", contentType,
                    "Content-Type должен содержать формат данных и кодировку");

            String body = resp.body().trim();
            assertTrue(body.startsWith("[") && body.endsWith("]"),
                    "Ожидается JSON‑массив");
            assertEquals("[]", body, "При пустом хранилище должен вернуться пустой массив");

        } finally {
            server.stop();
        }
    }

    @Test
    void postMovies_withValidData_addsMovie() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson = "{\"title\":\"Матрица\",\"year\":1999}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(201, resp.statusCode(), "POST /movies должен вернуть 201 Created");

            Gson gson = new Gson();
            Movie addedMovie = gson.fromJson(resp.body(), Movie.class);
            assertNotNull(addedMovie.getId());
            assertEquals("Матрица", addedMovie.getTitle());
            assertEquals(1999, addedMovie.getYear());

            Movie storedMovie = store.getMovie(addedMovie.getId());
            assertNotNull(storedMovie);
            assertEquals(addedMovie, storedMovie);

        } finally {
            server.stop();
        }
    }

    @Test
    void postMovies_withEmptyTitle_returnsValidationError() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson = "{\"title\":\"\",\"year\":2000}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(422, resp.statusCode(), "Должен вернуться 422 при пустом названии");

            Gson gson = new Gson();
            ErrorResponse error = gson.fromJson(resp.body(), ErrorResponse.class);

            assertNotNull(error.getError());
            assertTrue(error.getDetails().contains("название не должно быть пустым"));

        } finally {
            server.stop();
        }
    }

    @Test
    void postMovies_withTooLongTitle_returnsValidationError() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String longTitle = "A".repeat(101);
            String movieJson = String.format("{\"title\":\"%s\",\"year\":2000}", longTitle);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(422, resp.statusCode(), "Должен вернуться 422 при слишком длинном названии");

            Gson gson = new Gson();
            ErrorResponse error = gson.fromJson(resp.body(), ErrorResponse.class);

            assertNotNull(error.getError());
            assertTrue(error.getDetails().contains("длина названия не должна превышать 100 символов"));

        } finally {
            server.stop();
        }
    }

    @Test
    void postMovies_withInvalidYear_returnsValidationError() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson1 = "{\"title\":\"Фильм\",\"year\":1800}";

            HttpRequest req1 = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson1))
                    .build();

            HttpResponse<String> resp1 = client.send(req1,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(422, resp1.statusCode(), "Должен вернуться 422 при годе < 1888");

            Gson gson = new Gson();
            ErrorResponse error1 = gson.fromJson(resp1.body(), ErrorResponse.class);

            assertNotNull(error1.getError());

            assertTrue(error1.getDetails().get(0).startsWith("год должен быть между 1888 и "),
                    "Ошибка должна содержать сообщение о диапазоне года");

            int currentYear = LocalDate.now().getYear();
            String movieJson2 = String.format("{\"title\":\"Фильм\",\"year\":%d}", currentYear + 2);

            HttpRequest req2 = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson2))
                    .build();

            HttpResponse<String> resp2 = client.send(req2,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(422, resp2.statusCode(), "Должен вернуться 422 при годе > текущего + 1");

            ErrorResponse error2 = gson.fromJson(resp2.body(), ErrorResponse.class);

            assertTrue(error2.getDetails().get(0).startsWith("год должен быть между 1888 и "),
                    "Ошибка должна содержать сообщение о диапазоне года");

        } finally {
            server.stop();
        }
    }

    @Test
    void getMovieById_whenFound_returnsMovie() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson = "{\"title\":\"Матрица\",\"year\":1999}";
            HttpRequest postReq = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();
            client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            long id = 1L;
            HttpRequest getReq = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies/1"))
                    .GET()
                    .build();

            HttpResponse<String> resp = client.send(getReq,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(200, resp.statusCode(), "GET /movies/{id} должен вернуть 200");

            Gson gson = new Gson();
            Movie movie = gson.fromJson(resp.body(), Movie.class);
            assertEquals("Матрица", movie.getTitle());
            assertEquals(1999, movie.getYear());

        } finally {
            server.stop();
        }
    }

    @Test
    void deleteMovie_whenFound_returns204() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson = "{\"title\":\"Матрица\",\"year\":1999}";
            HttpRequest postReq = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();
            client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            HttpRequest deleteReq = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies/1"))
                    .DELETE()
                    .build();

            HttpResponse<Void> resp = client.send(deleteReq,
                    HttpResponse.BodyHandlers.discarding());

            assertEquals(204, resp.statusCode(), "DELETE /movies/{id} должен вернуть 204");

        } finally {
            server.stop();
        }
    }

    @Test
    void getMoviesByYear_whenYearSpecified_returnsFilteredList() throws Exception {
        MoviesStore store = new MoviesStore();
        store.addMovie("Матрица", 1999);
        store.addMovie("Интерстеллар", 2014);
        store.addMovie("Начало", 2010);

        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies?year=1999"))
                    .GET()
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(200, resp.statusCode(), "Должен вернуться 200 при корректном year");

            Gson gson = new Gson();
            List<Movie> movies = gson.fromJson(resp.body(), new TypeToken<List<Movie>>(){}.getType());
            assertEquals(1, movies.size());
            assertEquals("Матрица", movies.get(0).getTitle());
            assertEquals(1999, movies.get(0).getYear());

        } finally {
            server.stop();
        }
    }

    @Test
    void postMovies_withWrongContentType_returns415() throws Exception {
        MoviesStore store = new MoviesStore();
        MoviesServer server = new MoviesServer(store, 8080);
        server.start();

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            String movieJson = "{\"title\":\"Матрица\",\"year\":1999}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/movies"))
                    .header("Content-Type", "text/plain")
                    .POST(HttpRequest.BodyPublishers.ofString(movieJson))
                    .build();

            HttpResponse<String> resp = client.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            assertEquals(415, resp.statusCode(), "Должен вернуться 415 при неверном Content-Type");

        } finally {
            server.stop();
        }
    }
}
