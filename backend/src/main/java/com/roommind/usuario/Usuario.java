package com.roommind.usuario;

import com.roommind.shared.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Cuenta de un jugador de Room Mind (epica HE-01).
 *
 * <p>La contrasena se almacena siempre como hash bcrypt, nunca en texto plano.
 * El usuario tambien guarda sus preferencias de notificaciones y de tema
 * (epica HE-07) y el estado de penalizacion del dios de las mentiras
 * (HE-10-HU05).</p>
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 150)
    private String correo;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(length = 10)
    private String foto;

    @Column(nullable = false)
    private Instant fechaRegistro = Instant.now();

    // --- Preferencias (HE-07) ---

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Enums.Tema tema = Enums.Tema.OSCURO;

    @Column(nullable = false)
    private boolean sonidoActivo = true;

    @Column(nullable = false)
    private boolean notificarMisiones = true;

    @Column(nullable = false)
    private boolean notificarLogros = true;

    @Column(nullable = false)
    private boolean notificarRecordatorios = true;

    /** Con cuantas horas de antelacion avisar de una fecha limite proxima. */
    @Column(nullable = false)
    private int antelacionRecordatorioHoras = 48;

    // --- Estado de honestidad (HE-10) ---

    /**
     * Penalizacion temporal activa impuesta por el dios de las mentiras.
     * Reduce la experiencia obtenida hasta cumplir la condicion de redencion.
     */
    @Column(nullable = false)
    private boolean penalizado = false;

    /** Tareas honestas que faltan para levantar la penalizacion. */
    @Column(nullable = false)
    private int tareasParaRedencion = 0;

    // --- Token de recuperacion de contrasena (HE-01-HU03) ---

    @Column(length = 100)
    private String tokenRecuperacionHash;

    private Instant tokenRecuperacionExpira;

    protected Usuario() {
    }

    public Usuario(String nombre, String correo, String passwordHash) {
        this.nombre = nombre;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.fechaRegistro = Instant.now();
    }

    /** Marca el inicio de una penalizacion narrativa y su condicion de salida. */
    public void penalizar(int tareasParaRedencion) {
        this.penalizado = true;
        this.tareasParaRedencion = tareasParaRedencion;
    }

    /**
     * Descuenta una tarea honesta de la condicion de redencion.
     *
     * @return {@code true} si la penalizacion quedo levantada con este registro.
     */
    public boolean avanzarRedencion() {
        if (!penalizado) {
            return false;
        }
        tareasParaRedencion = Math.max(0, tareasParaRedencion - 1);
        if (tareasParaRedencion == 0) {
            penalizado = false;
            return true;
        }
        return false;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }
    public Instant getFechaRegistro() { return fechaRegistro; }
    public Enums.Tema getTema() { return tema; }
    public void setTema(Enums.Tema tema) { this.tema = tema; }
    public boolean isSonidoActivo() { return sonidoActivo; }
    public void setSonidoActivo(boolean sonidoActivo) { this.sonidoActivo = sonidoActivo; }
    public boolean isNotificarMisiones() { return notificarMisiones; }
    public void setNotificarMisiones(boolean v) { this.notificarMisiones = v; }
    public boolean isNotificarLogros() { return notificarLogros; }
    public void setNotificarLogros(boolean v) { this.notificarLogros = v; }
    public boolean isNotificarRecordatorios() { return notificarRecordatorios; }
    public void setNotificarRecordatorios(boolean v) { this.notificarRecordatorios = v; }
    public int getAntelacionRecordatorioHoras() { return antelacionRecordatorioHoras; }
    public void setAntelacionRecordatorioHoras(int v) { this.antelacionRecordatorioHoras = v; }
    public boolean isPenalizado() { return penalizado; }
    public int getTareasParaRedencion() { return tareasParaRedencion; }
    public String getTokenRecuperacionHash() { return tokenRecuperacionHash; }
    public void setTokenRecuperacionHash(String v) { this.tokenRecuperacionHash = v; }
    public Instant getTokenRecuperacionExpira() { return tokenRecuperacionExpira; }
    public void setTokenRecuperacionExpira(Instant v) { this.tokenRecuperacionExpira = v; }
}
