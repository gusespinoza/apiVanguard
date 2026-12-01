package com.vanguard.wsvanguard.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vanguard.wsvanguard.dao.VanguardEdiDao;
import com.vanguard.wsvanguard.entity.ArchivosEdiDetalle;

@Service
public class EdiReconciliationService {

    @Autowired
    private VanguardEdiDao vanguardEdiDao;

    /**
     * Tarea programada asíncrona.
     * fixedDelay = 60000: Se ejecuta 1 minuto después de haber terminado el ciclo anterior.
     */
    @Scheduled(fixedDelay = 60000)
    public void ejecutarReconciliacionCargas() {
        System.out.println("[JOB-RECONCILIACION] Buscando contenedores pendientes de vinculación...");

        // 1. Obtener directamente las entidades mapeadas desde el DAO
        List<ArchivosEdiDetalle> detallesPendientes = vanguardEdiDao.getDetallesPendientesVincular();

        if (detallesPendientes == null || detallesPendientes.isEmpty()) {
            return;
        }

        System.out.println("[JOB-RECONCILIACION] Se detectaron " + detallesPendientes.size() + " registros huérfanos.");
        int totalCorregidos = 0;

        for (ArchivosEdiDetalle detalle : detallesPendientes) {
            String bl = detalle.getBl();

            if (bl == null || bl.trim().isEmpty() || bl.equalsIgnoreCase("N/A")) {
                continue; // Sin BL válido en el EDI, no se puede contrastar
            }

            // 2. Buscar si ya existe el contenedor en las tablas maestras propias (bl -> bl_item -> contenedor)
            String contenedorReal = vanguardEdiDao.buscarContenedorPorBl(bl.trim());

            if (contenedorReal != null && !contenedorReal.trim().isEmpty()) {
                // 3. Si se encuentra el match, actualizamos el registro de forma aislada
                this.vincularRegistroSeguro(detalle.getId(), contenedorReal, bl);
                totalCorregidos++;
            }
            // Si retorna null, significa que operaciones aún no digita el ingreso en el sistema propio.
            // Se queda tal cual y el Job lo volverá a evaluar de forma automática en el siguiente ciclo.
        }

        if (totalCorregidos > 0) {
            System.out.println("[JOB-RECONCILIACION] Ciclo finalizado. Se corrigieron " + totalCorregidos + " contenedores con éxito.");
        }
    }

    /**
     * Registra la actualización de forma transaccional e independiente.
     * Si un update específico falla, no afecta la continuidad de los demás en el bucle.
     */
    @Transactional
    public void vincularRegistroSeguro(Integer idDetalle, String contenedorReal, String bl) {
        try {
            vanguardEdiDao.vincularContenedorADetalle(idDetalle, contenedorReal);
            System.out.println("[JOB-RECONCILIACION] ÉXITO -> Detalle ID: " + idDetalle + " | BL: " + bl + " vinculado al Contenedor: " + contenedorReal);
        } catch (Exception e) {
            System.err.println("[JOB-RECONCILIACION] ERROR al vincular Detalle ID " + idDetalle + ": " + e.getMessage());
        }
    }
}