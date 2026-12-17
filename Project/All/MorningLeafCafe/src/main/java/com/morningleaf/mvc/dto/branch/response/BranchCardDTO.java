package com.morningleaf.mvc.dto.branch.response;

import com.morningleaf.mvc.entity.branch.Branch;

public class BranchCardDTO {
    private Integer branchId;
    private String branchName;
    private String address;
    private String hoursLabel;
    private String imageUrl;
    private boolean open;

    public static BranchCardDTO toDto(Branch branch) {
        BranchCardDTO dto = new BranchCardDTO();
        dto.branchId = branch.getBranchId();
        dto.branchName = branch.getBranchName();
        dto.address = branch.getAddress();
        dto.hoursLabel = branch.getHoursLabel();
        dto.imageUrl = branch.getImageUrl();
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

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isOpen() {
        return open;
    }
}
