package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.RecordingFile;
import com.insurance.tmagent.repository.CustomerRepository;
import com.insurance.tmagent.repository.RecordingFileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecordingFileService {

    private final RecordingFileRepository recordingFileRepository;
    private final CustomerRepository customerRepository;

    @Value("${recording.upload-path}")
    private String uploadPath;

    public List<RecordingFile> findByCustomerId(String customerId) {
        return recordingFileRepository.findByCustomerIdOrderByRecordedAtDesc(customerId);
    }

    public RecordingFile findById(Long id) {
        return recordingFileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("녹취파일을 찾을 수 없습니다. ID: " + id));
    }

    @Transactional
    public RecordingFile uploadFile(String customerId, MultipartFile file) throws IOException {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("고객을 찾을 수 없습니다. ID: " + customerId));

        // 저장 경로 생성
        Path uploadDir = Paths.get(uploadPath);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // 파일명 생성 (UUID + 원본 확장자)
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null ? 
                originalFilename.substring(originalFilename.lastIndexOf(".")) : ".wav";
        String savedFileName = UUID.randomUUID().toString() + extension;
        Path filePath = uploadDir.resolve(savedFileName);

        // 파일 저장
        Files.copy(file.getInputStream(), filePath);

        // 엔티티 생성 및 저장
        RecordingFile recordingFile = RecordingFile.builder()
                .customer(customer)
                .fileName(originalFilename)
                .filePath(filePath.toString())
                .fileSize(file.getSize())
                .fileType(extension.replace(".", ""))
                .recordedAt(LocalDateTime.now())
                .status(RecordingFile.ProcessingStatus.PENDING)
                .build();

        return recordingFileRepository.save(recordingFile);
    }

    @Transactional
    public void updateStatus(Long id, RecordingFile.ProcessingStatus status) {
        RecordingFile recordingFile = findById(id);
        recordingFile.setStatus(status);
    }

    @Transactional
    public void delete(Long id) {
        RecordingFile recordingFile = findById(id);
        // 파일 삭제
        try {
            Files.deleteIfExists(Paths.get(recordingFile.getFilePath()));
        } catch (IOException e) {
            // 로깅만 하고 진행
        }
        recordingFileRepository.delete(recordingFile);
    }
}