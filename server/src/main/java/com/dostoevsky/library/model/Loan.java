package com.dostoevsky.library.model;

/**
 * Выдача экземпляра читателю. Пока книга не возвращена,
 * {@code actualReturnDate} и {@code returnHallId} равны null.
 * Статус записи отдельным полем не хранится: он вычисляется по датам.
 */
public class Loan {
    private int loanId;
    private int readerId;
    private int copyId;
    private int staffId;
    private java.sql.Date issueDate;
    private java.sql.Date plannedReturnDate;
    private java.sql.Date actualReturnDate;
    private int issueHallId;
    private Integer returnHallId;

    /** Заполняются при чтении из БД для отображения. */
    private String readerName;
    private String inventoryNumber;
    private String bookTitle;
    private String issueHallName;
    private String returnHallName;

    public int getLoanId() { return loanId; }
    public void setLoanId(int loanId) { this.loanId = loanId; }
    public int getReaderId() { return readerId; }
    public void setReaderId(int readerId) { this.readerId = readerId; }
    public int getCopyId() { return copyId; }
    public void setCopyId(int copyId) { this.copyId = copyId; }
    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }
    public java.sql.Date getIssueDate() { return issueDate; }
    public void setIssueDate(java.sql.Date issueDate) { this.issueDate = issueDate; }
    public java.sql.Date getPlannedReturnDate() { return plannedReturnDate; }
    public void setPlannedReturnDate(java.sql.Date plannedReturnDate) { this.plannedReturnDate = plannedReturnDate; }
    public java.sql.Date getActualReturnDate() { return actualReturnDate; }
    public void setActualReturnDate(java.sql.Date actualReturnDate) { this.actualReturnDate = actualReturnDate; }
    public int getIssueHallId() { return issueHallId; }
    public void setIssueHallId(int issueHallId) { this.issueHallId = issueHallId; }
    public Integer getReturnHallId() { return returnHallId; }
    public void setReturnHallId(Integer returnHallId) { this.returnHallId = returnHallId; }
    public String getReaderName() { return readerName; }
    public void setReaderName(String readerName) { this.readerName = readerName; }
    public String getInventoryNumber() { return inventoryNumber; }
    public void setInventoryNumber(String inventoryNumber) { this.inventoryNumber = inventoryNumber; }
    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }
    public String getIssueHallName() { return issueHallName; }
    public void setIssueHallName(String issueHallName) { this.issueHallName = issueHallName; }
    public String getReturnHallName() { return returnHallName; }
    public void setReturnHallName(String returnHallName) { this.returnHallName = returnHallName; }

    /** Книга ещё у читателя. */
    public boolean isActive() {
        return actualReturnDate == null;
    }

    /** Просрочена: не возвращена и срок истёк. */
    public boolean isOverdue() {
        return isActive()
                && plannedReturnDate != null
                && plannedReturnDate.toLocalDate().isBefore(java.time.LocalDate.now());
    }
}
