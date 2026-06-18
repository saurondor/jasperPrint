package com.tiempometa.printer;

import java.io.InputStream;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperReport;

public interface JrxmlCompiler {
    JasperReport compile(Report report, InputStream fallbackStream) throws JRException;
}
