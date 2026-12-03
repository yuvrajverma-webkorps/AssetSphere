package com.assetsphere.web;

import com.assetsphere.admin.AdminService;
import com.assetsphere.admin.Category;
import com.assetsphere.admin.Department;
import com.assetsphere.admin.Employee;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdministrationController {

    private final AdminService admin;

    public AdministrationController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String page(Authentication auth, Model model) {
        model.addAttribute("departments", admin.departments());
        model.addAttribute("employees", admin.employees());
        model.addAttribute("categories", admin.categories());
        boolean superAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (superAdmin) {
            model.addAttribute("users", admin.users());
            model.addAttribute("roles", admin.roles());
            model.addAttribute("permissions",
                java.util.List.of("ASSET_READ",
                    "ASSET_WRITE",
                    "ALLOCATION_WRITE",
                    "EMPLOYEE_ADMIN",
                    "FINANCE_APPROVE",
                    "MAINTENANCE_WRITE",
                    "LICENSE_ADMIN",
                    "DEPRECIATION_ADMIN",
                    "PROCUREMENT_REQUEST",
                    "USER_ADMIN",
                    "REPORT_READ"));
        }
        model.addAttribute("department", new Department());
        model.addAttribute("employee", new Employee());
        model.addAttribute("category", new Category());
        return "admin";
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String department(@ModelAttribute Department value, RedirectAttributes flash) {
        return save(() -> admin.save(value), flash, "Department saved");
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String employee(@ModelAttribute @jakarta.validation.Valid Employee value, RedirectAttributes flash) {
        return save(() -> admin.save(value), flash, "Employee saved");
    }

    @PostMapping("/employees/{id}/toggle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String employeeToggle(@PathVariable long id, RedirectAttributes flash) {
        return save(() -> admin.toggleEmployee(id), flash, "Employee status updated");
    }

    @PostMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String employeeUpdate(@PathVariable long id,
                          @RequestParam String fullName,
                          @RequestParam(required = false) String email,
                          @RequestParam(required = false) String designation,
                          @RequestParam(required = false) Long departmentId,
                          RedirectAttributes flash) {
        return save(() -> admin.updateEmployee(id, fullName, email, designation, departmentId),
            flash,
            "Employee updated");
    }

    @PostMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String departmentUpdate(@PathVariable long id,
                            @RequestParam String name,
                            @RequestParam(required = false) String description,
                            RedirectAttributes flash) {
        return save(() -> admin.updateDepartment(id, name, description), flash, "Department updated");
    }

    @PostMapping("/departments/{id}/toggle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String departmentToggle(@PathVariable long id, RedirectAttributes flash) {
        return save(() -> admin.toggleDepartment(id), flash, "Department status updated");
    }

    @PostMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String categoryUpdate(@PathVariable long id,
                          @RequestParam String name,
                          @RequestParam(required = false) String description,
                          RedirectAttributes flash) {
        return save(() -> admin.updateCategory(id, name, description), flash, "Category updated");
    }

    @PostMapping("/categories/{id}/toggle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String categoryToggle(@PathVariable long id, RedirectAttributes flash) {
        return save(() -> admin.toggleCategory(id), flash, "Category status updated");
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    String category(@ModelAttribute Category value, RedirectAttributes flash) {
        return save(() -> admin.save(value), flash, "Category saved");
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    String role(@RequestParam String name, @RequestParam(required = false) String description,
                @RequestParam(required = false) java.util.Set<String> permissions, RedirectAttributes flash) {
        try {
            admin.saveRole(name, description, permissions);
            flash.addFlashAttribute("message", "Role saved");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("error", message(ex));
        }
        return "redirect:/admin";
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    String user(@RequestParam String username, @RequestParam String email, @RequestParam String password,
                @RequestParam java.util.Set<String> roles, RedirectAttributes flash) {
        try {
            admin.createUser(username, email, password, roles);
            flash.addFlashAttribute("message", "User created");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("error", message(ex));
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    String updateRoles(@PathVariable String id, @RequestParam java.util.Set<String> roles, RedirectAttributes flash) {
        try {
            admin.updateUserRoles(id, roles);
            flash.addFlashAttribute("message", "User roles updated");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("error", message(ex));
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    String resetPassword(@PathVariable String id, @RequestParam String password, RedirectAttributes flash) {
        try {
            admin.resetPassword(id, password);
            flash.addFlashAttribute("message", "Password reset");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("error", message(ex));
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/toggle")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    String toggle(@PathVariable String id, RedirectAttributes flash) {
        return save(() -> admin.toggleUser(id), flash, "User status updated");
    }

    private String save(Runnable action, RedirectAttributes flash, String success) {
        try {
            action.run();
            flash.addFlashAttribute("message", success);
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("error", message(ex));
        }
        return "redirect:/admin";
    }

    private String message(RuntimeException ex) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? "The change could not be saved. Check the details and try again." : ex.getMessage();
    }
}
