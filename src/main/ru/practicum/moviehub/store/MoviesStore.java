package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;
import java.util.*;

public class MoviesStore {
    private final Map<Long, Movie> movies = new HashMap<>();
    private long nextId = 1L;

    public List<Movie> getAllMovies() {
        return new ArrayList<>(movies.values());
    }

    public Movie addMovie(String title, int year) {
        Movie movie = new Movie(nextId++, title, year);
        movies.put(movie.getId(), movie);
        return movie;
    }

    public Movie getMovie(long id) {
        return movies.get(id);
    }

    public boolean deleteMovie(long id) {
        return movies.remove(id) != null;
    }
}
