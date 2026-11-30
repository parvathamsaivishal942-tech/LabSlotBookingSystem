package com.labslot.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.labslot.domain.Slot;

import jakarta.persistence.LockModeType;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    /**
     * Loads a slot and locks its row until the transaction ends (decision D-08).
     * Anyone else asking for the same lock waits, so two people can't change the seats at once.
     * Must be called inside a @Transactional method.
     * Only the slot row is locked. The lab and college load lazily afterwards, so bookings in
     * other slots of the same lab or college don't have to wait.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Slot s where s.id = :id")
    Optional<Slot> findByIdForUpdate(@Param("id") Long id);

    /** Every slot of a lab, locked, lowest id first (lock order D-32). Used when removing a lab. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Slot s where s.lab.id = :labId order by s.id")
    List<Slot> findAllByLabIdForUpdate(@Param("labId") Long labId);

    /** These slots, locked, lowest id first (lock order D-32). Used when blocking a student. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Slot s where s.id in :ids order by s.id")
    List<Slot> findAllByIdForUpdate(@Param("ids") java.util.Collection<Long> ids);

    /** Rule R11: would a new slot overlap an existing one in the same lab on the same day? */
    @Query("""
            select count(s) > 0 from Slot s
            where s.lab.id = :labId and s.date = :date and s.startTime < :end and s.endTime > :start
            """)
    boolean existsOverlapping(@Param("labId") Long labId, @Param("date") LocalDate date,
            @Param("start") LocalTime start, @Param("end") LocalTime end);

    long countByLabIdAndDateGreaterThanEqual(Long labId, LocalDate from);

    long countByLabCollegeIdAndDateGreaterThanEqual(Long collegeId, LocalDate from);

    /** Slots for one lab from a date onwards, earliest first. The service hides ones that already started. */
    @Query("select s from Slot s where s.lab.id = :labId and s.date >= :from order by s.date, s.startTime")
    List<Slot> findUpcoming(@Param("labId") Long labId, @Param("from") LocalDate from);
}
