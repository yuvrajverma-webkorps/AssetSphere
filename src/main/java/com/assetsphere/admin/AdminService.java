package com.assetsphere.admin;

import com.assetsphere.security.UserAccount;
import com.assetsphere.security.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class AdminService {

    private final DepartmentRepository departments;

    private final EmployeeRepository employees;

    private final CategoryRepository categories;

    private final UserRepository users;

    private final RoleRepository roleRepository;

    private final PasswordEncoder encoder;

    public AdminService(DepartmentRepository d,
                        EmployeeRepository e,
                        CategoryRepository c,
                        UserRepository u,
                        RoleRepository rr,
                        PasswordEncoder p) {
        departments = d;
        employees = e;
        categories = c;
        users = u;
        roleRepository = rr;
        encoder = p;
    }

    public List<Department> departments() {
        return departments.findAll();
    }

    public List<Employee> employees() {
        return employees.findAll();
    }

    public List<Category> categories() {
        return categories.findAll();
    }

    public List<UserAccount> users() {
        return users.findAll();
    }

    public List<Role> roles() {
        return roleRepository.findAll();
    }

    public Department save(Department x) {
        return departments.save(x);
    }

    public Employee save(Employee x) {
        return employees.save(x);
    }

    public Category save(Category x) {
        return categories.save(x);
    }

    public Role saveRole(String name, String description, Set<String> permissions) {
        if (name == null || !name.matches("[A-Z][A-Z0-9_]{2,79}"))
            throw new IllegalArgumentException("Role names use uppercase letters, digits and underscore");
        Role role = roleRepository.findById(name).orElse(new Role(name, description));
        role.setDescription(description);
        role.setPermissions(permissions == null ? Set.of() : permissions);
        return roleRepository.save(role);
    }

    public Employee updateEmployee(long id, String name, String email, String designation, Long departmentId) {
        Employee e = employees.findById(id).orElseThrow();
        e.setFullName(name);
        e.setEmail(email);
        e.setDesignation(designation);
        e.setDepartmentId(departmentId);
        return employees.save(e);
    }

    public Department updateDepartment(long id, String name, String description) {
        Department d = departments.findById(id).orElseThrow();
        d.setName(name);
        d.setDescription(description);
        return departments.save(d);
    }

    public Category updateCategory(long id, String name, String description) {
        Category c = categories.findById(id).orElseThrow();
        c.setName(name);
        c.setDescription(description);
        return categories.save(c);
    }

    public UserAccount createUser(String username, String email, String password, Set<String> roles) {
        if (username == null || username.isBlank() || email == null || email.isBlank())
            throw new IllegalArgumentException("Username and email are required");
        if (users.existsByUsername(username)) throw new IllegalArgumentException("Username is already taken");
        if (users.existsByEmail(email)) throw new IllegalArgumentException("Email is already registered");
        if (roles == null || roles.isEmpty() || !roleRepository.findAllById(roles).stream().map(Role::getName).collect(
            java.util.stream.Collectors.toSet()).containsAll(
            roles)) throw new IllegalArgumentException("Select existing role(s)");
        if (password == null || password.length() < 12)
            throw new IllegalArgumentException("Password must have at least 12 characters");
        return users.save(new UserAccount(username, email, encoder.encode(password), roles));
    }

    public UserAccount updateUserRoles(String id, Set<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty() || !roleRepository.findAllById(roleNames).stream().map(Role::getName).collect(
            java.util.stream.Collectors.toSet()).containsAll(roleNames))
            throw new IllegalArgumentException("Select existing role(s)");
        UserAccount user = users.findById(id).orElseThrow();
        user.setRoles(roleNames);
        return users.save(user);
    }

    public void resetPassword(String id, String newPassword) {
        if (newPassword == null || newPassword.length() < 12)
            throw new IllegalArgumentException("Password must have at least 12 characters");
        UserAccount user = users.findById(id).orElseThrow();
        user.setPasswordHash(encoder.encode(newPassword));
        users.save(user);
    }

    public void toggleUser(String id) {
        UserAccount u = users.findById(id).orElseThrow();
        u.setActive(!u.isActive());
        users.save(u);
    }

    public void toggleEmployee(long id) {
        Employee e = employees.findById(id).orElseThrow();
        e.setActive(!e.isActive());
        employees.save(e);
    }

    public void toggleDepartment(long id) {
        Department d = departments.findById(id).orElseThrow();
        d.setActive(!d.isActive());
        departments.save(d);
    }

    public void toggleCategory(long id) {
        Category c = categories.findById(id).orElseThrow();
        c.setActive(!c.isActive());
        categories.save(c);
    }
}
