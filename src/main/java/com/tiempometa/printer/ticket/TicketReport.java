/*
 * Copyright (c) 2019 Gerardo Esteban Tasistro Giubetic
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the
 * "Software"), to deal in the Software without restriction, including
 * without limitation the rights to use, copy, modify, merge, publish,
 * distribute, sublicense, and/or sell copies of the Software, and to
 * permit persons to whom the Software is furnished to do so, subject to
 * the following conditions:
 *
 * The above copyright notice and this permission notice shall be
 * included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
 * LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION
 * OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 */
package com.tiempometa.printer.ticket;

import java.awt.Image;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

import com.tiempometa.printer.Report;

/**
 * Implementation of {@link Report} for printing prepaid-token "ficha"
 * tickets. Mirrors the role {@code LabelReport} plays for participant labels.
 *
 * @author Gerardo Esteban Tasistro Giubetic
 */
public class TicketReport implements Report {

	private String template;
	private File templateFile;
	private List<TicketBean> rows = new ArrayList<TicketBean>();
	private String eventTitle;
	private Image eventImage;
	private String eventPrice;
	private String customMessage;

	public TicketReport(String template, List<TicketBean> rows) {
		this.template = template;
		this.rows = rows;
	}

	public TicketReport(File templateFile, List<TicketBean> rows) {
		this.templateFile = templateFile;
		this.rows = rows;
	}

	@Override
	public InputStream getReportInputStream() throws FileNotFoundException {
		if (templateFile == null) {
			return TicketReport.class.getResourceAsStream(template);
		}
		return new FileInputStream(templateFile);
	}

	@Override
	public String getTemplate() {
		return template;
	}

	public void setTemplate(String template) {
		this.template = template;
	}

	@Override
	public JRDataSource getDataSource() {
		return new JRBeanCollectionDataSource(rows);
	}

	@Override
	public Map<String, Object> getParamMap() {
		Map<String, Object> paramMap = new HashMap<String, Object>();
		paramMap.put("EVENT_TITLE", eventTitle);
		paramMap.put("EVENT_IMAGE", eventImage);
		paramMap.put("EVENT_PRICE", eventPrice);
		paramMap.put("CUSTOM_MESSAGE", customMessage);
		return paramMap;
	}

	public List<TicketBean> getRows() {
		return rows;
	}

	public void setRows(List<TicketBean> rows) {
		this.rows = rows;
	}

	public File getTemplateFile() {
		return templateFile;
	}

	public void setTemplateFile(File templateFile) {
		this.templateFile = templateFile;
	}

	public String getEventTitle() {
		return eventTitle;
	}

	public void setEventTitle(String eventTitle) {
		this.eventTitle = eventTitle;
	}

	public Image getEventImage() {
		return eventImage;
	}

	public void setEventImage(Image eventImage) {
		this.eventImage = eventImage;
	}

	public String getEventPrice() {
		return eventPrice;
	}

	public void setEventPrice(String eventPrice) {
		this.eventPrice = eventPrice;
	}

	public String getCustomMessage() {
		return customMessage;
	}

	public void setCustomMessage(String customMessage) {
		this.customMessage = customMessage;
	}

}
