package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.PlanResponse;
import com.firstclub.membership.entity.MembershipPlan;

import java.util.List;

public interface PlanService {

    List<PlanResponse> getActivePlans();

    /** Internal lookup used by other services (e.g. subscribing needs the plan entity). */
    MembershipPlan getPlanEntityOrThrow(Long planId);
}
