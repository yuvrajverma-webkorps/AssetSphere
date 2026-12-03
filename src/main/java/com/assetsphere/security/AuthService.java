package com.assetsphere.security;

import com.assetsphere.admin.DepartmentRepository;
import com.assetsphere.admin.Employee;
import com.assetsphere.admin.EmployeeRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository users;

    private final com.assetsphere.admin.RoleRepository roles;

    private final PasswordEncoder passwords;

    private final JwtService jwt;

    private final EmployeeRepository employees;

    private final DepartmentRepository departments;

    public AuthService(UserRepository users,
                       com.assetsphere.admin.RoleRepository roles,
                       PasswordEncoder passwords,
                       JwtService jwt,
                       EmployeeRepository employees,
                       DepartmentRepository departments) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.jwt = jwt;
        this.employees = employees;
        this.departments = departments;
    }

    public String login(String username, String password) {
        UserAccount u = users.findByUsername(username).filter(UserAccount::isActive).orElseThrow(() -> new IllegalArgumentException(
            "Invalid username or password"));
        if (!passwords.matches(password, u.getPasswordHash()))
            throw new IllegalArgumentException("Invalid username or password");
        var permissions = roles.findAllById(u.getRoles()).stream().flatMap(r -> r.getPermissions().stream()).collect(
            java.util.stream.Collectors.toSet());
        return jwt.generateToken(UUID.fromString(u.getId()), u.getEmail(), u.getRoles(), permissions);
    }

    @Transactional
    public String register(RegistrationForm form) {
        form.setUsername(form.getUsername().trim());
        form.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        form.setEmployeeNumber(form.getEmployeeNumber().trim());
        form.setFullName(form.getFullName().trim());
        if (!form.getPassword().equals(form.getConfirmPassword()))
            throw new IllegalArgumentException("Passwords do not match");
        if (users.existsByUsername(form.getUsername())) throw new IllegalArgumentException("Username is already taken");
        if (users.existsByEmail(form.getEmail())) throw new IllegalArgumentException("Email is already registered");
        if (employees.existsByEmployeeNumber(form.getEmployeeNumber()))
            throw new IllegalArgumentException("Employee ID is already registered");
        if (form.getDepartmentId() != null && !departments.existsById(form.getDepartmentId()))
            throw new IllegalArgumentException("Choose a valid department");
        var role = roles.findById("EMPLOYEE").orElseThrow(() -> new IllegalStateException(
            "Employee role is not configured"));
        var user = users.save(new UserAccount(form.getUsername(),
            form.getEmail(),
            passwords.encode(form.getPassword()),
            Set.of(role.getName())));
        Employee employee = new Employee();
        employee.setEmployeeNumber(form.getEmployeeNumber());
        employee.setFullName(form.getFullName());
        employee.setEmail(form.getEmail());
        employee.setDepartmentId(form.getDepartmentId());
        employees.save(employee);
        var permissions = role.getPermissions();
        return jwt.generateToken(UUID.fromString(user.getId()), user.getEmail(), user.getRoles(), permissions);
    }
}
