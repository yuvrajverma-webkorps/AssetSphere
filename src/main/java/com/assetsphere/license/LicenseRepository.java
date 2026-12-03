package com.assetsphere.license;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LicenseRepository extends JpaRepository<SoftwareLicense, Long> {

}
