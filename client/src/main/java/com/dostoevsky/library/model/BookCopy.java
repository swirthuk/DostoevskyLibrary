package com.dostoevsky.library.model;

/**
 * Физический экземпляр книги. Идентифицируется инвентарным номером,
 * который уникален в пределах библиотеки.
 */
public class BookCopy {

    public static final String AVAILABLE = "Доступен";
    public static final String ISSUED = "Выдан";
    public static final String DAMAGED = "Повреждён";
    public static final String WRITTEN_OFF = "Списан";

    private int copyId;
    private String isbn;
    private String inventoryNumber;
    private String status;

    /** Заполняется при чтении из БД для отображения. */
    private String bookTitle;

    public int getCopyId() { return copyId; }
    public void setCopyId(int copyId) { this.copyId = copyId; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getInventoryNumber() { return inventoryNumber; }
    public void setInventoryNumber(String inventoryNumber) { this.inventoryNumber = inventoryNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    @Override
    public String toString() {
        return inventoryNumber + " — " + (bookTitle != null ? bookTitle : isbn) + " [" + status + "]";
    }
}
