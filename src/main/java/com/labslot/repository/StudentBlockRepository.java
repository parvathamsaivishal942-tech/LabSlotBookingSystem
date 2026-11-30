package com.labslot.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.labslot.domain.StudentBlock;

public interface StudentBlockRepository extends JpaRepository<StudentBlock, Long> {

    /**
     * R20: blocks in force right now, newest first. Matches StudentBlock.isActiveAt: a block is in force
     * from the moment it's created, so startsAt isn't compared (MySQL rounds it to whole seconds).
     */
    @Query("""
            select b from StudentBlock b
            where b.student.id = :studentId and b.liftedAt is null
              and (b.endsAt is null or b.endsAt > :now)
            order by b.startsAt desc
            """)
    List<StudentBlock> findActive(@Param("studentId") Long studentId, @Param("now") LocalDateTime now);

    /** Every block a student ever had, newest first, for the admin's student record. */
    List<StudentBlock> findByStudentIdOrderByStartsAtDesc(Long studentId);
}
