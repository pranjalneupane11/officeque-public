package edu.ysu.officeque.service;

public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException(String message) { super(message); }
}
