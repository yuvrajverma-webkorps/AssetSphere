package com.assetsphere.api;

import com.assetsphere.admin.*;
import com.assetsphere.api.dto.ApiResponse;
import com.assetsphere.asset.AllocationRepository;
import com.assetsphere.security.AuthSessionService;
import com.assetsphere.security.UserAccount;
import com.assetsphere.security.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/v1")
@Validated
public class AdministrationApiController {

    private static final Set<String> PERMISSIONS = Set.of("ASSET_READ", "ASSET_WRITE", "ALLOCATION_WRITE",
        "EMPLOYEE_ADMIN", "MAINTENANCE_WRITE", "LICENSE_ADMIN", "PROCUREMENT_REQUEST", "FINANCE_APPROVE",
        "DEPRECIATION_ADMIN", "REPORT_READ", "AUDIT_READ");

    private final AdminService admin;

    private final EmployeeRepository employees;

    private final DepartmentRepository departments;

    private final CategoryRepository categories;

    private final RoleRepository roles;

    private final UserRepository users;

    private final AllocationRepository allocations;

    private final AuthSessionService sessions;

    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    public AdministrationApiController(AdminService admin,
                                       EmployeeRepository employees,
                                       DepartmentRepository departments,
                                       CategoryRepository categories,
                                       RoleRepository roles,
                                       UserRepository users,
                                       AllocationRepository allocations,
                                       AuthSessionService sessions,
                                       org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.admin = admin;
        this.employees = employees;
        this.departments = departments;
        this.categories = categories;
        this.roles = roles;
        this.users = users;
        this.allocations = allocations;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> departments() {
        return ApiResponse.ok("Departments", admin.departments());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> createDepartment(@Valid @RequestBody DepartmentInput input) {
        Department department = new Department();
        department.setName(input.name().trim());
        department.setDescription(input.description());
        return ApiResponse.ok("Department created", admin.save(department));
    }

    @GetMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> getDepartment(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("Department", departments.findById(id).orElseThrow());
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> updateDepartment(@PathVariable @Min(1) long id, @Valid @RequestBody DepartmentInput input) {
        return ApiResponse.ok("Department updated",
            admin.updateDepartment(id, input.name().trim(), input.description()));
    }

    @PatchMapping("/departments/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> departmentStatus(@PathVariable @Min(1) long id, @Valid @RequestBody StatusInput input) {
        Department d = departments.findById(id).orElseThrow();
        d.setActive(input.active());
        return ApiResponse.ok("Department status updated", departments.save(d));
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_EMPLOYEE_ADMIN')")
    ApiResponse<?> employees(@RequestParam(required = false) String q, @RequestParam(required = false) Boolean active) {
        return ApiResponse.ok("Employees", employees.findAll().stream()
            .filter(e -> q == null || q.isBlank() || e.getEmployeeNumber().toLowerCase(Locale.ROOT).contains(q.toLowerCase(
                Locale.ROOT))
                || e.getFullName().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))
                || (e.getEmail() != null && e.getEmail().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))))
            .filter(e -> active == null || e.isActive() == active).toList());
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_EMPLOYEE_ADMIN')")
    ApiResponse<?> createEmployee(@Valid @RequestBody EmployeeInput input) {
        validateDepartment(input.departmentId());
        Employee e = new Employee();
        apply(e, input);
        return ApiResponse.ok("Employee created", admin.save(e));
    }

    @GetMapping("/employees/me")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<?> myEmployee(Authentication authentication) {
        UserAccount user = users.findById(authentication.getName()).orElseThrow();
        Employee employee = employees.findByEmailIgnoreCase(user.getEmail()).orElseThrow();
        return ApiResponse.ok("My employee profile", employee);
    }

    @GetMapping("/employees/me/assets")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<?> myAssets(Authentication authentication) {
        UserAccount user = users.findById(authentication.getName()).orElseThrow();
        Employee employee = employees.findByEmailIgnoreCase(user.getEmail()).orElseThrow();
        return ApiResponse.ok("My active asset assignments",
            allocations.findByEmployeeIdAndActiveTrueOrderByAllocationDateDesc(employee.getEmployeeNumber()));
    }

    @GetMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_EMPLOYEE_ADMIN')")
    ApiResponse<?> getEmployee(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("Employee", employees.findById(id).orElseThrow());
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_EMPLOYEE_ADMIN')")
    ApiResponse<?> updateEmployee(@PathVariable @Min(1) long id, @Valid @RequestBody EmployeeInput input) {
        validateDepartment(input.departmentId());
        Employee e = employees.findById(id).orElseThrow();
        apply(e, input);
        return ApiResponse.ok("Employee updated", employees.save(e));
    }

    @PatchMapping("/employees/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_EMPLOYEE_ADMIN')")
    ApiResponse<?> employeeStatus(@PathVariable @Min(1) long id, @Valid @RequestBody StatusInput input) {
        Employee e = employees.findById(id).orElseThrow();
        e.setActive(input.active());
        return ApiResponse.ok("Employee status updated", employees.save(e));
    }

    @GetMapping("/employees/{id}/assets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT')")
    ApiResponse<?> employeeAssets(@PathVariable @Min(1) long id) {
        Employee e = employees.findById(id).orElseThrow();
        return ApiResponse.ok("Employee active assets",
            allocations.findByEmployeeIdAndActiveTrueOrderByAllocationDateDesc(e.getEmployeeNumber()));
    }

    @GetMapping("/employees/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT')")
    ApiResponse<?> employeeHistory(@PathVariable @Min(1) long id) {
        Employee e = employees.findById(id).orElseThrow();
        return ApiResponse.ok("Employee asset history",
            allocations.findByEmployeeIdOrderByAllocationDateDesc(e.getEmployeeNumber()));
    }

    @GetMapping("/asset-categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> categories() {
        return ApiResponse.ok("Categories", admin.categories());
    }

    @PostMapping("/asset-categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> createCategory(@Valid @RequestBody CategoryInput input) {
        Category c = new Category();
        c.setName(input.name().trim());
        c.setDescription(input.description());
        return ApiResponse.ok("Category created", admin.save(c));
    }

    @GetMapping("/asset-categories/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> getCategory(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("Category", categories.findById(id).orElseThrow());
    }

    @PutMapping("/asset-categories/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> updateCategory(@PathVariable @Min(1) long id, @Valid @RequestBody CategoryInput input) {
        return ApiResponse.ok("Category updated", admin.updateCategory(id, input.name().trim(), input.description()));
    }

    @PatchMapping("/asset-categories/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> categoryStatus(@PathVariable @Min(1) long id, @Valid @RequestBody StatusInput input) {
        Category c = categories.findById(id).orElseThrow();
        c.setActive(input.active());
        return ApiResponse.ok("Category status updated", categories.save(c));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> roles() {
        return ApiResponse.ok("Roles", admin.roles());
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> createRole(@Valid @RequestBody RoleInput input) {
        validatePermissions(input.permissions());
        return ApiResponse.ok("Role created", admin.saveRole(input.name(), input.description(), input.permissions()));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> updateRole(@PathVariable String id, @Valid @RequestBody RoleInput input) {
        if (!id.equals(input.name())) throw new IllegalArgumentException("Role name cannot be changed");
        validatePermissions(input.permissions());
        return ApiResponse.ok("Role updated", admin.saveRole(id, input.description(), input.permissions()));
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> deleteRole(@PathVariable String id) {
        if (Set.of("SUPER_ADMIN", "IT_ADMIN", "ASSET_MANAGER", "IT_SUPPORT", "FINANCE_ADMIN", "EMPLOYEE").contains(id))
            throw new IllegalStateException("System roles cannot be deleted");
        Role role = roles.findById(id).orElseThrow();
        roles.delete(role);
        return ApiResponse.ok("Role deleted", null);
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> permissions() {
        return ApiResponse.ok("Permissions", PERMISSIONS);
    }

    @PostMapping("/roles/{id}/permissions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> updatePermissions(@PathVariable String id, @RequestBody PermissionInput input) {
        validatePermissions(input.permissions());
        Role role = roles.findById(id).orElseThrow();
        role.setPermissions(input.permissions());
        return ApiResponse.ok("Role permissions updated", roles.save(role));
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> createUser(@Valid @RequestBody UserCreateInput input) {
        UserAccount user = admin.createUser(input.username().trim(),
            input.email().trim().toLowerCase(Locale.ROOT),
            input.password(),
            input.roles());
        return ApiResponse.ok("User created", view(user));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> userList() {
        return ApiResponse.ok("Users", users.findAll().stream().map(this::view).toList());
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> getUser(@PathVariable String id) {
        return ApiResponse.ok("User", view(users.findById(id).orElseThrow()));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> updateUser(@PathVariable String id, @Valid @RequestBody UserUpdateInput input) {
        UserAccount user = users.findById(id).orElseThrow();
        users.findByEmailIgnoreCase(input.email()).filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new IllegalArgumentException("Email is already assigned to another user");
            });
        validateRoles(input.roles());
        user.setEmail(input.email().trim().toLowerCase(Locale.ROOT));
        user.setRoles(input.roles());
        if (input.password() != null && !input.password().isBlank()) {
            if (input.password().length() < 12)
                throw new IllegalArgumentException("Password must have at least 12 characters");
            user.setPasswordHash(passwordEncoder.encode(input.password()));
        }
        UserAccount saved = users.save(user);
        sessions.revokeAll(id);
        return ApiResponse.ok("User updated", view(saved));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> userStatus(@PathVariable String id, @Valid @RequestBody StatusInput input, Authentication actor) {
        if (id.equals(actor.getName()) && !input.active())
            throw new IllegalStateException("You cannot deactivate your own account");
        UserAccount user = users.findById(id).orElseThrow();
        user.setActive(input.active());
        UserAccount saved = users.save(user);
        if (!saved.isActive()) sessions.revokeAll(id);
        return ApiResponse.ok("User status updated", view(saved));
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    ApiResponse<?> resetUserPassword(@PathVariable String id, @Valid @RequestBody PasswordInput input) {
        UserAccount user = users.findById(id).orElseThrow();
        user.setPasswordHash(passwordEncoder.encode(input.password()));
        UserAccount saved = users.save(user);
        sessions.revokeAll(id);
        return ApiResponse.ok("User password reset", view(saved));
    }

    private UserView view(UserAccount user) {
        return new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getRoles(), user.isActive());
    }

    private void apply(Employee employee, EmployeeInput input) {
        employee.setEmployeeNumber(input.employeeNumber().trim());
        employee.setFullName(input.fullName().trim());
        employee.setEmail(input.email() == null ? null : input.email().trim().toLowerCase(Locale.ROOT));
        employee.setDesignation(input.designation());
        employee.setDepartmentId(input.departmentId());
    }

    private void validateDepartment(Long id) {
        if (id != null && !departments.existsById(id)) throw new IllegalArgumentException("Department was not found");
    }

    private void validateRoles(Set<String> assigned) {
        if (assigned == null || assigned.isEmpty() || !roles.findAllById(assigned).stream().map(Role::getName).collect(
            java.util.stream.Collectors.toSet()).containsAll(assigned))
            throw new IllegalArgumentException("Choose at least one existing role");
    }

    private void validatePermissions(Set<String> permissions) {
        if (permissions != null && !PERMISSIONS.containsAll(permissions))
            throw new IllegalArgumentException("One or more permissions are unknown");
    }

    public record DepartmentInput(@NotBlank @Size(max = 160) String name, @Size(max = 500) String description) {

    }

    public record EmployeeInput(@NotBlank @Size(max = 80) String employeeNumber,
                                @NotBlank @Size(max = 255) String fullName, @Email @Size(max = 255) String email,
                                @Size(max = 160) String designation, Long departmentId) {

    }

    public record CategoryInput(@NotBlank @Size(max = 160) String name, @Size(max = 500) String description) {

    }

    public record StatusInput(boolean active) {

    }

    public record UserCreateInput(@NotBlank @Size(min = 3, max = 80) String username,
                                  @NotBlank @Email @Size(max = 255) String email,
                                  @NotBlank @Size(min = 12, max = 100) String password,
                                  @NotEmpty Set<@NotBlank String> roles) {

    }

    public record UserUpdateInput(@NotBlank @Email @Size(max = 255) String email,
                                  @NotEmpty Set<@NotBlank String> roles, @Size(min = 12, max = 100) String password) {

    }

    public record PasswordInput(@NotBlank @Size(min = 12, max = 100) String password) {

    }

    public record RoleInput(@NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{2,79}") String name,
                            @Size(max = 255) String description, Set<String> permissions) {

    }

    public record UserView(String id, String username, String email, Set<String> roles, boolean active) {

    }

    public record PermissionInput(@NotNull Set<String> permissions) {

    }
}
