package com.example.webserver.image.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ImageResultResponse {
    private String subject;
    private List<String> keywords;
}
