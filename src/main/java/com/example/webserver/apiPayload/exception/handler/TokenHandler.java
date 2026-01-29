package com.example.webserver.apiPayload.exception.handler;

import com.example.webserver.apiPayload.code.BaseErrorCode;
import com.example.webserver.apiPayload.exception.GeneralException;

public class TokenHandler extends GeneralException {
    public TokenHandler(BaseErrorCode code) {
        super(code);
    }
}
