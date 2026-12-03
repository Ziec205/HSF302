package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;

/** Rate limit for checkout attempts (S3). */
public interface AntiSpamService {

    /** Throws BusinessException when the account or IP has tried too many times. */
    void checkCheckoutRate(String accountKey, String ipKey);
}
