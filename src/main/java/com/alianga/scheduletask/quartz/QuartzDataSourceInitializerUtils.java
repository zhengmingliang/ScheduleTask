package com.alianga.scheduletask.quartz;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.sql.init.DatabaseInitializationMode;
import top.wys.utils.IOUtils;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class QuartzDataSourceInitializerUtils {
    /**
     * 资源类型： 只包含数据库表
     */
    private static final String[] TYPE_TABLE = new String[]{"TABLE"};
    // 只需要检测其中一张核心表即可
    private static final String CHECK_TABLE_NAME = "QRTZ_TRIGGERS";

    private final DatabaseInitializationMode initializeSchema;
    private final DataSource dataSource;

    /**
     * Create a new {@link org.springframework.boot.quartz.autoconfigure.QuartzDataSourceScriptDatabaseInitializer} instance.
     * @param dataSource the Quartz Scheduler data source
     * @param properties the Quartz JDBC properties
     */
    public QuartzDataSourceInitializerUtils(DataSource dataSource, DatabaseInitializationMode properties) {
        this.initializeSchema = properties;
        this.dataSource = dataSource;
    }



    public boolean isFeatureEnabled() {
        // 如果配置文件显式配置为 NEVER，则尊重配置
        if (initializeSchema == DatabaseInitializationMode.NEVER) {
            return false;
        }

        // --- 核心改进逻辑 START ---
        // 如果原本逻辑认为不需要开启（enabled=false），但我们想强制检查一下表是否存在
        // 或者原本逻辑认为要开启（enabled=true），我们也要检查表是否已经存在了，避免重复删表

        // 统一策略：只要表存在，就不要开启初始化
        List<String> tables = getAllTablesByKeyword(CHECK_TABLE_NAME);
        if (!tables.isEmpty()) {
            // 表存在，强制关闭初始化
            return false;
        } else {
            // 表不存在，尝试小写再次检查（适配 Postgres/Kingbase 等大小写敏感数据库）
            tables = getAllTablesByKeyword(CHECK_TABLE_NAME.toLowerCase());
            if (!tables.isEmpty()) {
                return false;
                }

            }

        // 表确实不存在，开启初始化
        return true;
    }

    /**
     * 基于 JDBC 元数据获取表名，完美适配国产数据库
     */
    private List<String> getAllTablesByKeyword(String tableNamePattern) {
        List<String> tables = new ArrayList<>();
        Connection connection = null;
        ResultSet resultSet = null;
        try {
            connection = dataSource.getConnection();
            DatabaseMetaData metaData = connection.getMetaData();

            // 获取数据库产品名称
            String dbProductName = metaData.getDatabaseProductName();
            String catalog = connection.getCatalog();
            String schema = null;

            // --- 国产化适配重点 ---
            if (StringUtils.containsIgnoreCase(dbProductName, "Oracle") ||
                    StringUtils.containsIgnoreCase(dbProductName, "DM")) {
                // 达梦(DM) 和 Oracle 一样，Schema 通常是用户名（大写）
                schema = metaData.getUserName();
            } else if (StringUtils.containsIgnoreCase(dbProductName, "PostgreSQL") ||
                    StringUtils.containsIgnoreCase(dbProductName, "Kingbase")) {
                // 人大金仓(Kingbase) 和 PG 一样，Schema 默认是 public
                schema = "public";
                // 如果使用了 schema 隔离，这里可以使用 connection.getSchema()
                if (StringUtils.isNotBlank(connection.getSchema())) {
                    schema = connection.getSchema();
                }
            } else {
                // MySQL 等其他数据库
                schema = connection.getSchema();
            }

            // 执行查询
            resultSet = metaData.getTables(catalog, schema, tableNamePattern, TYPE_TABLE);

            while (resultSet.next()) {
                tables.add(resultSet.getString("TABLE_NAME"));
            }
        } catch (SQLException e) {
            log.error("检测 Quartz 表结构失败", e);
            // 宁可报错也不要盲目返回 false 导致误删表，根据业务需求决定是否抛出异常
        } finally {
            IOUtils.close(resultSet, connection);
        }
        return tables;
    }
}

