/*
 * Copyright (c) 2026 Gerardo Esteban Tasistro Giubetic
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
package com.tiempometa.printer;

/**
 * Thrown by {@link JrxmlGuard} when a JRXML file fails validation --
 * either its XML structure references something outside the known-safe
 * vocabulary, or one of its expressions contains a disallowed
 * construct. The message is meant to be shown directly to whoever
 * submitted the file (an operator picking a local file today, an
 * organizer submitting one over the web eventually), so it should stay
 * specific and actionable, not a generic failure notice.
 *
 * @author Gerardo Esteban Tasistro Giubetic
 *
 */
public class JrxmlValidationException extends Exception {

	private static final long serialVersionUID = 1L;

	public JrxmlValidationException(String message) {
		super(message);
	}

	public JrxmlValidationException(String message, Throwable cause) {
		super(message, cause);
	}

}
