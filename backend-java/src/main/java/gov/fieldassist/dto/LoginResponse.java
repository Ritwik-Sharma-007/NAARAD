package gov.fieldassist.dto;

public class LoginResponse {
    private String token;
    private String fullName;
    private String departmentCode;
    private String jurisdictionId;

    public LoginResponse(String token, String fullName, String departmentCode, String jurisdictionId) {
        this.token = token;
        this.fullName = fullName;
        this.departmentCode = departmentCode;
        this.jurisdictionId = jurisdictionId;
    }
    public String getToken() { return token; }
    public String getFullName() { return fullName; }
    public String getDepartmentCode() { return departmentCode; }
    public String getJurisdictionId() { return jurisdictionId; }
}
