package com.roommind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada de la API de Room Mind.
 *
 * <p>Room Mind convierte objetivos personales en misiones de un mundo con
 * narrativa propia: el usuario atraviesa una fase de preparacion cumpliendo
 * tareas y, al vencer el plazo, enfrenta la mazmorra de su objetivo.</p>
 */
@SpringBootApplication
@EnableScheduling
public class RoomMindApplication {

    public static void main(String[] args) {
        SpringApplication.run(RoomMindApplication.class, args);
    }
}
