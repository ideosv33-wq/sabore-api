/*
 * Plato de comida ofrecido por un local: nombre, descripción, precio, disponibilidad, imagen y relaciones.
 */
package com.sabore.plato;

import java.util.HashSet;
import java.util.Set;

import com.sabore.categoria.Categoria;
import com.sabore.usuario.local.Local;
import com.sabore.promocion.Promocion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "platos",
		uniqueConstraints =
				@UniqueConstraint(name = "uk_platos_local_nombre", columnNames = {"local_id", "nombre"}))
public class Plato {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "local_id", nullable = false)
	private Local local;

	@Column(name = "nombre", nullable = false, length = 150)
	private String nombre;

	@Column(name = "descripcion", nullable = false, length = 150)
	private String descripcion;

	@Column(name = "precio", nullable = false)
	private float precio;

	@Column(name = "esta_disponible", nullable = false)
	private boolean estaDisponible = true;

	@Column(name = "ruta_imagen", length = 500)
	private String rutaImagen;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "plato_categorias",
			joinColumns = @JoinColumn(name = "plato_id"),
			inverseJoinColumns = @JoinColumn(name = "categoria_id"))
	private Set<Categoria> categorias = new HashSet<>();

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "plato_promociones",
			joinColumns = @JoinColumn(name = "plato_id"),
			inverseJoinColumns = @JoinColumn(name = "promocion_id"))
	private Set<Promocion> promociones = new HashSet<>();

	protected Plato() {
	}

	public Plato(Local local, String nombre, String descripcion, float precio) {
		this.local = local;
		this.nombre = nombre;
		this.descripcion = descripcion;
		this.precio = precio;
	}

	public Long getId() {
		return id;
	}

	public Local getLocal() {
		return local;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public float getPrecio() {
		return precio;
	}

	public void setPrecio(float precio) {
		this.precio = precio;
	}

	public boolean isEstaDisponible() {
		return estaDisponible;
	}

	public void setEstaDisponible(boolean estaDisponible) {
		this.estaDisponible = estaDisponible;
	}

	public String getRutaImagen() {
		return rutaImagen;
	}

	public void setRutaImagen(String rutaImagen) {
		this.rutaImagen = rutaImagen;
	}

	public Set<Categoria> getCategorias() {
		return categorias;
	}

	public void setCategorias(Set<Categoria> categorias) {
		this.categorias = categorias != null ? new HashSet<>(categorias) : new HashSet<>();
	}

	public Set<Promocion> getPromociones() {
		return promociones;
	}

	public void setPromociones(Set<Promocion> promociones) {
		this.promociones = promociones != null ? new HashSet<>(promociones) : new HashSet<>();
	}
}
