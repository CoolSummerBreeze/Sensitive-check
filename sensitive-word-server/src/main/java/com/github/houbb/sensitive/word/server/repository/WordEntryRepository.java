package com.github.houbb.sensitive.word.server.repository;

import com.github.houbb.sensitive.word.server.common.ListType;
import com.github.houbb.sensitive.word.server.domain.WordEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WordEntryRepository extends JpaRepository<WordEntry, Long> {

    Optional<WordEntry> findByTenantIdAndListTypeAndNormalizedWord(String tenantId, ListType listType, String normalizedWord);

    List<WordEntry> findByTenantIdAndListType(String tenantId, ListType listType);

    List<WordEntry> findByTenantIdAndListTypeAndEnabledOrderByUpdatedAtDesc(String tenantId, ListType listType, boolean enabled);

    @Query("select e from WordEntry e " +
            "where e.tenantId = :tenantId " +
            "and (:listType is null or e.listType = :listType) " +
            "and (:enabled is null or e.enabled = :enabled) " +
            "and (:keyword is null or (lower(e.word) like lower(concat('%', :keyword, '%')) " +
            "or lower(e.category) like lower(concat('%', :keyword, '%')) " +
            "or lower(e.tags) like lower(concat('%', :keyword, '%')))) " +
            "order by e.updatedAt desc")
    Page<WordEntry> search(
            @Param("tenantId") String tenantId,
            @Param("listType") ListType listType,
            @Param("enabled") Boolean enabled,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Modifying
    @Query(value = "insert ignore into word_entry " +
            "(tenant_id, word, normalized_word, list_type, category, reason, enabled, created_by, updated_by, created_at, updated_at) " +
            "values (:tenantId, :word, :normalizedWord, 'DENY', :category, :reason, true, :actorId, :actorId, now(), now())",
            nativeQuery = true)
    int insertIgnoreSystemDenyWord(
            @Param("tenantId") String tenantId,
            @Param("word") String word,
            @Param("normalizedWord") String normalizedWord,
            @Param("category") String category,
            @Param("reason") String reason,
            @Param("actorId") Long actorId
    );
}
