package com.dharmesh.invoice.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Enables population of {@code @CreatedDate}/{@code @LastModifiedDate} audit columns. */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
public class JpaConfig {}
