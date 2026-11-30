package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpServer;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.InetSocketAddress;

public class MoviesServer {
    private final HttpServer server;
    private final MoviesStore store;

    public MoviesServer(MoviesStore store, int port) {
        this.store = store;
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            setupHandlers();
        } catch (IOException e) {
            throw new RuntimeException("Не удалось создать HTTP‑сервер", e);
        }
    }

    private void setupHandlers() {
        server.createContext("/movies", new MoviesCrudHandler(store));

    }

    public void start() {
        server.start();
        System.out.println("Сервер запущен на порту 8080");
    }

    public void stop() {
        server.stop(0);
        System.out.println("Сервер остановлен");
    }
}
