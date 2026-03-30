package com.nttdata.configure_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

//anotacion para indicar que es una aplicacion spring boot
@SpringBootApplication
//Anotacion para habilitar el servidor de configuracion
@EnableConfigServer
public class ConfigureServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ConfigureServiceApplication.class, args);
	}

}
