package com.example.webserver.image.repository;

import com.example.webserver.image.entity.ImageResult;
import com.example.webserver.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImageResultRepository extends JpaRepository<ImageResult, Long> {
    Optional<ImageResult> findTopByUserOrderByUploadedAtDesc(User user);
    List<ImageResult> findAllByUserOrderByUploadedAtDesc(User user);
    Optional<ImageResult> findByIdAndUser(Long id, User user);
}
