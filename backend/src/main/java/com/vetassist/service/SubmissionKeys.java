package com.vetassist.service;

import java.util.UUID;

final class SubmissionKeys {
    private SubmissionKeys() {}
    static void validate(String key) {
        try {
            if(key==null || !UUID.fromString(key).toString().equals(key)) throw new IllegalArgumentException();
        } catch(IllegalArgumentException e) { throw new IllegalArgumentException("Invalid submission key"); }
    }
}
