package com.vanguard.wsvanguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.vanguard.wsvanguard")
@ComponentScan(basePackages = "com.vanguard.wsvanguard") // Asegura que TODOS los componentes sean escaneados
@EntityScan(basePackages = "com.vanguard.wsvanguard.entity")
@EnableJpaRepositories(basePackages = "com.vanguard.wsvanguard.dao")

public class WsVanguardApplication {

	public static void main(String[] args) {
		SpringApplication.run(WsVanguardApplication.class, args);
		System.out.println("servicios vanguard en escucha");
	}

}
