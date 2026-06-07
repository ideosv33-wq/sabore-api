/*
 * Imagen de producto adjunta a una solicitud de alta de local (no es avatar de Usuario).
 */
package com.sabore.solicitud;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitud_imagenes")
public class SolicitudImagen {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "solicitud_id", nullable = false)
	private Solicitud solicitud;

	@Column(name = "ruta_relativa", nullable = false, length = 500)
	private String rutaRelativa;

	@Column(name = "orden", nullable = false)
	private int orden;

	protected SolicitudImagen() {
	}

	public SolicitudImagen(String rutaRelativa, int orden) {
		this.rutaRelativa = rutaRelativa;
		this.orden = orden;
	}

	public Long getId() {
		return id;
	}

	public Solicitud getSolicitud() {
		return solicitud;
	}

	public void setSolicitud(Solicitud solicitud) {
		this.solicitud = solicitud;
	}

	public String getRutaRelativa() {
		return rutaRelativa;
	}

	public int getOrden() {
		return orden;
	}
}
