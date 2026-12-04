package com.bakeyourtrip.ws;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurerAdapter;
import org.springframework.ws.server.EndpointInterceptor;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadValidatingInterceptor;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;

/** SOAP 1.1 endpoint at {@code /ws}: contract-first services, WS-Security user tokens, WSDLs at {@code /ws/{Service}.wsdl}. */
@EnableWs
@Configuration
public class WsConfig extends WsConfigurerAdapter {

    public static final String NAMESPACE = "urn:byt:core:v1";

    private final UserTokenInterceptor userTokenInterceptor;
    private final PayloadValidatingInterceptor payloadValidator;

    public WsConfig(UserTokenInterceptor userTokenInterceptor, PayloadValidatingInterceptor payloadValidator) {
        this.userTokenInterceptor = userTokenInterceptor;
        this.payloadValidator = payloadValidator;
    }

    @Override
    public void addInterceptors(List<EndpointInterceptor> interceptors) {
        interceptors.add(userTokenInterceptor);
        interceptors.add(payloadValidator);
    }

    @Bean
    ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        ServletRegistrationBean<MessageDispatcherServlet> registration = new ServletRegistrationBean<>(servlet, "/ws/*");
        registration.setName("messageDispatcherServlet");
        registration.setLoadOnStartup(1);
        return registration;
    }

    @Bean(name = "RefundService")
    DefaultWsdl11Definition refundService() {
        return wsdl("RefundService");
    }

    @Bean(name = "FareRuleService")
    DefaultWsdl11Definition fareRuleService() {
        return wsdl("FareRuleService");
    }

    @Bean(name = "CancellationService")
    DefaultWsdl11Definition cancellationService() {
        return wsdl("CancellationService");
    }

    @Bean(name = "ReissueService")
    DefaultWsdl11Definition reissueService() {
        return wsdl("ReissueService");
    }

    @Bean(name = "PaymentService")
    DefaultWsdl11Definition paymentService() {
        return wsdl("PaymentService");
    }

    private static DefaultWsdl11Definition wsdl(String service) {
        SimpleXsdSchema schema = new SimpleXsdSchema(new ClassPathResource("xsd/" + service + ".xsd"));
        try {
            schema.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("cannot read the schema of " + service, e);
        }
        DefaultWsdl11Definition definition = new DefaultWsdl11Definition();
        definition.setPortTypeName(service + "Port");
        definition.setServiceName(service);
        definition.setLocationUri("/ws");
        definition.setTargetNamespace(NAMESPACE);
        definition.setRequestSuffix("Rq");
        definition.setResponseSuffix("Rs");
        definition.setSchema(schema);
        return definition;
    }

    @Bean
    SoapWorkerPool soapWorkerPool(@Value("${byt.ws.pool-size:4}") int poolSize,
            @Value("${byt.ws.queue-capacity:50}") int queueCapacity) {
        return new SoapWorkerPool(poolSize, queueCapacity);
    }

    @Bean
    FilterRegistrationBean<SoapPoolFilter> soapPoolFilter(SoapWorkerPool pool) {
        FilterRegistrationBean<SoapPoolFilter> registration = new FilterRegistrationBean<>(new SoapPoolFilter(pool));
        registration.addUrlPatterns("/ws/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }
}
