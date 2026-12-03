package com.assetsphere.web;

import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetRepository;
import com.assetsphere.asset.AssetService;
import com.assetsphere.financial.DepreciationService;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/export")
public class ExportController {

    private final AssetService assets;

    private final AssetRepository repository;

    private final DepreciationService depreciation;

    public ExportController(AssetService a, AssetRepository r, DepreciationService d) {
        assets = a;
        repository = r;
        depreciation = d;
    }

    @GetMapping(value = "/assets.csv", produces = "text/csv")
    @PreAuthorize("hasAuthority('PERM_ASSET_READ') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<byte[]> csv() {
        StringBuilder b = new StringBuilder("asset_tag,name,category,status,location,purchase_price\n");
        assets.search(null,
            null,
            PageRequest.of(0,
                10000)).forEach(a -> b.append(csv(a.getAssetTag())).append(',').append(csv(a.getName())).append(
            ',').append(csv(a.getCategory())).append(',').append(a.getStatus()).append(',').append(csv(a.getLocation())).append(
            ',').append(a.getPurchasePrice()).append('\n'));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=assets.csv").body(b.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping(value = "/assets.pdf", produces = "application/pdf")
    @PreAuthorize("hasAuthority('PERM_ASSET_READ') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<byte[]> inventoryPdf()
        throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph("AssetSphere · Asset Inventory"));
        PdfPTable table = new PdfPTable(5);
        for (String h : new String[]{"Asset tag", "Name", "Category", "Status", "Location"}) table.addCell(h);
        repository.findAll().forEach(a -> {
            table.addCell(a.getAssetTag());
            table.addCell(a.getName());
            table.addCell(a.getCategory());
            table.addCell(a.getStatus().name());
            table.addCell(a.getLocation() == null ? "" : a.getLocation());
        });
        doc.add(table);
        doc.close();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=assets.pdf").contentType(MediaType.APPLICATION_PDF).body(out.toByteArray());
    }

    private String csv(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }

    @GetMapping(value = "/depreciation.pdf", produces = "application/pdf")
    @PreAuthorize("hasAuthority('PERM_DEPRECIATION_ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<byte[]> depreciationPdf()
        throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph("AssetSphere · Depreciation Report"));
        doc.add(new Paragraph(
            "Straight-line; complete elapsed years, no monthly proration; book value floored at residual."));
        PdfPTable table = new PdfPTable(5);
        for (String h : new String[]{"Asset tag", "Name", "Cost", "Residual", "Book value"}) table.addCell(h);
        for (Asset a : repository.findAll()) {
            var book = depreciation.bookValue(a.getPurchasePrice(),
                a.getResidualValue(),
                a.getUsefulLifeYears(),
                a.getPurchaseDate() == null ? java.time.LocalDate.now() : a.getPurchaseDate(),
                java.time.LocalDate.now());
            table.addCell(a.getAssetTag());
            table.addCell(a.getName());
            table.addCell(String.valueOf(a.getPurchasePrice()));
            table.addCell(String.valueOf(a.getResidualValue()));
            table.addCell(String.valueOf(book));
        }
        doc.add(table);
        doc.close();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=depreciation.pdf").contentType(MediaType.APPLICATION_PDF).body(out.toByteArray());
    }
}
