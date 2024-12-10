package com.eculine.wsecu.util;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.ftp.session.DefaultFtpSessionFactory;

@Configuration
public class Util {


    @Bean
    public DefaultFtpSessionFactory ftpSessionFactory() {
        DefaultFtpSessionFactory factory = new DefaultFtpSessionFactory();
        factory.setHost("192.168.1.25"); // Cambia por el host de tu servidor FTP
        factory.setPort(21); // Puerto del servidor FTP
        factory.setUsername("tarja"); // Nombre de usuario
        factory.setPassword("admin"); // Contraseña
        return factory;
    }
}
