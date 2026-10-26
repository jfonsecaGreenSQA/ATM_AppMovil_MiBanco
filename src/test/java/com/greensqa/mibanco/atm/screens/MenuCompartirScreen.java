package com.greensqa.mibanco.atm.screens;

import java.time.Duration;

/**
 * Menu de compartir del sistema (hoja de Android). Muestra contactos y apps del dispositivo: su captura se guarda
 * recortada hasta la vista previa, junto con el texto de su encabezado y de su vista previa.
 */
public interface MenuCompartirScreen {

    boolean estaVisible(Duration espera);

    /** Verificacion inmediata, sin espera. */
    boolean estaVisible();

    /** Encabezado, p. ej. "1 imagen". */
    String encabezado();

    /** Texto de la vista previa del contenido, p. ej. "Comprobante 000000000000". */
    String vistaPrevia();

    /**
     * Captura de la pantalla recortada debajo de la vista previa: muestra la app, el encabezado y la vista previa del
     * menu, sin los contactos ni las apps del dispositivo. Vacia si no se pudo tomar.
     */
    byte[] capturaVistaPrevia();

    /** Cierra el menu sin elegir app (tecla Atras del sistema). */
    void cancelar();
}
