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

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Validates a JRXML file before it is ever handed to
 * {@code JasperCompileManager}. JasperReports report expressions are
 * real Java (or Groovy) that gets compiled and executed -- unlike
 * Liquid, which is safe by design, a JRXML file is not inert data.
 * This is deliberately a denylist heuristic, not a sandbox: it rejects
 * the obvious, known-dangerous constructs and gives a clear,
 * actionable reason back to whoever submitted the file. It will not
 * stop a sufficiently determined, sophisticated attacker -- see
 * doc/CERTIFICATE_JASPER_MIGRATION.md (tiempoMeta_web) for the fuller
 * write-up of what this is and is not, and why this is the deliberate
 * v1 scope rather than a gap.
 * <p>
 * First used from {@code JTemplateConfig}'s custom-template dialog in
 * saturnPandora, where the audience is a local, trusted, desktop
 * operator picking a file from disk -- not the open internet. That is
 * why a failed validation here is reported back immediately with no
 * human-approval gate. The same reasoning does not automatically carry
 * over to a future web-facing, organizer-submitted upload path; that
 * decision is deliberately deferred until there is real usage data
 * from this simpler version to inform it.
 *
 * @author Gerardo Esteban Tasistro Giubetic
 *
 */
public final class JrxmlGuard {

	private static final Logger logger = LogManager.getLogger(JrxmlGuard.class);

	// JasperReports' own JRXML schema names essentially every
	// expression-bearing element "...Expression" (textFieldExpression,
	// imageExpression, printWhenExpression, variableExpression,
	// defaultValueExpression, groupExpression, hyperlinkReferenceExpression,
	// and others). Matching on that suffix rather than a hand-maintained
	// list of tag names means a legitimate element type this class'
	// author didn't think of still gets scanned, instead of silently
	// passing through unchecked.
	private static final String EXPRESSION_ELEMENT_SUFFIX = "Expression";

	// Element types that introduce their own nested compile/resource
	// concerns this guard does not (yet) validate -- rejected outright
	// rather than partially/incorrectly validated. <import> is here
	// because a declared import (e.g. java.io.*) would let an
	// expression reference a dangerous class by its short name,
	// bypassing the fully-qualified-name checks below entirely.
	// <componentElement> is NOT here -- it's how JasperReports' own
	// built-in List/Table components are wrapped (confirmed real usage:
	// splits tables via <jr:list>), not exclusively a third-party
	// extension point. See ALLOWED_COMPONENT_NAMESPACES below instead.
	private static final Set<String> DISALLOWED_ELEMENTS = new HashSet<>(Arrays.asList(
			"subreport", "import"));

	// componentElement children are namespaced by whichever component
	// library implements them -- JasperReports' own core List/Table
	// components use the "components" namespace below. A custom/
	// third-party component would use a different one, and *that* is a
	// real code-loading concern (an arbitrary component implementation
	// class gets instantiated at fill time) worth rejecting. The base
	// "jasperreports" namespace (no "/components" suffix) is also
	// allowed here -- every componentElement has a plain <reportElement>
	// child in that namespace regardless of which component it wraps,
	// that's structural, not a component implementation.
	private static final Set<String> ALLOWED_COMPONENT_NAMESPACES = new HashSet<>(Arrays.asList(
			"http://jasperreports.sourceforge.net/jasperreports",
			"http://jasperreports.sourceforge.net/jasperreports/components"));

	// class="..." on <field>/<parameter>/<variable> declarations --
	// only real, observed-safe types are allowed. byte[] is included
	// deliberately: the planned Lambda-side rendering path passes a
	// fetched background image in as a byte[] parameter rather than
	// letting Jasper fetch a URL itself (see the doc), so templates
	// built against that design legitimately need it.
	private static final Set<String> ALLOWED_CLASS_TYPES = new HashSet<>(Arrays.asList(
			"java.lang.String", "java.lang.Integer", "java.lang.Long", "java.lang.Short",
			"java.lang.Byte", "java.lang.Double", "java.lang.Float", "java.lang.Boolean",
			"java.lang.Character", "java.lang.Object", "java.lang.Class",
			"java.util.Date", "java.sql.Date", "java.sql.Timestamp",
			"java.math.BigDecimal", "java.math.BigInteger",
			"java.util.List", "java.util.Map", "java.util.Collection",
			"java.awt.Image",
			"net.sf.jasperreports.engine.JRDataSource",
			"net.sf.jasperreports.engine.data.JRBeanCollectionDataSource",
			"byte[]"));

	// Denylist over expression text content. Deliberately conservative
	// (a real Java/Groovy parser would catch far more, and far more
	// reliably -- see Option 3 in the doc) but every one of these is a
	// well-known building block of real exploits against report/template
	// engines: process execution, reflection, classloading, filesystem
	// and network access outside the app's own controlled image-fetch
	// path, and JVM introspection/teardown.
	private static final List<Pattern> DENYLIST_PATTERNS = Arrays.asList(
			Pattern.compile("\\bnew\\s+\\w"),
			Pattern.compile("\\bRuntime\\b"),
			Pattern.compile("\\bProcessBuilder\\b"),
			Pattern.compile("\\bexec\\s*\\("),
			Pattern.compile("\\bClass\\s*\\.\\s*forName\\b"),
			Pattern.compile("\\.getClass\\s*\\("),
			Pattern.compile("\\.class\\b"),
			Pattern.compile("\\breflect\\b"),
			Pattern.compile("\\bClassLoader\\b"),
			Pattern.compile("\\bThread\\b"),
			Pattern.compile("\\bSystem\\s*\\."),
			Pattern.compile("\\bjava\\.io\\.File\\b"),
			Pattern.compile("\\bjava\\.nio\\.file\\b"),
			Pattern.compile("\\bjava\\.net\\."),
			Pattern.compile("\\bScriptEngine\\b"));

	private JrxmlGuard() {
	}

	/**
	 * Validates a JRXML file. Returns normally if the file passes; throws
	 * with a specific, user-facing reason otherwise. Every call is logged
	 * -- pass or fail -- so real-world expression/structure patterns from
	 * legitimate templates accumulate as data, informing the stricter
	 * validator a future web-facing upload path will need.
	 *
	 * @param jrxmlFile the JRXML source file to validate
	 * @throws JrxmlValidationException if the file fails validation, with
	 *         a message describing exactly what was rejected and why
	 */
	public static void validate(File jrxmlFile) throws JrxmlValidationException {
		Document document = parse(jrxmlFile);

		checkDisallowedElements(document, jrxmlFile);
		checkComponentNamespaces(document, jrxmlFile);
		checkFieldParameterVariableTypes(document, jrxmlFile);
		checkExpressions(document, jrxmlFile);

		logger.info("JrxmlGuard: {} passed validation", jrxmlFile.getAbsolutePath());
	}

	private static Document parse(File jrxmlFile) throws JrxmlValidationException {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			// XXE hardening: this is now untrusted XML input, not a
			// developer-authored resource bundled with the app. Disable
			// DOCTYPE declarations entirely (also closes off billion-laughs
			// style entity-expansion denial of service) and, redundantly,
			// disable external general/parameter entity resolution in case
			// a parser implementation ignores the DOCTYPE-disallow feature.
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
			factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
			factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
			factory.setXIncludeAware(false);
			factory.setExpandEntityReferences(false);
			// componentElement children (e.g. <jr:list>) are only
			// distinguishable from a custom/third-party component by
			// namespace URI -- without this, getNamespaceURI() always
			// returns null and that check can't work at all.
			factory.setNamespaceAware(true);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

			DocumentBuilder builder = factory.newDocumentBuilder();
			return builder.parse(jrxmlFile);
		} catch (Exception e) {
			logger.warn("JrxmlGuard: {} failed to parse as XML: {}", jrxmlFile.getAbsolutePath(), e.getMessage());
			throw new JrxmlValidationException(
					"El archivo no es un JRXML válido: " + e.getMessage(), e);
		}
	}

	private static void checkDisallowedElements(Document document, File jrxmlFile) throws JrxmlValidationException {
		for (String tagName : DISALLOWED_ELEMENTS) {
			NodeList matches = document.getElementsByTagName(tagName);
			if (matches.getLength() > 0) {
				fail(jrxmlFile, "El templete usa un elemento no permitido: <" + tagName + ">");
			}
		}
	}

	private static void checkComponentNamespaces(Document document, File jrxmlFile) throws JrxmlValidationException {
		NodeList componentElements = document.getElementsByTagName("componentElement");
		for (int i = 0; i < componentElements.getLength(); i++) {
			Element componentElement = (Element) componentElements.item(i);
			NodeList children = componentElement.getChildNodes();
			for (int j = 0; j < children.getLength(); j++) {
				Node child = children.item(j);
				if (child.getNodeType() != Node.ELEMENT_NODE) {
					continue;
				}
				String namespace = child.getNamespaceURI();
				if (namespace == null || !ALLOWED_COMPONENT_NAMESPACES.contains(namespace)) {
					fail(jrxmlFile, "El componente <" + child.getLocalName() + "> (namespace '" + namespace
							+ "') no está permitido -- solo se permiten los componentes propios de JasperReports");
				}
			}
		}
	}

	private static void checkFieldParameterVariableTypes(Document document, File jrxmlFile)
			throws JrxmlValidationException {
		for (String tagName : Arrays.asList("field", "parameter", "variable")) {
			NodeList elements = document.getElementsByTagName(tagName);
			for (int i = 0; i < elements.getLength(); i++) {
				Element element = (Element) elements.item(i);
				String classAttr = attributeOrNull(element, "class");
				if (classAttr != null && !ALLOWED_CLASS_TYPES.contains(classAttr)) {
					fail(jrxmlFile, "El tipo '" + classAttr + "' en <" + tagName + " name=\""
							+ attributeOrNull(element, "name") + "\"> no está permitido");
				}
			}
		}
	}

	private static void checkExpressions(Document document, File jrxmlFile) throws JrxmlValidationException {
		NodeList allElements = document.getElementsByTagName("*");
		for (int i = 0; i < allElements.getLength(); i++) {
			Node node = allElements.item(i);
			String localName = node.getLocalName() != null ? node.getLocalName() : node.getNodeName();
			if (localName == null || !localName.endsWith(EXPRESSION_ELEMENT_SUFFIX)) {
				continue;
			}
			String expressionText = node.getTextContent();
			if (expressionText == null || expressionText.trim().isEmpty()) {
				continue;
			}
			for (Pattern pattern : DENYLIST_PATTERNS) {
				if (pattern.matcher(expressionText).find()) {
					fail(jrxmlFile, "La expresión en <" + localName + "> contiene una construcción no permitida ("
							+ pattern.pattern() + "): " + expressionText.trim());
				}
			}
		}
	}

	private static String attributeOrNull(Element element, String attributeName) {
		NamedNodeMap attributes = element.getAttributes();
		Node attributeNode = attributes.getNamedItem(attributeName);
		return attributeNode != null ? attributeNode.getNodeValue() : null;
	}

	private static void fail(File jrxmlFile, String reason) throws JrxmlValidationException {
		logger.warn("JrxmlGuard: {} rejected -- {}", jrxmlFile.getAbsolutePath(), reason);
		throw new JrxmlValidationException(reason);
	}

}
