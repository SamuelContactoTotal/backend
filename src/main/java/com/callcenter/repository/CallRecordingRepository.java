package com.callcenter.repository;

import com.callcenter.model.CallRecording;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CallRecordingRepository extends JpaRepository<CallRecording, Long> {

    Optional<CallRecording> findByCallId(Long callId);

    List<CallRecording> findByFormat(String format);

    @Query("SELECT cr FROM CallRecording cr WHERE cr.createdAt >= :startDate AND cr.createdAt <= :endDate")
    List<CallRecording> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT SUM(cr.fileSize) FROM CallRecording cr")
    Long getTotalStorageUsed();

    @Query("SELECT COUNT(cr) FROM CallRecording cr WHERE cr.createdAt >= :today")
    long countRecordingsToday(@Param("today") LocalDateTime today);
}
