/*
 * Usuario con rol LOCAL: datos del comercio, métodos de pago y estado operativo.
 */
package com.sabore.usuario.local;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sabore.calificacion.Calificacion;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;

import com.sabore.plato.Plato;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.Usuario;
import jakarta.persistence.*;

@Entity
@Table(
		name = "locales",
		uniqueConstraints = @UniqueConstraint(name = "uk_locales_rut", columnNames = "rut"))
@PrimaryKeyJoinColumn(name = "id")
public class Local extends Usuario {

	@Column(name = "nombre", nullable = false, length = 20)
	private String nombre;

	@Embedded
	private Direccion direccion;

	@Column(name = "razon_social", nullable = false, length = 150)
	private String razonSocial;

	@Column(name = "rut", nullable = false, length = 12)
	private String rut;

	@Column(name = "nombre_banco", nullable = false, length = 20)
	private String nombreBanco;

	@Column(name = "cuenta_bancaria", nullable = false, length = 20)
	private String cuentaBancaria;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "local_metodos_pago", joinColumns = @JoinColumn(name = "local_id"))
	@Enumerated(EnumType.STRING)
	@Column(name = "metodo_pago", nullable = false, length = 20)
	private Set<MetodoPago> metodosDePago = new HashSet<>();

	@Enumerated(EnumType.STRING)
	@Column(name = "esta_disponible", nullable = false, length = 20)
	private DisponibilidadLocal estaDisponible = DisponibilidadLocal.NO_DISPONIBLE;

	@Enumerated(EnumType.STRING)
	@Column(name = "esta_habilitado", nullable = false, length = 20)
	private EstadoLocal estaHabilitado = EstadoLocal.BLOQUEADO;

	@Column(name = "promedioCalificacion", nullable = false)
	private int promedioCalificacion = 0;

	@Column(name = "comision", nullable = false)
	private float comision = 0f;

	@Column(name = "rango_km", nullable = false)
	private int rangoKM = 0;

	@Column(name = "precio_km", nullable = false)
	private float precioKM = 0f;

	@OneToMany(mappedBy = "local")
	private List<Calificacion> calificaciones;

    @OneToMany(mappedBy = "local")
    private List<Plato> platos;

	protected Local() {
	}

	public Local(
			String email,
			String passwordHash,
			String nombre,
			Direccion direccion,
			String razonSocial,
			String rut,
			String nombreBanco,
			String cuentaBancaria,
			Set<MetodoPago> metodosDePago,
			int rangoKM,
			float precioKM) {
		super(email, passwordHash, Rol.LOCAL);
		setEstado(EstadoUsuario.HABILITADO);
		this.nombre = nombre;
		this.direccion = direccion;
		this.razonSocial = razonSocial;
		this.rut = rut;
		this.nombreBanco = nombreBanco;
		this.cuentaBancaria = cuentaBancaria;
		if (metodosDePago != null && !metodosDePago.isEmpty()) {
			this.metodosDePago = new HashSet<>(metodosDePago);
		}
		else {
			this.metodosDePago = new HashSet<>(Set.of(MetodoPago.EFECTIVO));
		}
		this.rangoKM = rangoKM;
		this.precioKM = precioKM;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public Direccion getDireccion() {
		return direccion;
	}

	public void setDireccion(Direccion direccion) {
		this.direccion = direccion;
	}

	public String getRazonSocial() {
		return razonSocial;
	}

	public String getRut() {
		return rut;
	}

	public String getNombreBanco() {
		return nombreBanco;
	}

	public void setNombreBanco(String nombreBanco) {
		this.nombreBanco = nombreBanco;
	}

	public String getCuentaBancaria() {
		return cuentaBancaria;
	}

	public void setCuentaBancaria(String cuentaBancaria) {
		this.cuentaBancaria = cuentaBancaria;
	}

	public Set<MetodoPago> getMetodosDePago() {
		return metodosDePago;
	}

	public List<Calificacion> getCalificaciones() {
		return calificaciones;
	}

	public void setCalificaciones(List<Calificacion> calificaciones) {
		this.calificaciones = calificaciones;
	}

	public void setMetodosDePago(Set<MetodoPago> metodosDePago) {
		this.metodosDePago = metodosDePago;
	}

	public DisponibilidadLocal getEstaDisponible() {
		return estaDisponible;
	}

	public void setEstaDisponible(DisponibilidadLocal estaDisponible) {
		this.estaDisponible = estaDisponible;
	}

	public EstadoLocal getEstaHabilitado() {
		return estaHabilitado;
	}

	public void setEstaHabilitado(EstadoLocal estaHabilitado) {
		this.estaHabilitado = estaHabilitado;
	}

	public int getCalificacion() {
		return promedioCalificacion;
	}

	public float getComision() {
		return comision;
	}

	public int getRangoKM() {
		return rangoKM;
	}

	public void setRangoKM(int rangoKM) {
		this.rangoKM = rangoKM;
	}

	public float getPrecioKM() {
		return precioKM;
	}

	public void setPrecioKM(float precioKM) {
		this.precioKM = precioKM;
	}

    public List<Plato> getPlatos() {
        return platos;
    }

    public void setPlatos(List<Plato> platos) {
        this.platos = platos;
    }
}
