package com.example.webserver.image.service;

import com.example.webserver.image.entity.ImageResult;
import com.example.webserver.user.entity.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.web.multipart.MultipartFile;

import java.awt.*;
import java.util.List;
import java.util.ArrayList;

import java.io.IOException;
import java.util.Map;

public interface ImageService {
    String analyzeFile(String filename, User user);
    String uploadFile(MultipartFile file) throws IOException;
    ImageResult findLastResult(User user);
    List<String> uploadFiles(MultipartFile[] files) throws IOException;
    String analyzeMultipleFiles(List<String> filenames, User user) throws JsonProcessingException;
    List<Map<String, Object>> getAllKeywordsWithId(User user);
    ImageResult findByIdAndUser(Long id, User user);
}
