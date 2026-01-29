package com.example.webserver.image.entity;

import com.example.webserver.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class ImageResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    private String filePath; // 저장된 이미지 경로
    @Column(columnDefinition = "TEXT")
    private String subject;
    private String keywords; // JSON String으로 저장

    private LocalDateTime uploadedAt;
}