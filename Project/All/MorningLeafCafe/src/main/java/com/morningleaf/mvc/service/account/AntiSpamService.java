package com.morningleaf.mvc.service.account;

public interface AntiSpamService {

    
    void checkCheckoutRate(String accountKey, String ipKey);
}
