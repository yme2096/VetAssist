package com.vetassist.service;

public class GuestCaseRateLimitException extends RuntimeException {
    public GuestCaseRateLimitException() { super("Too many guest health checks. Try again in about an hour."); }
}
