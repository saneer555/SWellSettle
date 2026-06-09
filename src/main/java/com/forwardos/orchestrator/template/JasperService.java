package com.forwardos.orchestrator.template;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class JasperService {
    private static final Logger log = LoggerFactory.getLogger(JasperService.class);

    public JasperReport compileTemplate(String jrxml) throws JRException {
        try (InputStream is = new ByteArrayInputStream(jrxml.getBytes())) {
            return JasperCompileManager.compileReport(is);
        } catch (Exception e) {
            throw new JRException(e);
        }
    }

    public Path renderPdf(String jrxml, Map<String,Object> params, UUID documentId) throws Exception {
        JasperReport report = compileTemplate(jrxml);
        // simple empty datasource
        Collection<Map<String,Object>> coll = Collections.singletonList(params==null?new HashMap<>():params);
        JRMapCollectionDataSource ds = new JRMapCollectionDataSource(coll);
        JasperPrint print = JasperFillManager.fillReport(report, params==null?new HashMap<>():params, ds);
        Path dir = Path.of("generated");
        if (!Files.exists(dir)) Files.createDirectories(dir);
        Path out = dir.resolve(documentId + ".pdf");
        try (FileOutputStream fos = new FileOutputStream(out.toFile())) {
            JasperExportManager.exportReportToPdfStream(print, fos);
        }
        log.info("Rendered PDF to {}", out.toAbsolutePath());
        return out;
    }
}
package com.forwardos.orchestrator.template;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class JasperService {
    private static final Logger log = LoggerFactory.getLogger(JasperService.class);

    public JasperReport compileTemplate(String jrxmlPath) throws Exception {
        ClassPathResource res = new ClassPathResource(jrxmlPath);
        try (InputStream is = res.getInputStream()) {
            return JasperCompileManager.compileReport(is);
        }
    }

    public java.nio.file.Path renderPdf(JasperReport report, Map<String,Object> parameters, Collection<Map<String,Object>> records, UUID documentId) throws Exception {
        JRMapCollectionDataSource ds = new JRMapCollectionDataSource(records == null ? Collections.emptyList() : records);
        JasperPrint jasperPrint = JasperFillManager.fillReport(report, parameters == null ? new HashMap<>() : parameters, ds);
        byte[] bytes = JasperExportManager.exportReportToPdf(jasperPrint);
        // store file locally
        java.nio.file.Path out = java.nio.file.Path.of("generated", documentId.toString() + ".pdf");
        java.nio.file.Files.createDirectories(out.getParent());
        java.nio.file.Files.write(out, bytes);
        return out;
    }
}
