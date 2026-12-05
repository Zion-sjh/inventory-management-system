package com.course.inventory.exception;

public class ApiProblem extends RuntimeException {

    private final int status;
    private final String error;

    public ApiProblem(int status, String error, String message) {
        super(message);
        this.status = status;
        this.error = error;
    }

    public int status() {
        return status;
    }

    public String error() {
        return error;
    }

    public static ApiProblem invalid(String message) {
        return new ApiProblem(400, "VALIDATION_ERROR", message);
    }

    public static ApiProblem missing(String message) {
        return new ApiProblem(404, "NOT_FOUND", message);
    }

    public static ApiProblem conflict(String error, String message) {
        return new ApiProblem(409, error, message);
    }

    public static <T> T found(T row, String message) {
        if (row == null) throw missing(message);
        return row;
    }
}
