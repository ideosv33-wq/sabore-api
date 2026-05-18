/*
 * Propiedades de almacenamiento local de archivos (p. ej. fotos de perfil).
 */
package com.sabore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

	private String imagesDirectory = "/data/uploads/images";

	public String getImagesDirectory() {
		return imagesDirectory;
	}

	public void setImagesDirectory(String imagesDirectory) {
		this.imagesDirectory = imagesDirectory;
	}
}
