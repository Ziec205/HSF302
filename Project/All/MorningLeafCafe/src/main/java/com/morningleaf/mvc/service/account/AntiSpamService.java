package com.morningleaf.mvc.service.account;


/** Rate limit for checkout attempts (S3). */
public interface AntiSpamService {

    /** Throws BusinessException when the account or IP has tried too many times. */
    void checkCheckoutRate(String accountKey, String ipKey);
}
