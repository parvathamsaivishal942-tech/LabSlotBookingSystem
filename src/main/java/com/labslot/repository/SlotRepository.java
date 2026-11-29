package com.labslot.repository;

import java.time.LocalDate;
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

    /** Slots for one lab from a date onwards, earliest first. The service hides ones that already started. */
    @Query("select s from Slot s where s.lab.id = :labId and s.date >= :from order by s.date, s.startTime")
    List<Slot> findUpcoming(@Param("labId") Long labId, @Param("from") LocalDate from);
}
