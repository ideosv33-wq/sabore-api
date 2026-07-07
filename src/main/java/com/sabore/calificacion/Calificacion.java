/*
 * Calificación de un cliente a un local (o viceversa según tipo).
 */
package com.sabore.calificacion;

import com.sabore.enums.TipoCalificacion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
		name = "calificaciones",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_calificaciones_cliente_local_tipo",
				columnNames = {"cliente_id", "local_id", "tipo"}))
public class Calificacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@Column(name = "fecha", nullable = false)
	private Instant fecha;

	@Column(name = "valor", nullable = false)
	private int valor;

	@Column(name = "descripcion", nullable = true)
	private String descripcion;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo", nullable = false)
	private TipoCalificacion tipo;

	@ManyToOne
	@JoinColumn(name = "cliente_id", nullable = false)
	private Cliente cliente;

	@ManyToOne
	@JoinColumn(name = "local_id", nullable = false)
	private Local local;

	public Calificacion() {
	}

	public Calificacion(int valor, String descripcion, Local local, Cliente cliente, TipoCalificacion tipo) {
		this.fecha = Instant.now();
		this.valor = valor;
		this.descripcion = descripcion;
		this.local = local;
		this.cliente = cliente;
		this.tipo = tipo;
	}

	public Calificacion(int id, Instant fecha, int valor, String descripcion, Local local, Cliente cliente,
			TipoCalificacion tipo) {
		this.id = id;
		this.fecha = fecha;
		this.valor = valor;
		this.descripcion = descripcion;
		this.local = local;
		this.cliente = cliente;
		this.tipo = tipo;
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public Instant getFecha() {
		return fecha;
	}

	public void setFecha(Instant fecha) {
		this.fecha = fecha;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public int getValor() {
		return valor;
	}

	public void setValor(int valor) {
		this.valor = valor;
	}

	public TipoCalificacion getTipo() {
		return tipo;
	}

	public void setTipo(TipoCalificacion tipo) {
		this.tipo = tipo;
	}

	public Cliente getCliente() {
		return cliente;
	}

	public void setCliente(Cliente cliente) {
		this.cliente = cliente;
	}

	public Local getLocal() {
		return local;
	}

	public void setLocal(Local local) {
		this.local = local;
	}
}
