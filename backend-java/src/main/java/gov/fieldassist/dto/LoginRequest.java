package gov.fieldassist.dto;

import jakarta.validation.constraints.NotBlank;

public class LoginRequest {
    @NotBlank
    private String uid;

    @NotBlank
    private String password;

    private String departmentCode; // ASHA, AANGANWADI, ADO, ANM, SURVEYOR, PHC

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDepartmentCode() { return departmentCode; }
    public void setDepartmentCode(String departmentCode) { this.departmentCode = departmentCode; }
}
