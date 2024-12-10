package com.eculine.wsecu.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.eculine.wsecu.entity.VistaEcu;
import com.eculine.wsecu.service.VistaEcuService;



@RestController
public class VistaEcuController {
    
    @Autowired
    VistaEcuService vistaEcuService;

    @PutMapping("/cambioEstado/{bl}/{valorEstado}")
    public List<VistaEcu> obtenerVistas(@PathVariable String bl){
        
        System.out.println("bl " + bl);

        return vistaEcuService.getVistas();
    }

    @GetMapping("/cambioEstado/{bl}/{valorEstado}")
    @ResponseStatus(HttpStatus.CREATED)
    public void enviarXMLECU(String bl, Integer valorEstado){

        
        //crear estructura XML
        //enviar XML a FTP ECU

        //FIN
    }


    @GetMapping("/traerArchivos")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void getFiles() {
        
        vistaEcuService.getFiles();
    }
    
}
