package com.nexa.crm.config;

import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteConfig;

@Configuration
public class BancoConfig {
    @Bean
    Path diretorioDados(@Value("${nexa.diretorio-dados}") String diretorio) throws IOException {
        return Files.createDirectories(Path.of(diretorio).toAbsolutePath().normalize());
    }

    @Bean(destroyMethod = "close")
    HikariDataSource dataSource(Path diretorioDados) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);

        HikariDataSource pool = new HikariDataSource();
        pool.setJdbcUrl("jdbc:sqlite:" + diretorioDados.resolve("nexa.sqlite"));
        pool.setDataSourceProperties(config.toProperties());
        pool.setMaximumPoolSize(1);
        return pool;
    }
}
