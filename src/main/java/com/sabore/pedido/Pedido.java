/*
 * Pedido realizado por un cliente a un local: items, montos calculados, método de pago y estados de pedido/pago.
 */
package com.sabore.pedido;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.cliente.Cliente;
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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "pedidos")
public class Pedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cliente_id", nullable = false)
	private Cliente cliente;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "local_id", nullable = false)
	private Local local;

	@Column(name = "fecha", nullable = false)
	private LocalDateTime fecha;

	@Column(name = "fecha_estimada_entrega", nullable = true)
	private LocalDateTime fechaEntregaEstimada;

	@Column(name = "subtotal", nullable = false)
	private float subtotal;

	@Column(name = "costo_envio", nullable = false)
	private float costoEnvio;

	@Column(name = "total", nullable = false)
	private float total;

	@Column(name = "cupon_aplicado", nullable = false)
	private float cuponAplicado = 0f;

	@Column(name = "propina", nullable = false)
	private float propina = 0f;

	@Column(name = "instrucciones", length = 100)
	private String instrucciones;

	@Enumerated(EnumType.STRING)
	@Column(name = "metodo_pago", nullable = false, length = 20)
	private MetodoPago metodoPago;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_pedido", nullable = false, length = 20)
	private EstadoPedido estadoPedido;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_pago", nullable = false, length = 20)
	private EstadoPago estadoPago;

	@Column(name = "mercadopago_preference_id", length = 100)
	private String mercadoPagoPreferenceId;

	@Column(name = "mercadopago_payment_id", length = 100)
	private String mercadoPagoPaymentId;

	@OneToMany(
			mappedBy = "pedido",
			cascade = CascadeType.ALL,
			orphanRemoval = true,
			fetch = FetchType.LAZY)
	private List<ItemPedido> items = new ArrayList<>();

	protected Pedido() {
	}

	public Pedido(Cliente cliente, Local local, MetodoPago metodoPago) {
		this.cliente = cliente;
		this.local = local;
		this.metodoPago = metodoPago;
		this.fecha = LocalDateTime.now();
	}

	public void agregarItem(ItemPedido item) {
		item.setPedido(this);
		this.items.add(item);
	}

	public Long getId() {
		return id;
	}

	public Cliente getCliente() {
		return cliente;
	}

	public Local getLocal() {
		return local;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}

	public void setFecha(LocalDateTime fecha) {
		this.fecha = fecha;
	}

	public float getSubtotal() {
		return subtotal;
	}

	public void setSubtotal(float subtotal) {
		this.subtotal = subtotal;
	}

	public float getCostoEnvio() {
		return costoEnvio;
	}

	public void setCostoEnvio(float costoEnvio) {
		this.costoEnvio = costoEnvio;
	}

	public float getTotal() {
		return total;
	}

	public void setTotal(float total) {
		this.total = total;
	}

	public float getCuponAplicado() {
		return cuponAplicado;
	}

	public void setCuponAplicado(float cuponAplicado) {
		this.cuponAplicado = cuponAplicado;
	}

	public float getPropina() {
		return propina;
	}

	public void setPropina(float propina) {
		this.propina = propina;
	}

	public String getInstrucciones() {
		return instrucciones;
	}

	public void setInstrucciones(String instrucciones) {
		this.instrucciones = instrucciones;
	}

	public MetodoPago getMetodoPago() {
		return metodoPago;
	}

	public void setMetodoPago(MetodoPago metodoPago) {
		this.metodoPago = metodoPago;
	}

	public EstadoPedido getEstadoPedido() {
		return estadoPedido;
	}

	public void setEstadoPedido(EstadoPedido estadoPedido) {
		this.estadoPedido = estadoPedido;
	}

	public EstadoPago getEstadoPago() {
		return estadoPago;
	}

	public void setEstadoPago(EstadoPago estadoPago) {
		this.estadoPago = estadoPago;
	}

	public String getMercadoPagoPreferenceId() {
		return mercadoPagoPreferenceId;
	}

	public void setMercadoPagoPreferenceId(String mercadoPagoPreferenceId) {
		this.mercadoPagoPreferenceId = mercadoPagoPreferenceId;
	}

	public String getMercadoPagoPaymentId() {
		return mercadoPagoPaymentId;
	}

	public void setMercadoPagoPaymentId(String mercadoPagoPaymentId) {
		this.mercadoPagoPaymentId = mercadoPagoPaymentId;
	}

	public List<ItemPedido> getItems() {
		return items;
	}

	public void setItems(List<ItemPedido> items) {
		this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
	}

	public LocalDateTime getFechaEntregaEstimada() {
		return fechaEntregaEstimada;
	}

	public void setFechaEntregaEstimada(LocalDateTime fechaEntregaEstimada) {
		this.fechaEntregaEstimada = fechaEntregaEstimada;
	}
}
