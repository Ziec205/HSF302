package com.morningleaf.mvc.dto.branch.request;

import jakarta.validation.constraints.*;
import java.util.Map;
import java.util.HashMap;

/** Admin closes a branch for good (BR27). */
public class BranchCloseDTO {

    @NotNull(message = "Branch is required")
    private Integer branchId;

    @NotBlank(message = "Reason is required")
    @Size(max = 500, message = "Reason must not exceed 500 characters")
    private String reason;

    /** staffId -> new branchId; staff not in the map are locked. */
    private Map<Integer, Integer> staffTargetBranch = new HashMap<>();

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason == null ? null : reason.trim();
    }

    public Map<Integer, Integer> getStaffTargetBranch() {
        return staffTargetBranch;
    }

    public void setStaffTargetBranch(Map<Integer, Integer> staffTargetBranch) {
        this.staffTargetBranch = staffTargetBranch;
    }
}
