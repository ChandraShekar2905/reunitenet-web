package com.reunitenet.service;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String username) { super("No user named " + username + "."); }
}
