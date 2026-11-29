package com.labslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.dto.CollegeForm;
import com.labslot.dto.LabForm;
import com.labslot.dto.SlotForm;
import com.labslot.dto.view.AdminLabView;
import com.labslot.dto.view.CollegeView;
import com.labslot.dto.view.LabView;
import com.labslot.exception.FieldRuleException;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Admins add colleges, labs and slots. Form annotations catch missing or malformed input;
 * the rules that need the database are checked here and reported against a form field.
 */
@Service
public class AdminCatalogService {

    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final Clock clock;

    public AdminCatalogService(CollegeRepository colleges, LabRepository labs, SlotRepository slots, Clock clock) {
        this.colleges = colleges;
        this.labs = labs;
        this.slots = slots;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CollegeView> colleges() {
        return colleges.findAllByOrderByNameAsc().stream()
                .map(c -> CollegeView.of(c, labs.countByCollegeId(c.getId())))
                .toList();
    }

    /** Every lab, grouped by college (colleges A–Z, labs A–Z), with its number of upcoming slots. */
    @Transactional(readOnly = true)
    public List<AdminLabView> labsByCollege() {
        LocalDate today = LocalDate.now(clock);
        Map<Long, AdminLabView> groups = new LinkedHashMap<>();
        for (College college : colleges.findAllByOrderByNameAsc()) {
            groups.put(college.getId(), new AdminLabView(college.getId(), college.getName(), new ArrayList<>()));
        }
        for (Lab lab : labs.findAllByOrderByCollegeNameAscNameAsc()) {
            groups.get(lab.getCollege().getId()).labs().add(new AdminLabView.LabRow(lab.getId(), lab.getName(),
                    lab.getCapacity(), slots.countByLabIdAndDateGreaterThanEqual(lab.getId(), today)));
        }
        return List.copyOf(groups.values());
    }

    /** Every lab with its college, for the "Add a slot" dropdown. */
    @Transactional(readOnly = true)
    public List<LabView> allLabs() {
        return labs.findAllByOrderByCollegeNameAscNameAsc().stream().map(LabView::of).toList();
    }

    @Transactional
    public College createCollege(CollegeForm form) {
        if (colleges.existsByNameIgnoreCase(form.getName().trim())) {
            throw new FieldRuleException("name", "A college with this name already exists.");
        }
        return colleges.save(new College(form.getName(), form.getLocation()));
    }

    @Transactional
    public Lab createLab(LabForm form) {
        College college = colleges.findById(form.getCollegeId())
                .orElseThrow(() -> new FieldRuleException("collegeId", "That college doesn't exist. Choose one from the list."));
        if (labs.existsByCollegeIdAndNameIgnoreCase(college.getId(), form.getName().trim())) {
            throw new FieldRuleException("name", college.getName() + " already has a lab with this name.");
        }
        return labs.save(new Lab(college, form.getName(), form.getCapacity()));
    }

    /** Rules: not in the past (D-20), seats ≤ capacity (R7), no overlap in the same lab (R11). End after start (R8) is checked by the form. */
    @Transactional
    public Slot createSlot(SlotForm form) {
        Lab lab = labs.findWithCollegeById(form.getLabId())
                .orElseThrow(() -> new FieldRuleException("labId", "That lab doesn't exist. Choose one from the list."));

        if (!LocalDateTime.of(form.getDate(), form.getStartTime()).isAfter(LocalDateTime.now(clock))) {
            throw new FieldRuleException("date", "This date and start time are already in the past.");
        }
        if (form.getSeats() > lab.getCapacity()) {
            throw new FieldRuleException("seats", lab.getName() + " has only " + lab.getCapacity() + " seats.");
        }
        if (slots.existsOverlapping(lab.getId(), form.getDate(), form.getStartTime(), form.getEndTime())) {
            throw new FieldRuleException("startTime", lab.getName() + " already has a slot at this time on this day.");
        }
        return slots.save(new Slot(lab, form.getDate(), form.getStartTime(), form.getEndTime(), form.getSeats()));
    }
}
