package com.tiempometa.printer;

import static org.junit.Assert.assertNotNull;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Map;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JasperReport;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class DefaultJrxmlCompilerTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String MINIMAL_JRXML = "/minimal.jrxml";

    private Report reportWithTemplate(String template) {
        return new Report() {
            @Override public String getTemplate() { return template; }
            @Override public JRDataSource getDataSource() { return null; }
            @Override public Map<String, Object> getParamMap() { return Collections.emptyMap(); }
            @Override public InputStream getReportInputStream() throws FileNotFoundException { return null; }
        };
    }

    private InputStream minimalStream() {
        return getClass().getResourceAsStream(MINIMAL_JRXML);
    }

    @Test
    public void compilesFromFileWhenTemplateExistsOnDisk() throws Exception {
        File jrxml = tmp.newFile("test.jrxml");
        try (InputStream in = minimalStream(); OutputStream out = new FileOutputStream(jrxml)) {
            in.transferTo(out);
        }
        // fallback stream is null — proves the file path was taken, not the stream
        JasperReport result = new DefaultJrxmlCompiler().compile(reportWithTemplate(jrxml.getAbsolutePath()), null);
        assertNotNull(result);
    }

    @Test
    public void compilesFromStreamWhenTemplateIsClasspathResource() throws Exception {
        // classpath path does not exist as a file on disk — must fall back to stream
        JasperReport result = new DefaultJrxmlCompiler().compile(reportWithTemplate(MINIMAL_JRXML), minimalStream());
        assertNotNull(result);
    }

    @Test
    public void compilesFromStreamWhenTemplateIsNull() throws Exception {
        JasperReport result = new DefaultJrxmlCompiler().compile(reportWithTemplate(null), minimalStream());
        assertNotNull(result);
    }

    @Test
    public void compilesFromStreamWhenTemplatePathDoesNotExist() throws Exception {
        JasperReport result = new DefaultJrxmlCompiler().compile(
                reportWithTemplate("/no/such/file.jrxml"), minimalStream());
        assertNotNull(result);
    }
}
