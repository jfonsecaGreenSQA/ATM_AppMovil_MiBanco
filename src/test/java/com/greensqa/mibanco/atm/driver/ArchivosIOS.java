package com.greensqa.mibanco.atm.driver;

import org.openqa.selenium.WebDriverException;

import java.util.Map;

/**
 * Archivos de la carpeta Documents de la app en iOS (p. ej. el comprobante descargado). El IPA tiene
 * UIFileSharingEnabled, por eso Appium los lee con la ruta "@bundle:documents/archivo" (pull_file) y los borra con
 * "mobile: deleteFile"; comprobado en BrowserStack el 10/12/2026.
 */
public final class ArchivosIOS {

    private ArchivosIOS() {
    }

    /** Contenido del archivo; vacio si no existe. */
    public static byte[] leer(String ruta) {
        try {
            byte[] contenido = DriverManager.ios().pullFile(ruta);
            return contenido == null ? new byte[0] : contenido;
        } catch (WebDriverException e) {
            return new byte[0];
        }
    }

    /** @return true si el archivo ya no existe */
    public static boolean borrar(String ruta) {
        try {
            DriverManager.ios().executeScript("mobile: deleteFile", Map.of("remotePath", ruta));
        } catch (WebDriverException e) {
            System.err.println("[DISPOSITIVO] No se pudo borrar " + ruta + ": " + e.getMessage());
        }
        return leer(ruta).length == 0;
    }
}
