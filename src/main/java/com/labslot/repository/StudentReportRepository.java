package com.labslot.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.labslot.domain.ReportStatus;
import com.labslot.domain.StudentReport;

public interface StudentReportRepository extends JpaRepository<StudentReport, Long> {



    /** One report per booking (enforced by a unique key too). */
    boolean existsByBookingId(Long bookingId);

    /** Which of this college's bookings it has already reported, for the "Report" buttons. */
    @Query("select r.booking.id from StudentReport r where r.college.id = :collegeId")
    Set<Long> findReportedBookingIds(@Param("collegeId") Long collegeId);

    @EntityGraph(attributePaths = {"student", "student.homeCollege", "college", "booking", "booking.slot", "booking.slot.lab"})
    Optional<StudentReport> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"student", "student.homeCollege", "college", "booking", "booking.slot", "booking.slot.lab"})
    List<StudentReport> findByCollegeIdOrderByCreatedAtDesc(Long collegeId);

    @EntityGraph(attributePaths = {"student", "student.homeCollege", "college", "booking", "booking.slot", "booking.slot.lab"})
    List<StudentReport> findByStatusOrderByCreatedAtAsc(ReportStatus status);

    @EntityGraph(attributePaths = {"student", "student.homeCollege", "college", "booking", "booking.slot", "booking.slot.lab"})
    List<StudentReport> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"student", "student.homeCollege", "college", "booking", "booking.slot", "booking.slot.lab"})
    List<StudentReport> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    long countByStatus(ReportStatus status);
}
