package com.vanguard.wsvanguard.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vanguard.wsvanguard.entity.SftpDeliveryStatus;
import com.vanguard.wsvanguard.service.SftpOutboxService;
import com.vanguard.wsvanguard.service.VanguardService;

@RestController
public class VanguardController {

    @Autowired
    VanguardService vanguardService;

    @Autowired
    SftpOutboxService sftpOutboxService;

    @GetMapping("/leerEdi")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void leerEdi(@RequestParam String empresa) {
        vanguardService.leerEdi(empresa);
    }

    @PutMapping("/generarEstadoContenedor")
    public ResponseEntity<SftpDeliveryStatus> generarEstadoContenedor(
            @RequestParam String contenedor,
            @RequestParam String estadoContenedor,
            @RequestParam String empresa
            ) {
        SftpDeliveryStatus status = vanguardService.generarEstadoContenedor(contenedor, estadoContenedor, empresa);
        return respuestaEnvio(status);
    }

    @GetMapping("/sftp/envios/{id}")
    public SftpDeliveryStatus obtenerEstadoEnvio(@PathVariable Long id) {
        return sftpOutboxService.obtenerEstado(id);
    }

    @PostMapping("/sftp/envios/{id}/reintentar")
    public ResponseEntity<SftpDeliveryStatus> reintentarEnvio(@PathVariable Long id) {
        return respuestaEnvio(sftpOutboxService.reintentar(id));
    }

    @PutMapping("/generarDatosDescarga")
    public void generarDatosDescarga(@RequestParam String empresa, @RequestParam String contenedor) {
        vanguardService.generarDatosDescarga(empresa, contenedor);
    }

    @PutMapping("/generarLiberacionCarga")
    public void generarLiberacionCarga(@RequestParam String empresa, @RequestParam String bl) {
        vanguardService.generarLiberacionCarga(empresa,bl);
    }

    private ResponseEntity<SftpDeliveryStatus> respuestaEnvio(SftpDeliveryStatus status) {
        if (status == null) {
            return ResponseEntity.notFound().build();
        }
        if ("SENT".equals(status.getStatus())) {
            return ResponseEntity.ok(status);
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(status);
    }
}
