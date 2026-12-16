package com.morningleaf.mvc.dto.branch.response;

import com.morningleaf.mvc.entity.branch.Branch;

public class BranchCardDTO {
    private Integer branchId;
    private String branchName;
    private String address;
    private String hoursLabel;
    private boolean open;

    public static BranchCardDTO toDto(Branch branch) {
        BranchCardDTO dto = new BranchCardDTO();
        dto.branchId = branch.getBranchId();
        dto.branchName = branch.getBranchName();
        dto.address = branch.getAddress();
        dto.hoursLabel = branch.getHoursLabel();
        dto.open = branch.isOpen();
        return dto;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getAddress() {
        return address;
    }

    public String getHoursLabel() {
        return hoursLabel;
    }

    public boolean isOpen() {
        return open;
    }
}
