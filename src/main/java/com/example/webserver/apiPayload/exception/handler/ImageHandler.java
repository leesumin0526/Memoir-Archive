package com.example.webserver.apiPayload.exception.handler;

import com.example.webserver.apiPayload.code.BaseErrorCode;
import com.example.webserver.apiPayload.exception.GeneralException;

public class ImageHandler extends GeneralException {
    public ImageHandler(BaseErrorCode code) {
        super(code);
    }
}
