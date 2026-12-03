package com.assetsphere.security;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

    @NotBlank
    @Size(min = 3, max = 80)
    private String username;
    @NotBlank
    @Email
    private String email;
    @NotBlank
    @Size(min = 12, max = 100)
    private String password;
    @NotBlank
    private String confirmPassword;
    @NotBlank
    @Size(min = 2, max = 80)
    private String employeeNumber;
    @NotBlank
    @Size(max = 255)
    private String fullName;

    private Long departmentId;

    public String getUsername() {
        return username;
    }

    public void setUsername(String v) {
        username = v;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String v) {
        email = v;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String v) {
        password = v;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String v) {
        confirmPassword = v;
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public void setEmployeeNumber(String v) {
        employeeNumber = v;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String v) {
        fullName = v;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long v) {
        departmentId = v;
    }
}
