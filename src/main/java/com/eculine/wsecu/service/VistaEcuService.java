package com.eculine.wsecu.service;

import java.io.IOException;
import java.util.List;

import org.apache.commons.net.ftp.FTPClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.integration.ftp.session.DefaultFtpSessionFactory;
import org.springframework.stereotype.Service;

import com.eculine.wsecu.dao.VistaEcuDao;
import com.eculine.wsecu.entity.VistaEcu;
import com.eculine.wsecu.util.Util;

@Service
public class VistaEcuService {

    @Autowired
    VistaEcuDao vistaEcuDao;

    @Autowired
    Util util;

    @Autowired
    private DefaultFtpSessionFactory ftpSessionFactory;

    public List<VistaEcu> getVistas() {
        return vistaEcuDao.getVistas();
    }

    public void getFiles() {

        FTPClient client = null;
        try {
            // Obtener cliente FTP
            client = ftpSessionFactory.getSession().getClientInstance();

            // Configurar modo binario
            client.changeWorkingDirectory("/wine");
            String [] filas = client.listNames();

            for (String string : filas) {
                System.out.println(string);
            }

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (client != null && client.isConnected()) {
                try {
                    client.logout();
                    client.disconnect();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
