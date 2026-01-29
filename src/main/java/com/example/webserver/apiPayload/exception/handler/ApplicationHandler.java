package com.example.webserver.apiPayload.exception.handler;

import com.example.webserver.apiPayload.code.BaseErrorCode;
import com.example.webserver.apiPayload.exception.GeneralException;

public class ApplicationHandler extends GeneralException {
    public ApplicationHandler(BaseErrorCode code) {
        super(code);
    }
}
