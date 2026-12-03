package com.assetsphere.admin;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VendorService {

    private final VendorRepository vendors;

    public VendorService(VendorRepository vendors) {
        this.vendors = vendors;
    }

    public List<Vendor> all() {
        return vendors.findAll();
    }

    public Vendor save(Vendor vendor) {
        return vendors.save(vendor);
    }

    public Vendor update(long id, String name, String contact, String email, String phone, String address) {
        Vendor v = vendors.findById(id).orElseThrow();
        v.setName(name);
        v.setContactName(contact);
        v.setEmail(email);
        v.setPhone(phone);
        v.setAddress(address);
        return vendors.save(v);
    }

    public void toggle(long id) {
        Vendor v = vendors.findById(id).orElseThrow();
        v.setActive(!v.isActive());
        vendors.save(v);
    }
}
