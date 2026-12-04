package com.querypilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** 演示模式：使用确定性脚本生成 SQL，不调用大模型。 */
    private boolean demoMode = true;

    /** 生成 -> 门禁 -> 执行 的最大尝试次数。 */
    private int maxAttempts = 2;

    /** 单次查询最多返回的行数，同时也是 SQL LIMIT 的上限。 */
    private int maxRows = 200;

    /** 只读查询的 JDBC 超时时间。 */
    private int queryTimeoutSeconds = 3;

    /** 只读数据库账号。 */
    private String readerUsername = "reader";

    private String readerPassword = "reader";

    public boolean isDemoMode() {
        return demoMode;
    }

    public void setDemoMode(boolean demoMode) {
        this.demoMode = demoMode;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public int getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(int maxRows) {
        this.maxRows = maxRows;
    }

    public int getQueryTimeoutSeconds() {
        return queryTimeoutSeconds;
    }

    public void setQueryTimeoutSeconds(int queryTimeoutSeconds) {
        this.queryTimeoutSeconds = queryTimeoutSeconds;
    }

    public String getReaderUsername() {
        return readerUsername;
    }

    public void setReaderUsername(String readerUsername) {
        this.readerUsername = readerUsername;
    }

    public String getReaderPassword() {
        return readerPassword;
    }

    public void setReaderPassword(String readerPassword) {
        this.readerPassword = readerPassword;
    }
}
