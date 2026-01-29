package com.example.webserver.apiPayload.exception.handler;

import com.example.webserver.apiPayload.code.BaseErrorCode;
import com.example.webserver.apiPayload.exception.GeneralException;

public class UserHandler extends GeneralException {
    public UserHandler(BaseErrorCode code) {
        super(code);
    }
}
