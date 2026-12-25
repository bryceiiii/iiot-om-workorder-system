package com.wzut.iiot.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI / Swagger UI 配置（支持右上角 Authorize 填入 Bearer JWT）
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI iiotOpenApi() {
        final String securitySchemeName = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("工业设备智能运维与工单管理系统 API 文档")
                        .description("温州理工学院《工业互联网应用系统后端技术》课程设计 - Spring Boot 3.x + RBAC + JWT + 跨角色工单流转")
                        .version("1.0.0")
                        .contact(new Contact().name("曾聪 (24219144111)").email("3512145578@qq.com")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
