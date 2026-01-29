package com.example.webserver.image.controller;

import com.example.webserver.auth.service.AuthService;
import com.example.webserver.image.dto.ImageResultResponse;
import com.example.webserver.image.entity.ImageResult;
import com.example.webserver.image.service.ImageService;
import com.example.webserver.user.entity.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.core.type.TypeReference;
import java.io.IOException;
import java.util.Map;


@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "JwtAuth")
@CrossOrigin(origins = "http://localhost:8080")
@RequestMapping("/api/images")
public class ImageController {

    private final ImageService imageService;
    private final AuthService authService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        return imageService.uploadFile(file);
    }


    @PostMapping("/analyze")
    public String analyzeImage(@RequestParam("filename") String filename) {
        User user = authService.getCurrentUser();
        return imageService.analyzeFile(filename, user);
    }

    @GetMapping("/last-result")
    public ImageResultResponse getLastResult() {
        User user = authService.getCurrentUser();
        ImageResult last = imageService.findLastResult(user);

        ObjectMapper mapper = new ObjectMapper();
        List<String> keywordsList;
        try {
            keywordsList = mapper.readValue(last.getKeywords(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            throw new RuntimeException("키워드 파싱 실패: " + e.getMessage());
        }

        return new ImageResultResponse(last.getSubject(), keywordsList);
    }

    @PostMapping("/upload-multiple")
    public List<String> uploadMultipleImages(@RequestParam("files") MultipartFile[] files) throws IOException {
        return imageService.uploadFiles(files);
    }

    @PostMapping("/analyze-multiple")
    public String analyzeMultipleImages(@RequestBody List<String> filenames) throws JsonProcessingException {
        User user = authService.getCurrentUser();
        return imageService.analyzeMultipleFiles(filenames, user);
    }

    @GetMapping("/all-keywords")
    public List<Map<String, Object>> getAllKeywordsWithId() {
        User user = authService.getCurrentUser();
        return imageService.getAllKeywordsWithId(user);
    }

    @GetMapping("/detail/{id}")
    public ImageResultResponse getImageDetail(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        ImageResult result = imageService.findByIdAndUser(id, user);

        ObjectMapper mapper = new ObjectMapper();
        List<String> keywordsList;
        try {
            keywordsList = mapper.readValue(result.getKeywords(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            throw new RuntimeException("키워드 파싱 실패: " + e.getMessage());
        }

        return new ImageResultResponse(result.getSubject(), keywordsList);
    }

}
