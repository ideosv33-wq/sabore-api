/*
 * Controlador REST del módulo clientes (ruta base /clientes).
 * Registro público y operaciones protegidas por JWT sobre el cliente autenticado.
 */
package com.sabore.usuarios.clientes;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.usuarios.clientes.dto.ClienteResponse;
import com.sabore.usuarios.clientes.dto.CreateClienteRequest;
import com.sabore.usuarios.clientes.dto.UpdateClienteRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes")
@Tag(name = "Clientes", description = "Registro de cliente y CRUD (solo del propietario; baja lógica)")
public class ClienteController {

	private final ClienteService clienteService;

	public ClienteController(ClienteService clienteService) {
		this.clienteService = clienteService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirements
	@Operation(summary = "Registro", description = "Crea un cliente (sin JWT). Luego usa POST /login con el email.")
	public ClienteResponse registerCliente(@Valid @RequestBody CreateClienteRequest request) {
		return ClienteResponse.from(clienteService.registerCliente(request));
	}

	@GetMapping
	@Operation(summary = "Listar clientes habilitados", description = "Devuelve clientes con estado HABILITADO.")
	public List<ClienteResponse> getAllClientes() {
		return clienteService.getAllClientesHabilitados().stream()
				.map(ClienteResponse::from)
				.toList();
	}

	@GetMapping("/yo")
	@Operation(summary = "Cliente actual", description = "Resuelve el cliente autenticado desde el subject del JWT (email).")
	public ClienteResponse getCurrentCliente(Authentication authentication) {
		return ClienteResponse.from(clienteService.getClienteByEmail(authentication.getName()));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Cliente por id", description = "Solo permitido si el subject del JWT coincide con el email del cliente.")
	public ClienteResponse getClienteById(@PathVariable Long id, Authentication authentication) {
		return ClienteResponse.from(
				clienteService.getClienteByIdForOwner(id, authentication.getName()));
	}

	@PutMapping("/{id}")
	@Operation(summary = "Actualizar cliente", description = "Solo el propietario. No modifica email ni cédula.")
	public ClienteResponse updateCliente(
			@PathVariable Long id,
			@Valid @RequestBody UpdateClienteRequest request,
			Authentication authentication) {
		return ClienteResponse.from(
				clienteService.updateCliente(id, authentication.getName(), request));
	}

	@PutMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Subir foto de perfil", description = "JPG, JPEG o PNG; máximo 10 MB. Solo el propietario.")
	public ClienteResponse updateClienteFoto(
			@PathVariable Long id,
			@RequestPart("foto") MultipartFile foto,
			Authentication authentication) {
		return ClienteResponse.from(
				clienteService.updateClienteFoto(id, authentication.getName(), foto));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Baja lógica", description = "Marca el cliente como BLOQUEADO. Solo el propietario.")
	public void blockCliente(@PathVariable Long id, Authentication authentication) {
		clienteService.blockClienteForOwner(id, authentication.getName());
	}
}
