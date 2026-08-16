package com.tiempometa.printer;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class JrxmlGuardTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    // Real templates currently used by saturnPandora/saturnJasperPrint --
    // copied in verbatim, not hand-written samples. The whole point of
    // testing against these first is to prove the guard doesn't reject
    // legitimate, currently-shipping templates before it's ever trusted
    // to guard a real file-load dialog. See doc/CERTIFICATE_JASPER_MIGRATION.md
    // (tiempoMeta_web) for why this ordering matters.
    @Test
    public void realWorldTemplatesAllPassValidation() throws Exception {
        Path samplesDir = Paths.get(getClass().getResource("/real_samples").toURI());
        try (Stream<Path> files = Files.list(samplesDir)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".jrxml")).toArray(Path[]::new)) {
                try {
                    JrxmlGuard.validate(path.toFile());
                } catch (JrxmlValidationException e) {
                    fail("Real template " + path.getFileName() + " was wrongly rejected: " + e.getMessage());
                }
            }
        }
    }

    @Test
    public void minimalTemplateWithNoExpressionsPasses() throws Exception {
        JrxmlGuard.validate(resourceToFile("/minimal.jrxml", "minimal.jrxml"));
    }

    @Test
    public void rejectsProcessBuilderInExpression() throws Exception {
        File jrxml = writeJrxmlWithExpression("new ProcessBuilder(\"cmd\").start()");
        JrxmlValidationException e = assertThrows(JrxmlValidationException.class,
                () -> JrxmlGuard.validate(jrxml));
        assertTrue(e.getMessage().contains("no permitida"));
    }

    @Test
    public void rejectsRuntimeExec() throws Exception {
        File jrxml = writeJrxmlWithExpression("Runtime.getRuntime().exec(\"cmd\")");
        assertThrows(JrxmlValidationException.class, () -> JrxmlGuard.validate(jrxml));
    }

    @Test
    public void rejectsReflectionViaClassForName() throws Exception {
        File jrxml = writeJrxmlWithExpression("Class.forName(\"java.lang.Runtime\")");
        assertThrows(JrxmlValidationException.class, () -> JrxmlGuard.validate(jrxml));
    }

    @Test
    public void rejectsSystemUsage() throws Exception {
        File jrxml = writeJrxmlWithExpression("System.getenv(\"AWS_SECRET_ACCESS_KEY\")");
        assertThrows(JrxmlValidationException.class, () -> JrxmlGuard.validate(jrxml));
    }

    @Test
    public void rejectsSubreportElement() throws Exception {
        String jrxml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" "
                + "name=\"malicious\" pageWidth=\"100\" pageHeight=\"100\">"
                + "<detail><band height=\"10\">"
                + "<subreport><reportElement x=\"0\" y=\"0\" width=\"10\" height=\"10\"/>"
                + "<subreportExpression><![CDATA[\"/etc/passwd\"]]></subreportExpression>"
                + "</subreport>"
                + "</band></detail></jasperReport>";
        File file = writeString(jrxml);
        JrxmlValidationException e = assertThrows(JrxmlValidationException.class,
                () -> JrxmlGuard.validate(file));
        assertTrue(e.getMessage().contains("subreport"));
    }

    @Test
    public void rejectsImportDeclaration() throws Exception {
        String jrxml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" "
                + "name=\"malicious\" pageWidth=\"100\" pageHeight=\"100\">"
                + "<import value=\"java.io.*\"/>"
                + "<detail><band height=\"10\"/></detail></jasperReport>";
        File file = writeString(jrxml);
        JrxmlValidationException e = assertThrows(JrxmlValidationException.class,
                () -> JrxmlGuard.validate(file));
        assertTrue(e.getMessage().contains("import"));
    }

    @Test
    public void rejectsDisallowedFieldClassType() throws Exception {
        String jrxml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" "
                + "name=\"malicious\" pageWidth=\"100\" pageHeight=\"100\">"
                + "<field name=\"evil\" class=\"java.io.File\"/>"
                + "<detail><band height=\"10\"/></detail></jasperReport>";
        File file = writeString(jrxml);
        assertThrows(JrxmlValidationException.class, () -> JrxmlGuard.validate(file));
    }

    // A real, common pattern from the actual templates -- Integer boxing/
    // comparison methods -- must NOT be flagged. This is exactly the kind
    // of false positive the "test against real templates first" plan is
    // meant to catch before it reaches a real operator.
    @Test
    public void allowsCommonIntegerBoxingAndComparisonPatterns() throws Exception {
        File jrxml = writeJrxmlWithExpression("$P{RESULT_REPORT_PRINT_MODE}.equals(Integer.valueOf(1))");
        JrxmlGuard.validate(jrxml);
    }

    @Test
    public void allowsStringConcatenationOfParameters() throws Exception {
        File jrxml = writeJrxmlWithExpression("\"Fecha de impresión\\n\"+$P{REPORT_PRINT_TIME}");
        JrxmlGuard.validate(jrxml);
    }

    @Test
    public void rejectsExternalEntityInsteadOfResolvingIt() throws Exception {
        String jrxml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<!DOCTYPE jasperReport [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]>"
                + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" "
                + "name=\"&xxe;\" pageWidth=\"100\" pageHeight=\"100\">"
                + "<detail><band height=\"10\"/></detail></jasperReport>";
        File file = writeString(jrxml);
        assertThrows(JrxmlValidationException.class, () -> JrxmlGuard.validate(file));
    }

    private File writeJrxmlWithExpression(String expression) throws IOException {
        String jrxml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" "
                + "name=\"probe\" pageWidth=\"200\" pageHeight=\"100\">"
                + "<parameter name=\"RESULT_REPORT_PRINT_MODE\" class=\"java.lang.Integer\"/>"
                + "<parameter name=\"REPORT_PRINT_TIME\" class=\"java.lang.String\"/>"
                + "<title><band height=\"20\"><textField><reportElement x=\"0\" y=\"0\" width=\"100\" height=\"20\"/>"
                + "<textFieldExpression><![CDATA[" + expression + "]]></textFieldExpression>"
                + "</textField></band></title>"
                + "<detail><band height=\"10\"/></detail></jasperReport>";
        return writeString(jrxml);
    }

    private File writeString(String content) throws IOException {
        File file = tmp.newFile("probe.jrxml");
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes("UTF-8"));
        }
        return file;
    }

    private File resourceToFile(String resourcePath, String destName) throws IOException {
        File file = tmp.newFile(destName);
        try (InputStream in = getClass().getResourceAsStream(resourcePath);
             OutputStream out = new FileOutputStream(file)) {
            in.transferTo(out);
        }
        return file;
    }
}
