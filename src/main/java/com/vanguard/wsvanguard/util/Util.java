package com.vanguard.wsvanguard.util;

import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;
import java.text.Normalizer;
import java.util.Properties;
import java.util.regex.Pattern;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPSClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.ftp.session.DefaultFtpSessionFactory;
import org.springframework.integration.ftp.session.DefaultFtpsSessionFactory;

import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;
import org.springframework.integration.sftp.session.SftpRemoteFileTemplate;

@Configuration
public class Util {

    public static final Pattern DIACRITICS_AND_FRIENDS = Pattern
            .compile("[\\p{InCombiningDiacriticalMarks}\\p{IsLm}\\p{IsSk}]+");

    @Bean
    public DefaultFtpsSessionFactory ftpSessionFactoryDEP() {
        DefaultFtpsSessionFactory factory = new DefaultFtpsSessionFactory() {
            @Override
            protected FTPSClient createClientInstance() {
                try {
                    // Crear contexto SSL con TrustManager que acepta todos los certificados
                    SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
                    sslContext.init(null, new TrustManager[] {
                            new X509TrustManager() {
                                public X509Certificate[] getAcceptedIssuers() {
                                    return null;
                                }

                                public void checkClientTrusted(X509Certificate[] certs, String authType) {
                                }

                                public void checkServerTrusted(X509Certificate[] certs, String authType) {
                                }
                            }
                    }, new java.security.SecureRandom());

                    // Configurar cliente FTPS
                    FTPSClient ftpsClient = new FTPSClient(sslContext);
                    ftpsClient.setUseClientMode(true);
                    ftpsClient.setNeedClientAuth(false);
                    ftpsClient.setEnabledProtocols(new String[] { "TLSv1.2" });
                    ftpsClient.setEnabledCipherSuites(new String[] {
                            "TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA384",
                            "TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA384"
                    });

                    return ftpsClient;
                } catch (NoSuchAlgorithmException | KeyManagementException e) {
                    throw new IllegalStateException("Error al configurar FTPS", e);
                }
            }
        };

        // Configuración básica
        // factory.setHost("edi.ecuworldwide.com");
        // factory.setPort(21);
        // factory.setUsername("whstexval");
        // factory.setPassword("jZN$]4dL#=F3JNB4");
        // factory.setUsername("whsseaportsa");
        // factory.setPassword("SUuu9*PSh[6s(H*f");

        factory.setHost("192.168.1.41");
        factory.setPort(21);
        factory.setUsername("aep");
        factory.setPassword("");

        factory.setProt("P");
        factory.setUseClientMode(true);

        // Configuración de timeouts
        // Configuración adicional
        factory.setControlEncoding("UTF-8");
        factory.setConnectTimeout(30000);
        factory.setDefaultTimeout(60000);

        return factory;
    }

    @Bean
    public DefaultFtpSessionFactory ftpSessionFactoryLocal() {
        DefaultFtpSessionFactory factory = new DefaultFtpSessionFactory();
        factory.setHost("192.168.1.41");
        factory.setPort(21);
        factory.setUsername("aep");
        factory.setPassword("admin4.9");

        // 🧠 Configuración sensata
        factory.setConnectTimeout(15000);
        //
        factory.setDataTimeout(15000);

        // 📦 Binarios, porque la vida es cruel con ASCII
        factory.setFileType(FTP.BINARY_FILE_TYPE);
        factory.setControlEncoding("UTF-8");

        // 🔥 Muy importante para FileZilla (evita cuelgues silenciosos)
        factory.setBufferSize(1024 * 1024);

        return factory;
    }

    public static String limpiaDiacritics(String str) {
        str = Normalizer.normalize(str, Normalizer.Form.NFD);
        str = DIACRITICS_AND_FRIENDS.matcher(str).replaceAll("");
        str = str.replaceAll("&", "&amp;");
        str = str.replaceAll("Ë‹", "&apos;");
        return str;
    }

    @Bean("sftpSessionFactoryVanguard")
    public DefaultSftpSessionFactory sftpSessionFactoryVanguard() {
        DefaultSftpSessionFactory factory = new DefaultSftpSessionFactory(true);

        factory.setHost("globaledi.otslogisticsgroup.com");
        factory.setPort(22);
        factory.setUser("marval_texval");
        factory.setPassword("uUj3yQ7pz#nr8");
        factory.setAllowUnknownKeys(true);
        factory.setTimeout(30000);

        // Configuración para compatibilidad con servidores antiguos (GlobalSCAPE)
        Properties jschConfig = new Properties();

        // algoritmos de intercambio de llaves que el servidor propuso
        jschConfig.put("kex",
                "diffie-hellman-group14-sha1,diffie-hellman-group-exchange-sha1,diffie-hellman-group1-sha1");

        // cifrados (Ciphers) que el servidor soporta
        jschConfig.put("cipher.s2c", "aes128-cbc,aes256-cbc,3des-cbc,aes128-ctr,aes256-ctr");
        jschConfig.put("cipher.c2s", "aes128-cbc,aes256-cbc,3des-cbc,aes128-ctr,aes256-ctr");

        // algoritmos de firma y MAC si fuera necesario
        jschConfig.put("server_host_key", "ssh-rsa");
        jschConfig.put("StrictHostKeyChecking", "no");

        factory.setSessionConfig(jschConfig);

        return factory;
    }

    @Bean
    public SftpRemoteFileTemplate sftpRemoteFileTemplate(
            @Qualifier("sftpSessionFactoryVanguard") DefaultSftpSessionFactory factory) {
        return new SftpRemoteFileTemplate(factory);
    }

}
