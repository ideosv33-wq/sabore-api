/*
 * Criterios de filtro para listar los pedidos del cliente autenticado (historial paginado).
 */
package com.sabore.pedido;

import com.sabore.enums.EstadoPedido;
import com.sabore.enums.PeriodoHistorialPedido;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filtros opcionales del historial de pedidos del cliente")
public class FilterPedidoDTO {

	@Schema(description = "Si se indica, solo pedidos en ese estado del ciclo de vida")
	private EstadoPedido estadoPedido;

	@Schema(description = "Ventana de tiempo relativa; null = sin límite por fecha")
	private PeriodoHistorialPedido periodo;

	@Schema(description = "Subcadena del nombre del local (búsqueda case-insensitive); vacío = sin filtro")
	private String nombreLocal = "";

	/** Estado del pedido a filtrar, o null para incluir todos los estados. */
	public EstadoPedido getEstadoPedido() {
		return estadoPedido;
	}

	public void setEstadoPedido(EstadoPedido estadoPedido) {
		this.estadoPedido = estadoPedido;
	}

	/** Periodo relativo (última semana, mes, etc.); null no restringe por fecha. */
	public PeriodoHistorialPedido getPeriodo() {
		return periodo;
	}

	public void setPeriodo(PeriodoHistorialPedido periodo) {
		this.periodo = periodo;
	}

	/** Texto de búsqueda sobre el nombre comercial del local; nunca null (default \"\"). */
	public String getNombreLocal() {
		return nombreLocal;
	}

	/** Normaliza null a cadena vacía (sin filtro por nombre). */
	public void setNombreLocal(String nombreLocal) {
		this.nombreLocal = nombreLocal != null ? nombreLocal.trim() : "";
	}
}
