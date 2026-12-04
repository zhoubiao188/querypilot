package com.querypilot.config;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
public class DataSourceConfig {

    /**
     * 管理连接：只用于初始化、Schema 元数据读取和审计写入。
     * 模型生成的 SQL 永远不会走这个连接。
     */
    @Bean
    public JdbcTemplate adminJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * 只读连接：使用 H2 中仅有 SELECT 权限的 reader 账号。
     * 即使 AST 门禁被绕过，数据库权限也会拒绝写操作。
     */
    @Bean
    public JdbcTemplate readerJdbcTemplate(DataSourceProperties properties, AppProperties appProperties) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName(properties.getDriverClassName());
        // DB_CLOSE_DELAY / DB_CLOSE_ON_EXIT 是建库参数，普通 reader 账号带上会报
        // “Admin rights are required”。数据库已经由管理连接创建，只读连接用同一库名即可。
        String readerUrl = properties.getUrl() == null ? "" : properties.getUrl()
                .replaceAll(";DB_CLOSE_DELAY=[^;]*", "")
                .replaceAll(";DB_CLOSE_ON_EXIT=[^;]*", "");
        dataSource.setUrl(readerUrl);
        dataSource.setUsername(appProperties.getReaderUsername());
        dataSource.setPassword(appProperties.getReaderPassword());

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.setQueryTimeout(appProperties.getQueryTimeoutSeconds());
        return jdbcTemplate;
    }
}
