package com.labslot.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.labslot.exception.RuleException;

/** The college approval flow (D-25): only the moves drawn in College's Javadoc are allowed. */
class CollegeTest {

    @Test
    void adminAddedCollegesAreActiveAndRegisteredOnesArePending() {
        assertThat(new College("CMR Engineering College", "Hyderabad").getStatus()).isEqualTo(CollegeStatus.ACTIVE);
        assertThat(College.pending("Vardhaman College", "Hyderabad").getStatus()).isEqualTo(CollegeStatus.PENDING);
    }

    @Test
    void pendingCanBeApprovedOrRejectedAndARejectedOneApprovedLater() {
        College approved = College.pending("A", "Hyderabad");
        approved.approve();
        assertThat(approved.isActive()).isTrue();

        College rejected = College.pending("B", "Hyderabad");
        rejected.reject();
        assertThat(rejected.getStatus()).isEqualTo(CollegeStatus.REJECTED);
        rejected.approve();
        assertThat(rejected.isActive()).isTrue();
    }

    @Test
    void activeCanBeSuspendedAndReactivated() {
        College college = new College("CMR Engineering College", "Hyderabad");

        college.suspend();
        assertThat(college.getStatus()).isEqualTo(CollegeStatus.SUSPENDED);
        assertThat(college.isActive()).isFalse();

        college.reactivate();
        assertThat(college.isActive()).isTrue();
    }

    @Test
    void movesNotInTheFlowAreRefused() {
        College pending = College.pending("Vardhaman College", "Hyderabad");
        assertThatThrownBy(pending::suspend).isInstanceOf(RuleException.class).hasMessageContaining("pending");
        assertThatThrownBy(pending::reactivate).isInstanceOf(RuleException.class);

        College active = new College("CMR Engineering College", "Hyderabad");
        assertThatThrownBy(active::approve).isInstanceOf(RuleException.class);
        assertThatThrownBy(active::reject).isInstanceOf(RuleException.class);
    }
}
