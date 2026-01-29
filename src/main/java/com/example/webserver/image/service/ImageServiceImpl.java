package com.example.webserver.image.service;

import com.example.webserver.image.entity.ImageResult;
import com.example.webserver.image.repository.ImageResultRepository;
import com.example.webserver.user.entity.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.ArrayList;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageServiceImpl implements ImageService {

    private static final String UPLOAD_DIR = "uploads/";

    private final ImageResultRepository imageResultRepository;
    private final RestTemplate restTemplate;

    @Override
    public String uploadFile(MultipartFile file) throws IOException {
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path path = Paths.get(UPLOAD_DIR, filename);
        Files.createDirectories(path.getParent());
        Files.write(path, file.getBytes());
        log.info("✅ 파일 저장 완료: {}", path);
        return filename;
    }

    @SneakyThrows
    @Override
    public String analyzeFile(String filename, User user){
        Path path = Paths.get(UPLOAD_DIR, filename);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("파일이 존재하지 않습니다: " + filename);
        }

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("image", new FileSystemResource(path));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                "http://localhost:5001/analyze",
                requestEntity,
                String.class
        );

        if (response.getStatusCode() != HttpStatus.OK) {
            throw new RuntimeException("AI 서버 분석 실패: " + response.getBody());
        }

        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(response.getBody());
        String text = node.get("text").asText();
        String keywords = node.get("keywords").toString();

        ImageResult result = ImageResult.builder()
                .user(user)
                .filePath(path.toString())
                .subject(text)
                .keywords(keywords)
                .uploadedAt(LocalDateTime.now())
                .build();

        imageResultRepository.save(result);
        log.info("✅ DB 저장 완료");

        return response.getBody();
    }

    @Override
    public ImageResult findLastResult(User user) {
        return imageResultRepository.findTopByUserOrderByUploadedAtDesc(user)
                .orElseThrow(() -> new RuntimeException("최근 결과가 없습니다."));
    }

    @Override
    public List<String> uploadFiles(MultipartFile[] files) throws IOException {
        List<String> filenames = new ArrayList<>();
        for (MultipartFile file : files) {
            String filename = uploadFile(file); // 기존 단일 업로드 재사용
            filenames.add(filename);
        }
        return filenames;
    }

    @Override
    public String analyzeMultipleFiles(List<String> filenames, User user) {
        try {
            List<String> allTexts = new ArrayList<>();
            List<String> allKeywords = new ArrayList<>();
            ObjectMapper mapper = new ObjectMapper();

            for (String filename : filenames) {
                Path path = Paths.get(UPLOAD_DIR, filename);
                if (!Files.exists(path)) {
                    throw new IllegalArgumentException("파일이 존재하지 않습니다: " + filename);
                }

                MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
                body.add("image", new FileSystemResource(path));

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.MULTIPART_FORM_DATA);

                HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

                ResponseEntity<String> response = restTemplate.postForEntity(
                        "http://localhost:5001/analyze",
                        requestEntity,
                        String.class
                );

                if (response.getStatusCode() != HttpStatus.OK) {
                    throw new RuntimeException("AI 서버 분석 실패: " + response.getBody());
                }

                JsonNode node = mapper.readTree(response.getBody());
                String text = node.get("text").asText();
                JsonNode keywordsNode = node.get("keywords");

                allTexts.add(text);

                for (JsonNode keyword : keywordsNode) {
                    allKeywords.add(keyword.asText());
                }
            }

            // 중복 제거 + 빈도수 카운트 (간단 정리)
            Map<String, Long> keywordCounts = allKeywords.stream()
                    .collect(Collectors.groupingBy(k -> k, Collectors.counting()));

            List<String> topKeywords = keywordCounts.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(5)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            String combinedText = String.join(" ", allTexts);

            // DB 저장
            ImageResult result = ImageResult.builder()
                    .user(user)
                    .filePath("MULTIPLE_FILES")
                    .subject(combinedText)
                    .keywords(mapper.writeValueAsString(topKeywords))
                    .uploadedAt(LocalDateTime.now())
                    .build();

            imageResultRepository.save(result);
            log.info("✅ 다중 DB 저장 완료");

            // 클라이언트 응답용
            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put("text", combinedText);
            responseMap.put("keywords", topKeywords);

            return mapper.writeValueAsString(responseMap);

        } catch (IOException e) {
            throw new RuntimeException("다중 분석 중 오류 발생: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> getAllKeywordsWithId(User user) {
        List<ImageResult> results = imageResultRepository.findAllByUserOrderByUploadedAtDesc(user);
        ObjectMapper mapper = new ObjectMapper();
        List<Map<String, Object>> resultList = new ArrayList<>();

        for (ImageResult result : results) {
            try {
                List<String> keywords = mapper.readValue(result.getKeywords(), new TypeReference<List<String>>() {});
                for (String keyword : keywords) {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("id", result.getId());
                    entry.put("keyword", keyword);
                    resultList.add(entry);
                }
            } catch (Exception e) {
                log.warn("키워드 파싱 실패 (ID: {}): {}", result.getId(), e.getMessage());
            }
        }

        return resultList;
    }

    @Override
    public ImageResult findByIdAndUser(Long id, User user) {
        return imageResultRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new RuntimeException("해당 ID의 결과를 찾을 수 없습니다."));
    }
}