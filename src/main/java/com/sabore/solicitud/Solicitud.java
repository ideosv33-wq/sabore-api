/*
 * Solicitud de alta de un local: estado, descripción e imágenes de producto adjuntas.
 */
package com.sabore.solicitud;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.sabore.enums.EstadoSolicitud;
import com.sabore.usuario.local.Local;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "solicitudes",
		uniqueConstraints = @UniqueConstraint(name = "uk_solicitudes_local_id", columnNames = "local_id"))
public class Solicitud {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "local_id", nullable = false)
	private Local local;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

	@Column(name = "descripcion", nullable = false, length = 500)
	private String descripcion;

	@Column(name = "creado_en", nullable = false, updatable = false)
	private Instant creadoEn;

	@OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<SolicitudImagen> imagenes = new ArrayList<>();

	protected Solicitud() {
	}

	public Solicitud(Local local, String descripcion) {
		this.local = local;
		this.descripcion = descripcion;
	}

	@PrePersist
	void onCreate() {
		if (creadoEn == null) {
			creadoEn = Instant.now();
		}
		if (estado == null) {
			estado = EstadoSolicitud.PENDIENTE;
		}
	}

	public Long getId() {
		return id;
	}

	public Local getLocal() {
		return local;
	}

	public EstadoSolicitud getEstado() {
		return estado;
	}

	public void setEstado(EstadoSolicitud estado) {
		this.estado = estado;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public Instant getCreadoEn() {
		return creadoEn;
	}

	public List<SolicitudImagen> getImagenes() {
		return imagenes;
	}

	public void addImagen(SolicitudImagen imagen) {
		imagenes.add(imagen);
		imagen.setSolicitud(this);
	}
}
