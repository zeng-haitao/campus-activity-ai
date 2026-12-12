package com.example.campus.exception;

/**
 * 方案重复异常。
 */
public class DuplicatePlanException extends RuntimeException {

    public DuplicatePlanException(String message) {
        super(message);
    }
}
