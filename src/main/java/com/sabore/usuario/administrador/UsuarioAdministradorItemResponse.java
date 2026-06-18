/*
 * Respuesta sellada del bloqueo/desbloqueo administrativo: cliente o local con foto embebida.
 */
package com.sabore.usuario.administrador;

public sealed interface UsuarioAdministradorItemResponse
		permits ClienteAdministradorResponse, LocalAdministradorResponse {
}
