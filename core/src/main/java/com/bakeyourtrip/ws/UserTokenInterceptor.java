package com.bakeyourtrip.ws;

import java.util.Locale;

import javax.xml.namespace.QName;

import org.springframework.ws.context.MessageContext;
import org.springframework.ws.soap.SoapBody;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.security.WsSecurityValidationException;
import org.springframework.ws.soap.security.wss4j2.Wss4jSecurityInterceptor;

/** UsernameToken validation that answers failures with a client fault naming {@code wsse:FailedAuthentication}. */
public class UserTokenInterceptor extends Wss4jSecurityInterceptor {

    static final String WSSE_NS = "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd";

    @Override
    protected boolean handleValidationException(WsSecurityValidationException ex, MessageContext messageContext) {
        SoapBody body = ((SoapMessage) messageContext.getResponse()).getSoapBody();
        SoapFault fault = body.addClientOrSenderFault("wsse:FailedAuthentication: the security token could not be authenticated",
                Locale.ENGLISH);
        fault.addFaultDetail().addFaultDetailElement(new QName(WSSE_NS, "FailedAuthentication", "wsse"));
        return false;
    }
}
