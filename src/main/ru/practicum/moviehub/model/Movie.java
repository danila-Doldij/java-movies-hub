package ru.practicum.moviehub.model;

public class Movie {
    private final long id;
    private final String title;
    private final int year;

    public Movie(long id, String title, int year) {
        this.id = id;
        this.title = title;
        this.year = year;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getYear() {
        return year;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Movie movie = (Movie) o;
        return id == movie.id &&
                title.equals(movie.title) &&
                year == movie.year;
    }

    @Override
    public int hashCode() {
        long result = id;
        result = 31 * result + title.hashCode();
        result = 31 * result + year;
        return Long.hashCode(result);
    }

    @Override
    public String toString() {
        return "{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", year=" + year +
                "}";
    }
}
