package com.bakeyourtrip.ws;

import org.apache.wss4j.dom.WSConstants;
import org.apache.wss4j.dom.engine.WSSConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadValidatingInterceptor;

/** Request checks for the SOAP endpoint: user token first, then the schema. */
@Configuration
public class WsInterceptorConfig {

    @Bean
    UserTokenInterceptor userTokenInterceptor(JdbcTemplate jdbc, PasswordEncoder encoder) {
        UserTokenInterceptor interceptor = new UserTokenInterceptor();
        interceptor.setValidationActions("UsernameToken");
        interceptor.setBspCompliant(false);
        interceptor.setValidationCallbackHandler(callbacks -> {
            // passwords are checked by WsUserValidator against the stored hash, so no handler is asked for one
        });
        WSSConfig config = WSSConfig.getNewInstance();
        config.setValidator(WSConstants.USERNAME_TOKEN, new WsUserValidator(jdbc, encoder));
        interceptor.setWssConfig(config);
        return interceptor;
    }

    @Bean
    PayloadValidatingInterceptor payloadValidator() {
        PayloadValidatingInterceptor validator = new PayloadValidatingInterceptor();
        validator.setSchema(new ClassPathResource("xsd/Contracts.xsd"));
        validator.setValidateRequest(true);
        validator.setValidateResponse(false);
        return validator;
    }
}
