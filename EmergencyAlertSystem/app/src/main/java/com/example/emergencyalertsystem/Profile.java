package com.example.emergencyalertsystem;

public class Profile {

    private String username;
    private String fullName;
    private String birthDate;
    private String ssn;
    private String homeAddress;
    private String phone;
    private String gender;
    private String workTitle;
    private String workAddress;
    private String photoUri;
    private String bloodType;
    private String pregnancyStatus;
    private String insuranceStatus;

    public Profile() {
    }

    public String getUsername()        { return username; }
    public String getFullName()        { return fullName; }
    public String getBirthDate()       { return birthDate; }
    public String getSsn()             { return ssn; }
    public String getHomeAddress()     { return homeAddress; }
    public String getPhone()           { return phone; }
    public String getGender()          { return gender; }
    public String getWorkTitle()       { return workTitle; }
    public String getWorkAddress()     { return workAddress; }
    public String getPhotoUri()        { return photoUri; }
    public String getBloodType()       { return bloodType; }
    public String getPregnancyStatus() { return pregnancyStatus; }
    public String getInsuranceStatus() { return insuranceStatus; }

    public void setUsername(String username)              { this.username = username; }
    public void setFullName(String fullName)              { this.fullName = fullName; }
    public void setBirthDate(String birthDate)            { this.birthDate = birthDate; }
    public void setSsn(String ssn)                        { this.ssn = ssn; }
    public void setHomeAddress(String homeAddress)        { this.homeAddress = homeAddress; }
    public void setPhone(String phone)                    { this.phone = phone; }
    public void setGender(String gender)                  { this.gender = gender; }
    public void setWorkTitle(String workTitle)            { this.workTitle = workTitle; }
    public void setWorkAddress(String workAddress)        { this.workAddress = workAddress; }
    public void setPhotoUri(String photoUri)              { this.photoUri = photoUri; }
    public void setBloodType(String bloodType)            { this.bloodType = bloodType; }
    public void setPregnancyStatus(String pregnancyStatus){ this.pregnancyStatus = pregnancyStatus; }
    public void setInsuranceStatus(String insuranceStatus){ this.insuranceStatus = insuranceStatus; }
}
