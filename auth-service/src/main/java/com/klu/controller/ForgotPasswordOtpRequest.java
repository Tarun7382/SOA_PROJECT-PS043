package com.klu.controller;

public class ForgotPasswordOtpRequest {

    private String phoneNumber;
    private String email;

    public ForgotPasswordOtpRequest() {
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    public String getEmail() { return email != null ? email : phoneNumber; }
    public void setEmail(String email) { this.email = email; }
}
