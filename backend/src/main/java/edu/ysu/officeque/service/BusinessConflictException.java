package edu.ysu.officeque.service;

/** A request that is well-formed but conflicts with current state (HTTP 409). */
public class BusinessConflictException extends RuntimeException {
    public BusinessConflictException(String message) { super(message); }
}
