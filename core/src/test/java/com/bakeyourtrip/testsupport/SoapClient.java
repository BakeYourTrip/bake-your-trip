package com.bakeyourtrip.testsupport;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;

/** Posts SOAP 1.1 envelopes to a running application and reads the answers. */
public class SoapClient {

    public static final String USER = "INTG01";
    public static final String PASSWORD = "intg01-dev";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String base;

    public SoapClient(int port) {
        this.base = "http://localhost:" + port;
    }

    public record Answer(int status, String body) {

        public String text(String localName) {
            return xpath("string((//*[local-name()='" + localName + "'])[1])");
        }

        public int count(String localName) {
            return ((Number) xpath("count(//*[local-name()='" + localName + "'])", XPathConstants.NUMBER)).intValue();
        }

        public String xpath(String expression) {
            return (String) xpath(expression, XPathConstants.STRING);
        }

        private Object xpath(String expression, javax.xml.namespace.QName type) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setNamespaceAware(true);
                Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
                return XPathFactory.newInstance().newXPath().evaluate(expression, doc, type);
            } catch (Exception e) {
                throw new IllegalStateException("not XML: " + body, e);
            }
        }
    }

    public static String envelope(String user, String password, String body) {
        String header = user == null ? "" : """
                <soap:Header><wsse:Security><wsse:UsernameToken>
                  <wsse:Username>%s</wsse:Username>
                  <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordText">%s</wsse:Password>
                </wsse:UsernameToken></wsse:Security></soap:Header>
                """.formatted(user, password);
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:b="urn:byt:core:v1"
                               xmlns:wsse="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd">
                %s<soap:Body>%s</soap:Body></soap:Envelope>
                """.formatted(header, body);
    }

    /** Calls with the integration user. */
    public Answer call(String body) {
        return post(envelope(USER, PASSWORD, body));
    }

    public Answer post(String envelope) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/ws"))
                    .header("Content-Type", "text/xml; charset=utf-8")
                    .header("SOAPAction", "\"\"")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(envelope)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            return new Answer(response.statusCode(), response.body());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public Answer get(String path) {
        try {
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Answer(response.statusCode(), response.body());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
