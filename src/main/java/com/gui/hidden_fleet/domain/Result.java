package com.gui.hidden_fleet.domain;

public sealed interface Result<T> permits Result.Ok, Result.Err {

    record Ok<T>(T value) implements Result<T> {}

    record Err<T>(String reason) implements Result<T> {}

    static <T> Result<T> ok(T value) {
        return new Ok<>(value);
    }

    static <T> Result<T> err(String reason) {
        return new Err<>(reason);
    }

    default boolean isOk() {
        return this instanceof Ok<T>;
    }

    default T orElseThrow() {
        if (this instanceof Ok<T> ok) {
            return ok.value();
        }
        throw new IllegalStateException(((Err<T>) this).reason());
    }
}
