package com.tjpd.platform.exception;

import java.io.IOException;

@SuppressWarnings("serial")
public class UserAlreadyLoginException extends IOException {
    public UserAlreadyLoginException(String message) {
        super(message);
    }

}
