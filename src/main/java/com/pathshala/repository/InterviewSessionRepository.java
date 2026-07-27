package com.pathshala.repository;

import com.pathshala.entity.InterviewSession;
import com.pathshala.enums.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {
    List<InterviewSession> findByUserId(Long userId);
    List<InterviewSession> findByUserIdAndStatus(Long userId, InterviewStatus status);
}
