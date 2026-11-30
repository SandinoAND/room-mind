package com.roommind.shared;

/**
 * Enumeraciones del dominio de Room Mind.
 * Se agrupan aqui para mantener el modelo legible: todas son tipos de valor
 * sin comportamiento propio mas alla de su etiqueta visible.
 */
public final class Enums {

    private Enums() {
    }

    /** Estado del ciclo de vida de un objetivo (epica HE-08). */
    public enum EstadoObjetivo {
        PREPARACION("En preparacion"),
        MAZMORRA_DISPONIBLE("Mazmorra disponible"),
        SUPERADO("Superado"),
        FALLIDO("Fallido");

        private final String etiqueta;

        EstadoObjetivo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public String getEtiqueta() {
            return etiqueta;
        }
    }

    /** Periodicidad con la que se repite una tarea de la fase de preparacion. */
    public enum Periodicidad {
        DIARIA(1),
        SEMANAL(7),
        MENSUAL(30);

        private final int dias;

        Periodicidad(int dias) {
            this.dias = dias;
        }

        public int getDias() {
            return dias;
        }
    }

    /** Estado de una tarea dentro de su periodo valido. */
    public enum EstadoTarea {
        PENDIENTE,
        CUMPLIDA,
        INCUMPLIDA
    }

    /** Resultado de un intento de mazmorra. */
    public enum ResultadoIntento {
        VICTORIA,
        DERROTA
    }

    /**
     * Estado de una marca de sospecha (epica HE-10).
     * Una sospecha nunca penaliza al detectarse: pasa por revision del usuario.
     */
    public enum EstadoSospecha {
        REGISTRADA,
        EN_REVISION,
        CONFIRMADA,
        DESCARTADA
    }

    /** Tipo de efecto que aplica un evento especial (epica HE-12). */
    public enum TipoEfecto {
        BONO_EXPERIENCIA,
        ENTREGA_ITEM,
        RETO_TEMPORAL
    }

    /** Estado de un evento especial ofrecido al usuario. */
    public enum EstadoEvento {
        PENDIENTE,
        ACEPTADO,
        RECHAZADO
    }

    /** Situacion del usuario que determina que dialogo entrega un NPC del refugio. */
    public enum EstadoAnimo {
        BUEN_AVANCE,
        AVANCE_BAJO,
        CERCA_DEL_PLAZO,
        TRAS_DERROTA
    }

    /** Clasificacion de los items del juego. */
    public enum TipoItem {
        APOYO,
        TROFEO,
        CONSUMIBLE
    }

    /** Rareza de un item, usada para su presentacion visual. */
    public enum Rareza {
        COMUN,
        RARO,
        EPICO,
        LEGENDARIO
    }

    /** Origen por el que un item entro al inventario. */
    public enum OrigenItem {
        MISION,
        REFUGIO,
        EVENTO,
        MAZMORRA
    }

    /** Tipos de notificacion que el usuario puede activar o desactivar (HE-07). */
    public enum TipoNotificacion {
        MISION,
        LOGRO,
        RECORDATORIO,
        SOSPECHA,
        EVENTO
    }

    /** Tema visual de la interfaz. */
    public enum Tema {
        OSCURO,
        CLARO
    }

    /** Condicion que desbloquea un logro. */
    public enum CondicionLogro {
        OBJETIVOS_SUPERADOS,
        TAREAS_CUMPLIDAS,
        NIVEL_ALCANZADO,
        RACHA_TAREAS,
        MAZMORRAS_GANADAS
    }
}
