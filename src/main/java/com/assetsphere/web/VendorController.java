package com.assetsphere.web;

import com.assetsphere.admin.Vendor;
import com.assetsphere.admin.VendorService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/providers")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN')")
public class VendorController {

    private final VendorService vendors;

    public VendorController(VendorService vendors) {
        this.vendors = vendors;
    }

    @GetMapping
    String page(Model m) {
        m.addAttribute("vendors", vendors.all());
        m.addAttribute("vendor", new Vendor());
        return "providers";
    }

    @PostMapping
    String create(@ModelAttribute @jakarta.validation.Valid Vendor v, RedirectAttributes r) {
        vendors.save(v);
        r.addFlashAttribute("message", "Provider saved");
        return "redirect:/providers";
    }

    @PostMapping("/{id}")
    String update(@PathVariable long id,
                  @RequestParam String name,
                  @RequestParam(required = false) String contactName,
                  @RequestParam(required = false) String email,
                  @RequestParam(required = false) String phone,
                  @RequestParam(required = false) String address,
                  RedirectAttributes r) {
        vendors.update(id, name, contactName, email, phone, address);
        r.addFlashAttribute("message", "Provider updated");
        return "redirect:/providers";
    }

    @PostMapping("/{id}/toggle")
    String toggle(@PathVariable long id) {
        vendors.toggle(id);
        return "redirect:/providers";
    }
}
