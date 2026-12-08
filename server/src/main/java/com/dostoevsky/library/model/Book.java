package com.dostoevsky.library.model;

/**
 * Библиографическая запись. Первичный ключ — ISBN (13 символов).
 * Поля {@code authorName} и {@code availableCopies} заполняются при чтении
 * из БД (JOIN/подзапрос) и нужны только для отображения в интерфейсе.
 */
public class Book {
    private String isbn;
    private String title;
    private int year;
    private String publisher;
    private String series;
    private String language;
    private String genre;
    private String classification;
    private int authorId;

    private String authorName;
    private int availableCopies;

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public String getSeries() { return series; }
    public void setSeries(String series) { this.series = series; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }
    public int getAuthorId() { return authorId; }
    public void setAuthorId(int authorId) { this.authorId = authorId; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    /** Удобное представление для выпадающих списков. */
    @Override
    public String toString() {
        return title + " (" + isbn + ")";
    }
}
