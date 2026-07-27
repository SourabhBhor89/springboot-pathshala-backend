package com.pathshala.repository;

import com.pathshala.entity.InterviewAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, Long> {
    Optional<InterviewAnswer> findByInterviewQuestionId(Long questionId);
    List<InterviewAnswer> findByInterviewQuestionIdIn(List<Long> questionIds);
}
