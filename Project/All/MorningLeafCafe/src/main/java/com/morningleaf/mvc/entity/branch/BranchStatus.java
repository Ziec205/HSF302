package com.morningleaf.mvc.entity.branch;


/** OPEN takes orders; TEMPORARILY_CLOSED pauses new orders; CLOSED is a soft delete (BR27). */
public enum BranchStatus {
    OPEN,
    TEMPORARILY_CLOSED,
    CLOSED
}
