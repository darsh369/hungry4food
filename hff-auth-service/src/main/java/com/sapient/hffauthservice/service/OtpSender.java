package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.model.OtpPurpose;

public interface OtpSender {
    void send(String email, String otp, OtpPurpose purpose);
}
