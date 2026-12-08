package com.dostoevsky.library.model;

/**
 * Сотрудник библиотеки. Телефон и почта в модели не нужны:
 * схема ТЗ хранит только ФИО, должность и учётные данные.
 */
public class LibraryStaff {
    private int staffId;
    private String fullName;
    private String position;
    private String login;
    private String passwordHash;

    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    @Override
    public String toString() { return fullName; }
}
