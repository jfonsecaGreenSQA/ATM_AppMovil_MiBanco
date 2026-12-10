package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.MenuMasScreen;
import org.openqa.selenium.By;

/** Opcion "Mas" del menu inferior. Observada el 07/12/2026 en BrowserStack. */
public class MenuMasIOS extends PantallaIOS implements MenuMasScreen {

    // En el menu es un boton; en el dialogo de confirmacion es un enlace cuyo texto se llama igual
    private static final By CERRAR_SESION = boton("Cerrar sesión");
    private static final By DIALOGO = predicado("type == 'XCUIElementTypeOther' AND name BEGINSWITH '¿Quieres cerrar sesión?'");
    private static final By CONFIRMAR = texto("Cerrar sesión");

    @Override
    public void cerrarSesion() {
        tocar(CERRAR_SESION);
        esperarVisible(DIALOGO);
        tocar(CONFIRMAR);
    }
}
