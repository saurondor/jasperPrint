package com.tiempometa.printer;

import java.io.File;
import java.io.InputStream;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;

public class DefaultJrxmlCompiler implements JrxmlCompiler {

    @Override
    public JasperReport compile(Report report, InputStream fallbackStream) throws JRException {
        String template = report.getTemplate();
        if (template != null && new File(template).exists()) {
            return JasperCompileManager.compileReport(template);
        }
        return JasperCompileManager.compileReport(fallbackStream);
    }
}
