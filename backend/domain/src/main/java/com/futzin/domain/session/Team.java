package com.futzin.domain.session;

public enum Team {
    RED,
    BLUE;

    public Team opponent() {
        return this == RED ? BLUE : RED;
    }
}
