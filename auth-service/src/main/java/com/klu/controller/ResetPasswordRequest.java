package com.klu.controller;

public class ResetPasswordRequest {

    private String phoneNumber;
    private String newPassword;
    private String challengeId;
    private String resetToken;

    public ResetPasswordRequest() {
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(String challengeId) {
        this.challengeId = challengeId;
    }
    public String getResetToken() { return resetToken != null ? resetToken : challengeId; }
    public void setResetToken(String resetToken) { this.resetToken = resetToken; }
}
