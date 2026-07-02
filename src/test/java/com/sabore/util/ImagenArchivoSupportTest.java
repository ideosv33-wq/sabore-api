/*
 * Tests unitarios de ImagenArchivoSupport: validación de formato/tamaño y operaciones de archivo.
 */
package com.sabore.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.config.StorageProperties;
import com.sabore.exception.ImagenInvalidaException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ImagenArchivoSupportTest {

	@TempDir
	Path imagesDir;

	private StorageProperties storageProperties;
	private ImagenArchivoSupport support;

	@BeforeEach
	void setUp() {
		storageProperties = new StorageProperties();
		storageProperties.setImagesDirectory(imagesDir.toString());
		support = new ImagenArchivoSupport(storageProperties);
	}

	// ── validateOptionalImage ──────────────────────────────────────────────────

	@Test
	void validateOptionalImage_cuandoNull_noHaceNada() {
		support.validateOptionalImage(null);
	}

	@Test
	void validateOptionalImage_cuandoVacia_noHaceNada() {
		support.validateOptionalImage(new MockMultipartFile("imagen", new byte[0]));
	}

	@Test
	void validateOptionalImage_cuandoValida_noLanza() {
		support.validateOptionalImage(image("foto.jpg", "image/jpeg", new byte[] { 1 }));
	}

	@Test
	void validateOptionalImage_cuandoContentTypeInvalido_lanza() {
		MultipartFile file = mock(MultipartFile.class);
		stubValid(file);
		org.mockito.Mockito.when(file.getContentType()).thenReturn("image/gif");

		assertThatThrownBy(() -> support.validateOptionalImage(file))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessageContaining("JPG");
	}

	// ── validateImageFile ──────────────────────────────────────────────────────

	@Test
	void validateImageFile_cuandoNull_lanzaObligatoria() {
		assertThatThrownBy(() -> support.validateImageFile(null))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("La imagen es obligatoria");
	}

	@Test
	void validateImageFile_cuandoVacia_lanzaObligatoria() {
		assertThatThrownBy(() -> support.validateImageFile(new MockMultipartFile("imagen", new byte[0])))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("La imagen es obligatoria");
	}

	@Test
	void validateImageFile_cuandoSupera10MB_lanza() {
		MultipartFile file = mock(MultipartFile.class);
		org.mockito.Mockito.when(file.isEmpty()).thenReturn(false);
		org.mockito.Mockito.when(file.getSize()).thenReturn(ImagenArchivoSupport.MAX_BYTES + 1);

		assertThatThrownBy(() -> support.validateImageFile(file))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("La imagen no puede superar 10 MB");
	}

	@Test
	void validateImageFile_cuandoContentTypeNulo_lanza() {
		MultipartFile file = mock(MultipartFile.class);
		stubValid(file);
		org.mockito.Mockito.when(file.getContentType()).thenReturn(null);

		assertThatThrownBy(() -> support.validateImageFile(file))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessageContaining("JPG");
	}

	@Test
	void validateImageFile_cuandoJpgValida_noLanza() {
		support.validateImageFile(image("foto.jpg", "image/jpeg", new byte[] { 1, 2 }));
	}

	@Test
	void validateImageFile_cuandoPngValida_noLanza() {
		support.validateImageFile(image("foto.png", "image/png", new byte[] { 1, 2 }));
	}

	// ── saveImage ──────────────────────────────────────────────────────────────

	@Test
	void saveImage_persisteArchivoYDevuelveRutaRelativa() {
		byte[] contenido = { 1, 2, 3, 4 };
		String rel = "perfil/foto.jpg";

		String resultado = support.saveImage(image("foto.jpg", "image/jpeg", contenido), rel);

		assertThat(resultado).isEqualTo(rel);
		assertThat(support.resolvePath(rel)).exists().hasBinaryContent(contenido);
	}

	@Test
	void saveImage_cuandoTransferToFalla_lanza() throws Exception {
		MultipartFile file = mock(MultipartFile.class);
		stubValid(file);
		org.mockito.Mockito.when(file.getOriginalFilename()).thenReturn("foto.jpg");
		org.mockito.Mockito.when(file.getContentType()).thenReturn("image/jpeg");
		doThrow(new IOException("disk full")).when(file).transferTo(any(Path.class));

		assertThatThrownBy(() -> support.saveImage(file, "foto.jpg"))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessageContaining("No se pudo guardar la imagen");
	}

	// ── readImage ──────────────────────────────────────────────────────────────

	@Test
	void readImage_cuandoNoExiste_lanza() {
		assertThatThrownBy(() -> support.readImage("inexistente.jpg"))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("Imagen no encontrada");
	}

	@Test
	void readImage_cuandoExiste_devuelvePath() throws Exception {
		Path target = imagesDir.resolve("ok.png");
		Files.write(target, new byte[] { 9 });

		assertThat(support.readImage("ok.png")).exists().isEqualTo(target);
	}

	// ── toDataUri / toDataUriOrDefault ─────────────────────────────────────────

	@Test
	void toDataUri_cuandoNull_devuelveNull() {
		assertThat(support.toDataUri(null)).isNull();
	}

	@Test
	void toDataUri_cuandoBlank_devuelveNull() {
		assertThat(support.toDataUri("   ")).isNull();
	}

	@Test
	void toDataUri_cuandoNoExiste_devuelveNull() {
		assertThat(support.toDataUri("no-esta.jpg")).isNull();
	}

	@Test
	void toDataUri_cuandoExiste_devuelveDataUriBase64() throws Exception {
		byte[] contenido = { 1, 2, 3 };
		Files.write(imagesDir.resolve("avatar.png"), contenido);

		String dataUri = support.toDataUri("avatar.png");

		assertThat(dataUri).isNotNull().startsWith("data:image/png;base64,");
		assertThat(dataUri).endsWith(Base64.getEncoder().encodeToString(contenido));
	}

	@Test
	void toDataUriOrDefault_cuandoPrincipalFalta_usaDefault() throws Exception {
		Files.write(imagesDir.resolve("default.jpg"), new byte[] { 7 });

		String dataUri = support.toDataUriOrDefault("inexistente.jpg", "default.jpg");

		assertThat(dataUri).isNotNull().startsWith("data:image/jpeg;base64,");
	}

	@Test
	void toDataUriOrDefault_cuandoAmbosFaltan_devuelveNull() {
		assertThat(support.toDataUriOrDefault("a.jpg", "b.jpg")).isNull();
	}

	// ── deleteIfExists ─────────────────────────────────────────────────────────

	@Test
	void deleteIfExists_cuandoNull_noLanza() {
		support.deleteIfExists(null);
	}

	@Test
	void deleteIfExists_cuandoBlank_noLanza() {
		support.deleteIfExists("  ");
	}

	@Test
	void deleteIfExists_cuandoExiste_borraArchivo() throws Exception {
		Path target = imagesDir.resolve("borrar.png");
		Files.write(target, new byte[] { 1 });

		support.deleteIfExists("borrar.png");

		assertThat(target).doesNotExist();
	}

	@Test
	void deleteIfExists_cuandoNoExiste_noLanza() {
		support.deleteIfExists("no-esta.jpg");
	}

	// ── resolvePath ────────────────────────────────────────────────────────────

	@Test
	void resolvePath_resuelveBajoDirectorioConfiguradoYNormaliza() {
		assertThat(support.resolvePath("perfil/foto.jpg"))
				.isEqualTo(imagesDir.resolve("perfil/foto.jpg"));
	}

	// ── resolveExtension (estático) ────────────────────────────────────────────

	@Test
	void resolveExtension_jpg_devuelveJpg() {
		assertThat(ImagenArchivoSupport.resolveExtension(image("foto.jpg", "image/jpeg", new byte[0])))
				.isEqualTo("jpg");
	}

	@Test
	void resolveExtension_jpegNormalizaAJpg() {
		assertThat(ImagenArchivoSupport.resolveExtension(image("foto.jpeg", "image/jpeg", new byte[0])))
				.isEqualTo("jpg");
	}

	@Test
	void resolveExtension_extMayusculaSeNormaliza() {
		assertThat(ImagenArchivoSupport.resolveExtension(image("foto.PNG", "image/png", new byte[0])))
				.isEqualTo("png");
	}

	@Test
	void resolveExtension_sinExtension_usaContentType() {
		assertThat(ImagenArchivoSupport.resolveExtension(image("foto", "image/png", new byte[0])))
				.isEqualTo("png");
		assertThat(ImagenArchivoSupport.resolveExtension(image("foto", "image/jpeg", new byte[0])))
				.isEqualTo("jpg");
	}

	@Test
	void resolveExtension_extensionYContentTypeInvalidos_lanza() {
		assertThatThrownBy(() -> ImagenArchivoSupport.resolveExtension(image("foto.doc", null, new byte[0])))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("No se pudo determinar el formato de la imagen");
	}

	@Test
	void resolveExtension_sinFilenameNiContentType_lanza() {
		assertThatThrownBy(() -> ImagenArchivoSupport.resolveExtension(image(null, null, new byte[0])))
				.isInstanceOf(ImagenInvalidaException.class)
				.hasMessage("No se pudo determinar el formato de la imagen");
	}

	// ── helpers ────────────────────────────────────────────────────────────────

	private static MockMultipartFile image(String originalFilename, String contentType, byte[] content) {
		return new MockMultipartFile("imagen", originalFilename, contentType, content);
	}

	private static void stubValid(MultipartFile file) {
		org.mockito.Mockito.when(file.isEmpty()).thenReturn(false);
		org.mockito.Mockito.when(file.getSize()).thenReturn(1L);
	}
}
