package com.klu.controller;

public class VerifyForgotPasswordOtpRequest {

    private String phoneNumber;
    private String code;
    private String challengeId;
    private String email;

    public VerifyForgotPasswordOtpRequest() {
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(String challengeId) {
        this.challengeId = challengeId;
    }
    public String getEmail() { return email != null ? email : phoneNumber; }
    public void setEmail(String email) { this.email = email; }
}
