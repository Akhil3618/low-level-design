package com.akhil.lld.expense.model;

/**
 * A person who can pay for or share an expense.
 */
public record User(String id, String name) {

    public User {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
