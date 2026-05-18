/*
 * Controlador REST del módulo clientes (ruta base /clientes).
 * Registro público y cuenta del cliente autenticado bajo /clientes/yo.
 */
package com.sabore.usuarios.clientes;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.usuarios.enums.Rol;
import com.sabore.usuarios.media.AvatarHttpResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes")
@Tag(name = "Clientes", description = "Registro de cliente y cuenta autenticada (/clientes/yo)")
public class ClienteController {

	private final ClienteService clienteService;
	private final AvatarHttpResponseFactory avatarHttpResponseFactory;

	public ClienteController(ClienteService clienteService, AvatarHttpResponseFactory avatarHttpResponseFactory) {
		this.clienteService = clienteService;
		this.avatarHttpResponseFactory = avatarHttpResponseFactory;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirements
	@AutorizadoPara(publico = true)
	@Operation(summary = "Registro", description = "Crea un cliente (sin JWT). Luego usa POST /login con el email.")
	public ClienteResponse registerCliente(@Valid @RequestBody CreateClienteRequest request) {
		return ClienteResponse.from(clienteService.registerCliente(request));
	}

	@GetMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(summary = "Listar clientes", description = "Todos los clientes registrados, sin filtrar por estado.")
	public List<ClienteResponse> getAllClientes(Authentication authentication) {
		return clienteService.getAllClientesForAdmin(authentication.getName()).stream()
				.map(ClienteResponse::from)
				.toList();
	}

	@GetMapping("/yo")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Cliente actual", description = "Perfil del cliente autenticado (JWT subject = email).")
	public ClienteResponse getCurrentCliente(Authentication authentication) {
		return ClienteResponse.from(clienteService.getClienteByEmail(authentication.getName()));
	}

	@PutMapping("/yo")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Actualizar cuenta", description = "Actualización parcial del cliente autenticado.")
	public ClienteResponse updateCurrentCliente(
			@Valid @RequestBody UpdateClienteRequest request, Authentication authentication) {
		return ClienteResponse.from(
				clienteService.updateCurrentCliente(authentication.getName(), request));
	}

	@PutMapping(value = "/yo/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Subir avatar", description = "Avatar de perfil (Usuario.ruta_foto). JPG/JPEG/PNG; máx. 10 MB.")
	public ClienteResponse updateCurrentClienteFoto(
			@RequestPart("foto") MultipartFile foto, Authentication authentication) {
		return ClienteResponse.from(
				clienteService.updateCurrentClienteFoto(authentication.getName(), foto));
	}

	@GetMapping("/yo/foto")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Descargar avatar", description = "Avatar del cliente autenticado.")
	public ResponseEntity<Resource> getCurrentClienteFoto(Authentication authentication) {
		String fotoPath = clienteService.getCurrentClienteFotoPath(authentication.getName());
		return avatarHttpResponseFactory.buildInlineResponse(fotoPath);
	}

	@DeleteMapping("/yo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Baja lógica", description = "Marca la cuenta como BLOQUEADO.")
	public void blockCurrentCliente(Authentication authentication) {
		clienteService.blockCurrentCliente(authentication.getName());
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Cliente por id", description = "Solo permitido si el JWT coincide con el email del cliente.")
	public ClienteResponse getClienteById(@PathVariable Long id, Authentication authentication) {
		return ClienteResponse.from(
				clienteService.getClienteByIdForOwner(id, authentication.getName()));
	}
}
