package com.github.houbb.sensitive.word.server.repository;

import com.github.houbb.sensitive.word.server.domain.DetectRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetectRecordRepository extends JpaRepository<DetectRecord, Long> {
}
