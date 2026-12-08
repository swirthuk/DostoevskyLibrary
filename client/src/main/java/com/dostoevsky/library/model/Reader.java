package com.dostoevsky.library.model;

public class Reader {
    private int readerId;
    private String fullName;
    private String phone;
    private String email;
    private String readerType;
    private String studentTicket;
    private String studyForm;
    private String login;
    private String passwordHash;

    public int getReaderId() { return readerId; }
    public void setReaderId(int readerId) { this.readerId = readerId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getReaderType() { return readerType; }
    public void setReaderType(String readerType) { this.readerType = readerType; }
    public String getStudentTicket() { return studentTicket; }
    public void setStudentTicket(String studentTicket) { this.studentTicket = studentTicket; }
    public String getStudyForm() { return studyForm; }
    public void setStudyForm(String studyForm) { this.studyForm = studyForm; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
