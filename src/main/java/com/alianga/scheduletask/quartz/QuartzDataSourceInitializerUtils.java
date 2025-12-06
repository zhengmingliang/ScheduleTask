package com.alianga.scheduletask.quartz;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.jdbc.EmbeddedDatabaseConnection;
import org.springframework.boot.jdbc.init.DataSourceScriptDatabaseInitializer;
import org.springframework.boot.quartz.autoconfigure.QuartzJdbcProperties;
import org.springframework.boot.sql.init.DatabaseInitializationMode;
import top.wys.utils.IOUtils;
import top.wys.utils.StringUtils;

/**
 * {@link DataSourceScriptDatabaseInitializer} for the Quartz Scheduler database. May be
 * registered as a bean to override auto-configuration.
 *
 * @author Vedran Pavic
 * @author Andy Wilkinson
 * @author Phillip Webb
 * @author Yanming Zhou
 * @since 4.0.0
 */
@Slf4j
public class QuartzDataSourceInitializerUtils {
    /**
     * 资源类型： 只包含数据库表
     */
    protected static final String[] TYPE_TABLE = new String[]{"TABLE"};

    DatabaseInitializationMode initializeSchema;
    DataSource dataSource;

    /**
     * Create a new {@link org.springframework.boot.quartz.autoconfigure.QuartzDataSourceScriptDatabaseInitializer} instance.
     * @param dataSource the Quartz Scheduler data source
     * @param properties the Quartz JDBC properties
     */
    public QuartzDataSourceInitializerUtils(DataSource dataSource, QuartzJdbcProperties properties) {
        this.initializeSchema = properties.getInitializeSchema();
        this.dataSource = dataSource;
    }



    public boolean isFeatureEnabled() {
        if (initializeSchema == DatabaseInitializationMode.NEVER) {
            return false;
        }
        boolean enabled = initializeSchema != DatabaseInitializationMode.EMBEDDED
                || EmbeddedDatabaseConnection.isEmbedded(this.dataSource);

        // 以上为原来的初始化逻辑，以下为修改后的初始化逻辑： 判断quartz的表是否已经存在了，如果已经存在了就不再执行了
        if (!enabled) {
            String tableName = "QRTZ_TRIGGERS";
            List<String> allTablesByKeyword = getAllTablesByKeyword(null, tableName);
            if (allTablesByKeyword.isEmpty()) {
                // 避免由于表名大小写问题造成误判问题
                allTablesByKeyword = getAllTablesByKeyword(null, tableName.toLowerCase());
                if (allTablesByKeyword.isEmpty()) {
                    log.info("检测到Quartz表未初始化，准备初始化quartz内部表...");
                    enabled = true;
                }

            }

        }
        return enabled;
    }

    private List<String> getAllTablesByKeyword(String schemaPattern, String tableNamePattern) {
        List<String> lists = new ArrayList<>();
        Connection connection = null;
        ResultSet resultSet = null;
        try {
            connection = dataSource.getConnection();
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = StringUtils.defaultString(connection.getCatalog(), null);

            String dbName = metaData.getDatabaseProductName();

            // 判断是否是 Oracle
            if ("Oracle".equalsIgnoreCase(dbName)) {
                String userNamePattern = metaData.getUserName();
                resultSet = metaData.getTables(catalog, userNamePattern, tableNamePattern, TYPE_TABLE);
            } else {
                String currentSchema = connection.getSchema();
                resultSet = metaData.getTables(catalog, currentSchema, tableNamePattern, TYPE_TABLE);
            }

            while (resultSet.next()) {
                lists.add(resultSet.getString("TABLE_NAME"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("访问数据库出错", e);
        } finally {
            IOUtils.close(resultSet, connection);
        }
        return lists;
    }
}

