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

/**
 * Row bean for JRDataSource when printing prepaid-token "ficha" tickets --
 * the bean-backed replacement for the Excel-backed fichas.jrxml/fichas
 * protudec.jrxml templates. Mirrors the role {@code LabelRow} plays for
 * participant labels.
 *
 * @author Gerardo Esteban Tasistro Giubetic
 */
public class TicketBean {

	private String bib;
	private String chipId;
	private String prepaidToken;

	public TicketBean() {
		super();
	}

	/**
	 * @return the bib
	 */
	public String getBib() {
		return bib;
	}

	/**
	 * @param bib the bib to set
	 */
	public void setBib(String bib) {
		this.bib = bib;
	}

	/**
	 * @return the chipId
	 */
	public String getChipId() {
		return chipId;
	}

	/**
	 * @param chipId the chipId to set
	 */
	public void setChipId(String chipId) {
		this.chipId = chipId;
	}

	/**
	 * @return the prepaidToken
	 */
	public String getPrepaidToken() {
		return prepaidToken;
	}

	/**
	 * @param prepaidToken the prepaidToken to set
	 */
	public void setPrepaidToken(String prepaidToken) {
		this.prepaidToken = prepaidToken;
	}

}
