package com.alianga.scheduletask.quartz;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.quartz.QuartzDataSource;
import org.springframework.boot.autoconfigure.quartz.QuartzDataSourceInitializer;
import org.springframework.boot.autoconfigure.quartz.QuartzProperties;
import org.springframework.boot.autoconfigure.quartz.SchedulerFactoryBeanCustomizer;
import org.springframework.boot.jdbc.DataSourceInitializationMode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import javax.sql.DataSource;

import java.sql.DatabaseMetaData;
import java.util.Properties;

@Configuration
@Slf4j
public class QuartzConfig implements SchedulerFactoryBeanCustomizer {

    private final DataSource dataSource;

    public QuartzConfig(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void customize(SchedulerFactoryBean schedulerFactoryBean) {
        schedulerFactoryBean.setOverwriteExistingJobs(true);
        // 延时启动，避免影响应用启动速度
        schedulerFactoryBean.setStartupDelay(10);

        // 动态计算 Delegate，适配国产库
        Properties props = new Properties();
        props.put("org.quartz.jobStore.driverDelegateClass", getDriverDelegateClass());
        schedulerFactoryBean.setQuartzProperties(props);
    }

    /**
     * 根据数据库类型选择适配的代理类
     * 这一步是国产化适配的灵魂！
     */
    private String getDriverDelegateClass() {
        try {
            DatabaseMetaData metaData = dataSource.getConnection().getMetaData();
            String dbProductName = metaData.getDatabaseProductName();

            // 打印一下，看看实际运行的是什么库
            System.out.println("Current Database: " + dbProductName);

            if (dbProductName.contains("Oracle") || dbProductName.contains("DM")) {
                // 达梦数据库通常兼容 Oracle 语法
                return "org.quartz.impl.jdbcjobstore.oracle.OracleDelegate";
            } else if (dbProductName.contains("PostgreSQL") || dbProductName.contains("Kingbase") || dbProductName.contains("Zenith")) {
                // 人大金仓、OpenGauss 通常兼容 PG 语法
                return "org.quartz.impl.jdbcjobstore.PostgreSQLDelegate";
            } else if (dbProductName.contains("Microsoft SQL Server")) {
                return "org.quartz.impl.jdbcjobstore.MSSQLDelegate";
            }  else if (dbProductName.contains("MySQL") || dbProductName.contains("MariaDB")) {
                return "org.quartz.impl.jdbcjobstore.StdJDBCDelegate";
            } else {
                // 默认标准代理
                return "org.quartz.impl.jdbcjobstore.StdJDBCDelegate";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "org.quartz.impl.jdbcjobstore.StdJDBCDelegate";
        }
    }

    @Bean
    public QuartzDataSourceInitializer quartzDataSourceInitializer(DataSource dataSource,
                                                                   @QuartzDataSource
                                                                   ObjectProvider<DataSource> quartzDataSource, ResourceLoader resourceLoader,
                                                                   QuartzProperties properties) {
        DataSource dataSourceToUse = getDataSource(dataSource, quartzDataSource);
        QuartzProperties.Jdbc jdbc = properties.getJdbc();
        DataSourceInitializationMode initializeSchema = jdbc.getInitializeSchema();
        QuartzDataSourceInitializerUtils
                quartzDataSourceInitializer = new QuartzDataSourceInitializerUtils(dataSource, initializeSchema);
        if (!quartzDataSourceInitializer.isFeatureEnabled()) {
            log.info("Quartz内部表已经进行了初始化，不再进行Quartz内部表初始化");
            jdbc.setInitializeSchema(DataSourceInitializationMode.NEVER);
        } else {
            jdbc.setInitializeSchema(DataSourceInitializationMode.ALWAYS);
        }
        return new QuartzDataSourceInitializer (dataSourceToUse, resourceLoader, properties);
    }
    private DataSource getDataSource(DataSource dataSource, ObjectProvider<DataSource> quartzDataSource) {
        DataSource dataSourceIfAvailable = quartzDataSource.getIfAvailable();
        return (dataSourceIfAvailable != null) ? dataSourceIfAvailable : dataSource;
    }
}
