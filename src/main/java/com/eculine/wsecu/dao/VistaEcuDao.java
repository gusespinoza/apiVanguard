package com.eculine.wsecu.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.eculine.wsecu.entity.VistaEcu;

@Repository
public interface VistaEcuDao extends JpaRepository<VistaEcu,String>{

    @Query(value = "select TOP 10 * from vista_ecu",nativeQuery = true)
    List<VistaEcu> getVistas();
}
