package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.ClaveCambiadaScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Confirmacion final de la recuperacion ("Clave cambiada con éxito" con la opcion "Ingresar", como en Android). Se ubica
 * por sus textos: la exploracion del 10/12/2026 se detuvo en el OTP para no cambiar la clave del cliente, asi que esta
 * pantalla se ve por primera vez en la ejecucion del caso.
 */
public class ClaveCambiadaIOS extends PantallaIOS implements ClaveCambiadaScreen {

    private static final By TITULO = textoQueEmpieza("Clave cambiada");
    private static final By INGRESAR = predicado("name == 'Ingresar' AND type IN {'XCUIElementTypeButton','XCUIElementTypeLink'}");

    @Override
    public boolean estaVisible() {
        return presente(TITULO);
    }

    @Override
    public String titulo() {
        List<WebElement> t = driver().findElements(TITULO);
        return t.isEmpty() ? "" : t.get(0).getAttribute("name").trim();
    }

    @Override
    public void ingresar() {
        tocar(INGRESAR);
    }
}
