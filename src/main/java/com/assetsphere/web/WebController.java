package com.assetsphere.web;

import com.assetsphere.asset.*;
import com.assetsphere.security.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebController {

    private final AssetService assets;

    private final AllocationRepository allocations;

    private final LifecycleService lifecycle;

    private final AssetHistoryRepository history;

    private final com.assetsphere.admin.EmployeeRepository employees;

    private final UserRepository users;

    public WebController(AssetService a,
                         AllocationRepository ar,
                         LifecycleService l,
                         AssetHistoryRepository h,
                         com.assetsphere.admin.EmployeeRepository employees,
                         UserRepository users) {
        assets = a;
        allocations = ar;
        lifecycle = l;
        history = h;
        this.employees = employees;
        this.users = users;
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/")
    String dashboard() {
        return "redirect:/workspace";
    }

    @GetMapping("/assets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT','FINANCE_ADMIN')")
    String assetList(@RequestParam(required = false) String q,
                     @RequestParam(required = false) AssetStatus status,
                     @RequestParam(defaultValue = "0") int page,
                     Model m) {
        m.addAttribute("assets", assets.search(q, status, PageRequest.of(Math.max(0, page), 20)));
        m.addAttribute("statuses", AssetStatus.values());
        m.addAttribute("q", q);
        m.addAttribute("status", status);
        return "assets/list";
    }

    @GetMapping("/assets/new")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    String newAsset(Model m) {
        m.addAttribute("asset", new Asset());
        m.addAttribute("statuses", AssetStatus.values());
        return "assets/form";
    }

    @PostMapping("/assets")
    @PreAuthorize("hasAuthority('PERM_ASSET_WRITE') or hasRole('SUPER_ADMIN')")
    String saveAsset(@ModelAttribute("asset") @jakarta.validation.Valid Asset a,
                     org.springframework.validation.BindingResult errors,
                     Model m) {
        if (errors.hasErrors()) {
            m.addAttribute("statuses", AssetStatus.values());
            return "assets/form";
        }
        assets.save(a);
        return "redirect:/assets";
    }

    @GetMapping("/assets/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT','FINANCE_ADMIN','EMPLOYEE')")
    String detail(@PathVariable long id, Authentication auth, Model m) {
        var a = assets.find(id).orElseThrow();
        String employee = employeeNumber(auth);
        if (employee != null && allocations.findByAssetIdAndEmployeeId(id, employee).isEmpty())
            throw new org.springframework.security.access.AccessDeniedException(
                "This asset is not in your assignment history");
        m.addAttribute("asset", a);
        m.addAttribute("history",
            employee == null ? history.findByAssetIdOrderByOccurredAtDesc(id) : java.util.List.of());
        return "assets/detail";
    }

    @PostMapping("/assets/{id}/retire")
    @PreAuthorize("hasAuthority('PERM_ASSET_WRITE') or hasRole('SUPER_ADMIN')")
    String retire(@PathVariable long id) {
        assets.transition(id, AssetStatus.RETIRED);
        return "redirect:/assets/" + id;
    }

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    String allocationList(Model m) {
        m.addAttribute("allocations", allocations.findAllByOrderByAllocationDateDesc());
        m.addAttribute("available", assets.search(null, AssetStatus.AVAILABLE, PageRequest.of(0, 500)).getContent());
        m.addAttribute("employees", employees.findByActiveTrue());
        m.addAttribute("allocation", new Allocation());
        return "allocations";
    }

    @GetMapping("/my-assets")
    @PreAuthorize("hasRole('EMPLOYEE')")
    String myAssets(Authentication auth, Model m) {
        String employee = employeeNumber(auth);
        var assigned = employee == null ? java.util.List.<Allocation>of() : allocations.findByEmployeeIdOrderByAllocationDateDesc(
            employee);
        m.addAttribute("allocations", assigned);
        m.addAttribute("assetLabels",
            assigned.stream().collect(java.util.stream.Collectors.toMap(Allocation::getAssetId,
                allocation -> assets.find(allocation.getAssetId()).map(a -> a.getAssetTag() + " · " + a.getName()).orElse(
                    "Asset #" + allocation.getAssetId()),
                (first, second) -> first)));
        return "my-assets";
    }

    @PostMapping("/allocations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    String allocate(@ModelAttribute Allocation a, RedirectAttributes ra) {
        try {
            lifecycle.allocate(a);
            ra.addFlashAttribute("message", "Asset assigned successfully");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/allocations";
    }

    @PostMapping("/allocations/{id}/return")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    String returnAsset(@PathVariable long id,
                       @RequestParam String condition,
                       @RequestParam(required = false) String remarks,
                       RedirectAttributes ra) {
        try {
            lifecycle.returnAsset(id, condition, remarks);
            ra.addFlashAttribute("message", "Return recorded");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/allocations";
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('PERM_REPORT_READ') or hasRole('SUPER_ADMIN')")
    String reports(Model m) {
        m.addAttribute("stats", assets.summary());
        m.addAttribute("assets", assets.search(null, null, PageRequest.of(0, 5000)).getContent());
        return "reports";
    }

    private String employeeNumber(Authentication auth) {
        if (auth == null) return null;
        boolean employee = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_EMPLOYEE"));
        boolean elevated = auth.getAuthorities().stream().anyMatch(a -> java.util.Set.of("ROLE_SUPER_ADMIN",
            "ROLE_IT_ADMIN",
            "ROLE_ASSET_MANAGER",
            "ROLE_IT_SUPPORT",
            "ROLE_FINANCE_ADMIN").contains(a.getAuthority()));
        if (!employee || elevated) return null;
        return users.findById(auth.getName()).flatMap(u -> employees.findByEmailIgnoreCase(u.getEmail())).map(com.assetsphere.admin.Employee::getEmployeeNumber).orElse(
            "");
    }
}
