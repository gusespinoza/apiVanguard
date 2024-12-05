package com.eculine.wsecu.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.eculine.wsecu.dao.VistaEcuDao;
import com.eculine.wsecu.entity.VistaEcu;

@Service
public class VistaEcuService {
    
    @Autowired
    VistaEcuDao vistaEcuDao;

    public List<VistaEcu> getVistas(){
        return vistaEcuDao.getVistas();
    }
}
