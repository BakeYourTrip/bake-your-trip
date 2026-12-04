package com.bakeyourtrip.ws;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.ws.gen.FrPaise;
import com.bakeyourtrip.ws.gen.PyPaise;
import com.bakeyourtrip.ws.gen.RfPaise;
import com.bakeyourtrip.ws.gen.RiPaise;

/** Shared helpers for the SOAP services: result codes, wire formats for amounts and times, hub error mapping. */
public final class Soap {

    public static final String OK = "S";
    public static final String WARN = "W";
    public static final String ERR = "E";

    public static final String PNR_NOT_FOUND = "RF-101";
    public static final String NOT_REFUNDABLE = "RF-104";
    public static final String DUPLICATE_REF = "RF-109";
    public static final String PARTIAL = "RF-117";
    public static final String AIRLINE_REJECTED = "RF-120";
    public static final String AIRLINE_UNAVAILABLE = "RF-130";
    public static final String NO_FARE_RULE = "FR-201";
    public static final String ALREADY_CANCELLED = "CX-301";
    public static final String NO_AVAILABILITY = "RI-401";
    public static final String NO_PAYMENTS = "PY-501";

    private static final DatatypeFactory DATATYPES = datatypes();
    private static final Pattern TICKET = Pattern.compile("[0-9]{13,14}");

    private Soap() {
    }

    private static DatatypeFactory datatypes() {
        try {
            return DatatypeFactory.newInstance();
        } catch (DatatypeConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String pnr(String raw) {
        return raw == null ? null : raw.trim().toUpperCase();
    }

    public static XMLGregorianCalendar dateTime(LocalDateTime local) {
        return local == null ? null : DATATYPES.newXMLGregorianCalendar(Times.iso(local));
    }

    public static XMLGregorianCalendar date(LocalDate date) {
        return date == null ? null : DATATYPES.newXMLGregorianCalendar(date.toString());
    }

    public static LocalDate localDate(XMLGregorianCalendar calendar) {
        return LocalDate.of(calendar.getYear(), calendar.getMonth(), calendar.getDay());
    }

    public static RfPaise refundPaise(long paise) {
        RfPaise p = new RfPaise();
        p.setValue(paise);
        p.setCur("INR");
        return p;
    }

    public static FrPaise fareRulePaise(long paise) {
        FrPaise p = new FrPaise();
        p.setValue(paise);
        p.setCur("INR");
        return p;
    }

    public static RiPaise reissuePaise(long paise) {
        RiPaise p = new RiPaise();
        p.setValue(paise);
        p.setCur("INR");
        return p;
    }

    public static PyPaise paymentPaise(long paise) {
        PyPaise p = new PyPaise();
        p.setValue(paise);
        p.setCur("INR");
        return p;
    }

    /** The business error code for a failed airline hub call. */
    public static String hubCode(RuntimeException failure) {
        if (failure instanceof HubRejectedException) {
            return AIRLINE_REJECTED;
        }
        return AIRLINE_UNAVAILABLE;
    }

    public static String hubText(RuntimeException failure) {
        if (failure instanceof HubUnavailableException) {
            return "AIRLINE UNAVAILABLE";
        }
        String message = failure.getMessage();
        return message == null || message.isBlank() ? "AIRLINE REJECTED" : "AIRLINE REJECTED " + message;
    }

    /** A new ticket number reported by the hub, or null when the reference is not one. */
    public static String ticketNo(String reference) {
        return reference != null && TICKET.matcher(reference.trim()).matches() ? reference.trim() : null;
    }
}
