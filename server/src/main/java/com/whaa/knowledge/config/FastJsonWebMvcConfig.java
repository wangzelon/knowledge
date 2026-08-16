package com.whaa.knowledge.config;

import com.alibaba.fastjson2.support.config.FastJsonConfig;
import com.alibaba.fastjson2.support.spring6.http.converter.FastJsonHttpMessageConverter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurationSupport;

@Configuration
public class FastJsonWebMvcConfig extends WebMvcConfigurationSupport {
  @Override
  protected void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
    FastJsonHttpMessageConverter converter = new FastJsonHttpMessageConverter();
    FastJsonConfig config = new FastJsonConfig();
    config.setCharset(StandardCharsets.UTF_8);
    config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    converter.setFastJsonConfig(config);
    converter.setSupportedMediaTypes(List.of(
        MediaType.APPLICATION_JSON,
        MediaType.parseMediaType("application/*+json")
    ));
    builder.withJsonConverter(converter);
  }
}
