package com.dostoevsky.library.model;

/** Зал библиотеки: место оформления выдачи и возврата. */
public class Hall {
    private int hallId;
    private String name;

    public int getHallId() { return hallId; }
    public void setHallId(int hallId) { this.hallId = hallId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() { return name; }
}
