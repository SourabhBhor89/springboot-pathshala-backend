package com.pathshala.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "interview_answers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewAnswer extends BaseEntity {

    @Column(name = "interview_question_id", nullable = false, unique = true)
    private Long interviewQuestionId;

    @Column(columnDefinition = "TEXT")
    private String transcript;

    @Column
    private Double score;

    @Column(columnDefinition = "TEXT")
    private String feedback;
}
