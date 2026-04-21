package com.example.MehdiDemoApplication.Exceptions;

public class InvalidJwtTokenException extends RuntimeException{

    public InvalidJwtTokenException(String message){
        super(message);
    }
}
